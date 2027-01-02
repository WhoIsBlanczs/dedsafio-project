package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.TooltipDisplay;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gleba.GlebaResources.Heart;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntriesAll;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class NetheriteHammer {
   public static Item ITEM;
   public static final int REPAIR_PER_PIECE = 20;
   public static final int DURABILITY_PER_XP = 10;
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   private NetheriteHammer() {
   }

   public static void register() {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "netherite_hammer"));
      ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, key, new NetheriteHammer.HammerItem(new Properties().stacksTo(1).fireResistant()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register((ModifyEntries)output -> output.accept(ITEM));
      net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.MODIFY_ENTRIES_ALL.register((net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntriesAll)(tab, output) -> {
         output.getDisplayStacks().removeIf(NetheriteHammer::isEmptyEnchantedBook);
         output.getSearchTabStacks().removeIf(NetheriteHammer::isEmptyEnchantedBook);
      });
      UseItemCallback.EVENT.register(ar.hombrosafio.compat.P.usar((ar.hombrosafio.compat.P.Usar)(player, level, hand) -> use(player, null)));
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, level, hand, hit) -> use(player, null));
      UseEntityCallback.EVENT.register((UseEntityCallback)(player, level, hand, entity, hit) -> use(player, entity instanceof Player target ? target : null));
   }

   private static boolean isEmptyEnchantedBook(ItemStack stack) {
      return stack.is(Items.ENCHANTED_BOOK) && ((ItemEnchantments)stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY)).isEmpty();
   }

   private static InteractionHand hammerHand(Player player) {
      if (player.getMainHandItem().is(ITEM)) {
         return InteractionHand.MAIN_HAND;
      } else {
         return player.getOffhandItem().is(ITEM) ? InteractionHand.OFF_HAND : null;
      }
   }

   public static boolean isRepairInteraction(Player player, Player target) {
      if (player != null && player.isAlive() && !player.isSpectator()) {
         InteractionHand hand = hammerHand(player);
         if (hand == null) {
            return false;
         }

         if (target != null) {
            return target.isAlive() && !target.isSpectator();
         }

         InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
         return player.getItemInHand(otherHand).isDamageableItem() && !(player.getItemInHand(otherHand).getItem() instanceof Heart);
      } else {
         return false;
      }
   }

   private static InteractionResult use(Player player, Player target) {
      InteractionHand hand = hammerHand(player);
      if (hand != null && player.isAlive() && !player.isSpectator()) {
         InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
         ItemStack heldTarget = player.getItemInHand(otherHand);
         if (heldTarget.getItem() instanceof Heart) {
            return InteractionResult.FAIL;
         }

         if (target == null && !heldTarget.isDamageableItem()) {
            return InteractionResult.PASS;
         }

         if (target == null || target.isAlive() && !target.isSpectator()) {
            if (player.level().isClientSide()) {
               return InteractionResult.SUCCESS;
            } else if (!(player instanceof ServerPlayer user && AuthManager.getInstance().isAuthenticated(user.getUUID()))) {
               return InteractionResult.FAIL;
            } else if (target == null || target instanceof ServerPlayer && P.isWithinEntityInteractionRange(user, target, 0.0)) {
               List<ItemStack> pieces = new ArrayList(4);
               if (target == null) {
                  if (heldTarget.isDamaged()) {
                     pieces.add(heldTarget);
                  }
               } else {
                  for (EquipmentSlot slot : ARMOR) {
                     ItemStack stack = target.getItemBySlot(slot);
                     if (stack.isDamaged()) {
                        pieces.add(stack);
                     }
                  }
               }

               if (pieces.isEmpty()) {
                  P.sendOverlayMessage(user, 
                     Component.translatable(target == null ? "message.hombrosafio.hammer.already_repaired" : "message.hombrosafio.hammer.no_damaged_armor")
                  );
                  return InteractionResult.SUCCESS;
               }

               int repaired = repair(user, pieces);
               if (repaired == 0) {
                  P.sendOverlayMessage(user, Component.translatable("message.hombrosafio.hammer.no_xp").withStyle(ChatFormatting.RED));
                  return InteractionResult.SUCCESS;
               }

               int cost = (repaired + 10 - 1) / 10;
               ServerPlayer recipient = target == null ? user : (ServerPlayer)target;
               user.containerMenu.broadcastChanges();
               if (recipient != user) {
                  recipient.containerMenu.broadcastChanges();
               }

               ServerLevel level = ((net.minecraft.server.level.ServerLevel)user.level());
               level.sendParticles(
                  ParticleTypes.HAPPY_VILLAGER, recipient.getX(), recipient.getY() + 1.0, recipient.getZ(), target == null ? 12 : 24, 0.4, 0.65, 0.4, 0.05
               );
               level.playSound(
                  null,
                  recipient.getX(),
                  recipient.getY(),
                  recipient.getZ(),
                  SoundEvents.ANVIL_USE,
                  SoundSource.PLAYERS,
                  0.65F,
                  0.95F + level.getRandom().nextFloat() * 0.1F
               );
               P.sendOverlayMessage(user, 
                  Component.translatable("message.hombrosafio.hammer.repaired", new Object[]{repaired, cost}).withStyle(ChatFormatting.GREEN)
               );
               return InteractionResult.SUCCESS;
            } else {
               return InteractionResult.FAIL;
            }
         } else {
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   private static int repair(ServerPlayer user, List<ItemStack> pieces) {
      int requested = 0;
      int[] goals = new int[pieces.size()];
      int[] allocation = new int[pieces.size()];

      for (int i = 0; i < pieces.size(); i++) {
         goals[i] = Math.min(20, ((ItemStack)pieces.get(i)).getDamageValue());
         requested += goals[i];
      }

      int requiredXp = (requested + 10 - 1) / 10;
      int budget = Math.min(requested, availableExperience(user, requiredXp) * 10);
      int remaining = budget;

      while (remaining > 0) {
         for (int i = 0; i < pieces.size() && remaining > 0; i++) {
            if (allocation[i] < goals[i]) {
               allocation[i]++;
               remaining--;
            }
         }
      }

      if (budget == 0) {
         return 0;
      }

      user.giveExperiencePoints(-((budget + 10 - 1) / 10));

      for (int i = 0; i < pieces.size(); i++) {
         ItemStack stack = (ItemStack)pieces.get(i);
         stack.setDamageValue(stack.getDamageValue() - allocation[i]);
      }

      return budget;
   }

   private static int availableExperience(Player player, int limit) {
      long points = (long)Math.floor(player.experienceProgress * player.getXpNeededForNextLevel() + 1.0E-5);

      for (int level = player.experienceLevel - 1; level >= 0 && points < limit; level--) {
         points += level >= 30 ? 112L + (level - 30L) * 9L : (level >= 15 ? 37L + (level - 15L) * 5L : 7L + level * 2L);
      }

      return (int)Math.max(0L, Math.min(points, limit));
   }

   private static final class HammerItem extends Item {
      private HammerItem(Properties properties) {
         super(properties);
      }

      public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
         super.appendHoverText(stack, context, tooltip$, flag);
         tooltip.accept(Component.translatable("tooltip.hombrosafio.hammer.held").withStyle(ChatFormatting.GRAY));
         tooltip.accept(Component.translatable("tooltip.hombrosafio.hammer.player").withStyle(ChatFormatting.GRAY));
         tooltip.accept(Component.translatable("tooltip.hombrosafio.hammer.cost", new Object[]{20, 10}).withStyle(ChatFormatting.GREEN));
      }
   }
}
