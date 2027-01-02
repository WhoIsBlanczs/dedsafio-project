package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.npc.AbstractVillager;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public final class Cambista {
   public static final String TAG = "hs_cambista";
   private static final double RANGE = 8.0;

   private Cambista() {
   }

   public static void register() {
      UseEntityCallback.EVENT.register((UseEntityCallback)(player, level, hand, entity, hit) -> {
         if (!level.isClientSide() && entity instanceof GreenMerchantEntity villager && P.entityTags(villager).contains("hs_cambista")) {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp && !sp.isSpectator()) {
               if (!AuthManager.getInstance().isAuthenticated(sp.getUUID())) {
                  return InteractionResult.FAIL;
               }

               if (!Feature.CAMBISTA.on()) {
                  SeasonGates.tellClosed(sp, Feature.CAMBISTA);
                  return InteractionResult.FAIL;
               }

               Cambista.CambistaMerchant merchant = new Cambista.CambistaMerchant(sp, villager);
               merchant.openTradingScreen(sp, Component.literal("Cambista del Casino"), 1);
            }

            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.PASS;
         }
      });
   }

   public static boolean spawn(ServerLevel level, double x, double y, double z, float yaw) {
      GreenMerchantEntity villager = (GreenMerchantEntity)ar.hombrosafio.compat.P.create(GreenMerchants.TYPE, level, EntitySpawnReason.COMMAND);
      if (villager == null) {
         return false;
      }

      P.snapTo(villager, x, y, z, yaw, 0.0F);
      villager.setYHeadRot(yaw);
      villager.setYBodyRot(yaw);
      villager.addTag("hs_cambista");
      villager.setNoAi(true);
      villager.setPersistenceRequired();
      P.setPermanentlyInvulnerable(villager, true);
      villager.setCustomName(Component.literal("Cambista del Casino"));
      villager.setCustomNameVisible(true);
      return level.addFreshEntity(villager);
   }

   public static boolean removeNearest(ServerPlayer p) {
      List<GreenMerchantEntity> found = cambistas(p);
      if (found.isEmpty()) {
         return false;
      }

      ((GreenMerchantEntity)found.stream().min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).get()).discard();
      return true;
   }

   private static List<GreenMerchantEntity> cambistas(ServerPlayer p) {
      return p.level().getEntitiesOfClass(GreenMerchantEntity.class, p.getBoundingBox().inflate(8.0), v -> P.entityTags(v).contains("hs_cambista"));
   }

   private static int say(ServerPlayer p, String message) {
      p.sendSystemMessage(Component.literal(message), true);
      return 1;
   }

   public static final class CambistaMerchant extends AbstractVillager {
      private final ServerPlayer player;
      private final GreenMerchantEntity npc;
      private Cambista.CambistaOffers offers;

      public CambistaMerchant(ServerPlayer player, GreenMerchantEntity npc) {
         super(GreenMerchants.TYPE, npc.level());
         this.player = player;
         this.npc = npc;
         this.offers = createOffers();
         this.setPos(npc.getX(), npc.getY(), npc.getZ());
         this.setTradingPlayer(player);
      }

      public MerchantOffers getOffers() {
         if (this.offers == null) {
            this.offers = createOffers();
         }

         return this.offers;
      }

      public void overrideOffers(MerchantOffers o) {
         if (o instanceof Cambista.CambistaOffers co) {
            this.offers = co;
         } else {
            this.offers = new Cambista.CambistaOffers();
            if (o != null) {
               this.offers.addAll(o);
            }
         }
      }

      private static Cambista.CambistaOffers createOffers() {
         Cambista.CambistaOffers list = new Cambista.CambistaOffers();
         list.add(new MerchantOffer(new ItemCost(Casino.chip(ChipTier.ORANGE), 1), new ItemStack(Casino.chip(ChipTier.BLUE), 1), Integer.MAX_VALUE, 0, 0.0F));
         list.add(new MerchantOffer(new ItemCost(Casino.chip(ChipTier.BLUE), 1), new ItemStack(Casino.chip(ChipTier.ORANGE), 1), Integer.MAX_VALUE, 0, 0.0F));
         list.add(new MerchantOffer(new ItemCost(Casino.chip(ChipTier.BLUE), 100), new ItemStack(Casino.chip(ChipTier.GREEN), 1), Integer.MAX_VALUE, 0, 0.0F));
         list.add(new MerchantOffer(new ItemCost(Casino.chip(ChipTier.GREEN), 1), new ItemStack(Casino.chip(ChipTier.BLUE), 100), Integer.MAX_VALUE, 0, 0.0F));
         list.add(new MerchantOffer(new ItemCost(Casino.chip(ChipTier.GREEN), 100), new ItemStack(Casino.chip(ChipTier.RED), 1), Integer.MAX_VALUE, 0, 0.0F));
         list.add(new MerchantOffer(new ItemCost(Casino.chip(ChipTier.RED), 1), new ItemStack(Casino.chip(ChipTier.GREEN), 100), Integer.MAX_VALUE, 0, 0.0F));
         return list;
      }

      public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
         return null;
      }

      protected void rewardTradeXp(MerchantOffer offer) {
      }

      protected void updateTrades(ServerLevel level) {
      }

      public void notifyTrade(MerchantOffer offer) {
         offer.resetUses();
         this.npc.playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
      }

      public boolean showProgressBar() {
         return false;
      }

      public boolean canRestock() {
         return false;
      }

      public boolean isClientSide() {
         return false;
      }

      public boolean stillValid(Player p) {
         return p == this.player && p.isAlive() && this.npc.isAlive() && this.npc.level() == p.level() && p.distanceToSqr(this.npc) <= 64.0;
      }
   }

   public static final class CambistaOffers extends MerchantOffers {
      public MerchantOffer getRecipeFor(ItemStack item1, ItemStack item2, int selectionHint) {
         if (selectionHint > 0 && selectionHint < this.size()) {
            MerchantOffer hintOffer = (MerchantOffer)this.get(selectionHint);
            if (hintOffer.satisfiedBy(item1, item2)) {
               return hintOffer;
            }
         }

         for (MerchantOffer offer : this) {
            if (offer.satisfiedBy(item1, item2)) {
               return offer;
            }
         }

         return null;
      }

      public Cambista.CambistaOffers copy() {
         Cambista.CambistaOffers copy = new Cambista.CambistaOffers();

         for (MerchantOffer offer : this) {
            copy.add(offer.copy());
         }

         return copy;
      }
   }
}
