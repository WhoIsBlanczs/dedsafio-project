package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.TooltipDisplay;
import ar.hombrosafio.RouletteAnnouncement;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import ar.hombrosafio.missions.DailyMissionData.RewardContents;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;

public final class TokenHombro extends Item {
   public static Item ITEM;
   public static final int GOLD = 16762161;

   private TokenHombro(Properties properties) {
      super(properties);
   }

   public static void register() {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, DailyMissions.id("token_hombro"));
      ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, key, new TokenHombro(new Properties().stacksTo(16).rarity(Rarity.EPIC)));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> out.accept(ITEM));
   }

   private static boolean eligible(ServerPlayer player) {
      return player.isAlive() && !player.isSpectator() && !Gulag.temporaryInventory(player) && AuthManager.getInstance().isAuthenticated(player);
   }

   public static int redeem(ServerPlayer player) {
      DailyMissionData data = DailyMissionData.get(player.level().getServer());
      if (player.containerMenu instanceof MissionRewardMenu || player.containerMenu instanceof MissionSelectionMenu) {
         player.closeContainer();
      }

      String uuid = player.getUUID().toString();
      int count = 0;

      for (Mission mission : List.copyOf(data.missions.values())) {
         if (data.hasRewards(mission.id())) {
            String key = DailyMissionData.key(mission.date(), uuid);
            Claim claim = (Claim)data.claims.get(key);
            List<ItemStack> template = ((RewardContents)data.rewardTemplates.get(mission.id())).items();
            if (claim != null && claim.mission().equals(mission.id()) && claim.submitted() && data.rewards.containsKey(key)) {
               refill(player, data, key, template);
            } else {
               Claim done = claim != null && claim.mission().equals(mission.id())
                  ? claim.withSubmitted()
                  : new Claim(mission.date(), uuid, mission.id(), UUID.randomUUID().toString(), true, true);
               data.putClaim(key, done);
               if (data.rewards.containsKey(key)) {
                  refill(player, data, key, template);
               } else {
                  data.assignReward(done);
               }
            }

            count++;
         }
      }

      return count;
   }

   private static void refill(ServerPlayer player, DailyMissionData data, String key, List<ItemStack> template) {
      if (data.tokenRounds.containsKey(key) || !merge(data, key, template)) {
         data.tokenRounds.merge(key, 1, Integer::sum);
         data.setDirty();
      }
   }

   public static void loadWaiting(DailyMissionData data, String key, String mission) {
      Integer rounds = (Integer)data.tokenRounds.get(key);
      if (rounds != null) {
         RewardContents template = (RewardContents)data.rewardTemplates.get(mission);

         while (rounds > 0 && template != null && merge(data, key, template.items())) {
            rounds = rounds - 1;
         }

         if (rounds > 0 && template != null) {
            data.tokenRounds.put(key, rounds);
         } else {
            data.tokenRounds.remove(key);
         }

         data.setDirty();
      }
   }

   static boolean merge(DailyMissionData data, String key, List<ItemStack> template) {
      ArrayList<ItemStack> box = new ArrayList();

      for (ItemStack stack : ((RewardContents)data.rewards.get(key)).items()) {
         box.add(stack.copy());
      }

      for (ItemStack prize : template) {
         ItemStack left = prize.copy();

         for (int i = 0; i < box.size() && !left.isEmpty(); i++) {
            ItemStack slot = (ItemStack)box.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, left)) {
               int moved = Math.min(left.getCount(), slot.getMaxStackSize() - slot.getCount());
               if (moved > 0) {
                  slot.grow(moved);
                  left.shrink(moved);
               }
            }
         }

         for (int i = 0; i < box.size() && !left.isEmpty(); i++) {
            if (((ItemStack)box.get(i)).isEmpty()) {
               box.set(i, left);
               left = ItemStack.EMPTY;
            }
         }

         if (!left.isEmpty()) {
            return false;
         }
      }

      data.putReward(key, box);
      return true;
   }

   public static Component announcement(ServerPlayer player, int missions) {
      return Component.literal(
            "✹ "
               + player.getName().getString()
               + " usó un Token Micosafío: puede volver a reclamar "
               + missions
               + (missions == 1 ? " misión" : " misiones")
               + "!"
         )
         .withStyle(style -> style.withColor(16762161).withBold(true).withFont(RouletteAnnouncement.FONT));
   }public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
      return ar.hombrosafio.compat.P.usar(this.use26(level, player, hand), player, hand);
   }

   public InteractionResult use26(Level level, Player player, InteractionHand hand) {
      if (player.isSpectator()) {
         return InteractionResult.PASS;
      }

      if (player instanceof ServerPlayer server) {
         ItemStack held = player.getItemInHand(hand);
         if (held.is(ITEM) && eligible(server)) {
            if (DailyMissionData.get(server.level().getServer())
               .missions
               .values()
               .stream()
               .noneMatch(m -> DailyMissionData.get(server.level().getServer()).hasRewards(m.id()))) {
               P.sendOverlayMessage(server, Component.literal("§eTodavía no hay misiones con premios para reclamar. Guardá tu Token Micosafío."));
               return InteractionResult.FAIL;
            }

            int missions = redeem(server);
            if (!server.isCreative()) {
               held.shrink(1);
            }

            server.containerMenu.broadcastChanges();
            server.level().getServer().getPlayerList().broadcastSystemMessage(announcement(server, missions), false);
            P.sendOverlayMessage(server, Component.literal("§6Andá al pedestal de misiones para retirar tus premios."));
            server.level().playSound(null, server.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.2F);
            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
      super.appendHoverText(stack, context, tooltip$, flag);
      tooltip.accept(Component.translatable("tooltip.hombrosafio.token_hombro").withStyle(ChatFormatting.GRAY));
   }
}
