package ar.hombrosafio;

import ar.hombrosafio.MerchantTradeCatalog.Buy;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class GreenMerchantEntity extends AbstractVillager implements GeoEntity {
   static final String REBOOT_PENDING_TAG = "HombrosafioMerchantRebootPending";
   private static final Codec<Map<String, Integer>> CUSTOMER_CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT);
   private int merchantXp;
   private final int[] dailyUses = new int[7];
   private long lastRestockDay = Long.MIN_VALUE;
   private UUID owner;
   private String ownerName = "";
   private MerchantKind kind;
   private List<Buy> buyCatalog;
   private final Map<String, Integer> customerTrades = new LinkedHashMap();
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

   public GreenMerchantEntity(EntityType<? extends AbstractVillager> type, Level level) {
      super(type, level);
      this.kind = MerchantKind.random(this.getRandom());
      this.setPersistenceRequired();
      this.setNoAi(true);
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.18).add(Attributes.FOLLOW_RANGE, 16.0);
   }

   protected void registerGoals() {
   }

   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (player.isSpectator() || !this.isAlive()) {
         return InteractionResult.PASS;
      }

      if (this.level().isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (player instanceof ServerPlayer serverPlayer) {
         if (!AuthManager.getInstance().isAuthenticated(player.getUUID())) {
            return InteractionResult.FAIL;
         }

         if (this.entityTags().contains("hs_cambista")) {
            return InteractionResult.PASS;
         }

         if (!Feature.COMERCIANTES.on()) {
            SeasonGates.tellClosed(serverPlayer, Feature.COMERCIANTES);
            return InteractionResult.FAIL;
         }

         if (this.isTrading() && this.getTradingPlayer() != player) {
            return InteractionResult.FAIL;
         }

         if (hand == InteractionHand.MAIN_HAND) {
            if (this.owner == null) {
               this.setOwner(serverPlayer);
            }

            if (this.isOwner(player)) {
               this.ownerName = player.getName().getString();
            }

            this.openFor(serverPlayer);
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.FAIL;
      }
   }

   protected void updateTrades(ServerLevel level) {
      this.offers = GreenMerchants.createOffers(this.kind, this.merchantXp, this.dailyUses, this.catalog());
   }

   private List<Buy> catalog() {
      if (this.buyCatalog == null) {
         this.buyCatalog = MerchantTradeCatalog.roll(this.getRandom());
      }

      return this.buyCatalog;
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
      super.addAdditionalSaveData(output$);
      this.writeMerchantState(output);
   }

   private void writeMerchantState(ValueOutput output) {
      if (this.owner != null) {
         output.putString("HombrosafioMerchantOwner", this.owner.toString());
      }

      output.putString("HombrosafioMerchantOwnerName", this.ownerName);
      output.putString("HombrosafioMerchantKind", this.kind.id);
      output.putInt("HombrosafioMerchantXp", this.merchantXp);
      output.putIntArray("HombrosafioMerchantDailyUses", this.dailyUses);
      output.putLong("HombrosafioMerchantRestockDay", this.lastRestockDay);
      output.store("HombrosafioMerchantCatalog", MerchantTradeCatalog.CODEC, this.catalog());
      output.store("HombrosafioMerchantCustomers", CUSTOMER_CODEC, this.customerTrades);
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
      super.readAdditionalSaveData(input$);
      this.readMerchantState(input);
      this.setNoAi(true);
      this.setAge(0);
      this.setPersistenceRequired();
   }

   private void readMerchantState(ValueInput input) {
      this.owner = null;

      try {
         this.owner = UUID.fromString(input.getStringOr("HombrosafioMerchantOwner", ""));
      } catch (IllegalArgumentException var4) {
      }

      this.ownerName = input.getStringOr("HombrosafioMerchantOwnerName", "");
      if (this.ownerName.length() > 32) {
         this.ownerName = this.ownerName.substring(0, 32);
      }

      this.kind = MerchantKind.fromId(input.getStringOr("HombrosafioMerchantKind", MerchantKind.BAGS.id));
      this.merchantXp = Math.clamp(input.getIntOr("HombrosafioMerchantXp", 0), 0, 30);
      Arrays.fill(this.dailyUses, 0);
      int[] savedUses = (int[])input.getIntArray("HombrosafioMerchantDailyUses").orElse(new int[0]);

      for (int i = 0; i < Math.min(savedUses.length, this.dailyUses.length); i++) {
         this.dailyUses[i] = Math.clamp(savedUses[i], 0, GreenMerchants.dailyLimit());
      }

      this.lastRestockDay = input.getLongOr("HombrosafioMerchantRestockDay", Long.MIN_VALUE);
      this.buyCatalog = (List<Buy>)input.read("HombrosafioMerchantCatalog", MerchantTradeCatalog.CODEC)
         .filter(MerchantTradeCatalog::isValid)
         .orElseGet(() -> MerchantTradeCatalog.roll(RandomSource.create(this.getUUID().getMostSignificantBits() ^ this.getUUID().getLeastSignificantBits())));
      this.customerTrades.clear();
      input.read("HombrosafioMerchantCustomers", CUSTOMER_CODEC).ifPresent(saved -> saved.forEach((id, count) -> {
         try {
            String validId = UUID.fromString(id).toString();
            if (count > 0) {
               this.customerTrades.put(validId, Math.min(count, 50));
            }
         } catch (IllegalArgumentException var4x) {
         }
      }));
      this.offers = null;
   }

   public void notifyTrade(MerchantOffer offer) {
      int index = this.getOffers().indexOf(offer);
      if (index >= 0
         && GreenMerchants.requiredLevel(offer, index) <= GreenMerchants.levelForXp(this.merchantXp)
         && this.dailyUses[index] < GreenMerchants.dailyLimit()) {
         this.dailyUses[index]++;
         super.notifyTrade(offer);
         if (this.getTradingPlayer() instanceof ServerPlayer player) {
            this.customerTrades.compute(player.getUUID().toString(), (id, count) -> Math.min(50, (count == null ? 0 : count) + 1));
         }
      }
   }

   protected SoundEvent getAmbientSound() {
      return MerchantSounds.IDLE;
   }

   public int getAmbientSoundInterval() {
      return 400;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return MerchantSounds.HURT;
   }

   protected SoundEvent getDeathSound() {
      return MerchantSounds.SHUTDOWN;
   }

   public SoundEvent getNotifyTradeSound() {
      return MerchantSounds.TRADE;
   }

   protected SoundEvent getTradeUpdatedSound(boolean valid) {
      return valid ? MerchantSounds.READY : MerchantSounds.ERROR;
   }

   public void playCelebrateSound() {
      this.playSound(MerchantSounds.TRADE, 0.65F, 1.0F);
   }

   protected float getSoundVolume() {
      return 0.65F;
   }

   protected void rewardTradeXp(MerchantOffer offer) {
      if (!this.entityTags().contains("hs_cambista") && offer.shouldRewardExp() && this.level() instanceof ServerLevel serverLevel) {
         ExperienceOrb.award(serverLevel, this.position().add(0.0, 0.5, 0.0), 2 * (3 + this.getRandom().nextInt(4)));
      }
   }

   public int getVillagerXp() {
      return this.merchantXp;
   }

   public void overrideXp(int xp) {
      if (!this.entityTags().contains("hs_cambista")) {
         this.merchantXp = Math.clamp(xp, 0, 30);
         GreenMerchants.updateAvailability(this.getOffers(), this.merchantXp, this.dailyUses);
         this.syncTradingMenu();
      }
   }

   public MerchantOffers getOffers() {
      this.restockForNewDay();
      MerchantOffers current = super.getOffers();
      if (!this.entityTags().contains("hs_cambista")) {
         this.applyCustomerDiscount(current, this.getTradingPlayer());
      }

      return current;
   }

   public void setTradingPlayer(Player player) {
      super.setTradingPlayer(player);
      if (this.offers != null && !this.entityTags().contains("hs_cambista")) {
         this.applyCustomerDiscount(this.offers, player);
      }
   }

   private void applyCustomerDiscount(MerchantOffers current, Player player) {
      GreenMerchants.applyDiscounts(current, player == null ? 0 : (Integer)this.customerTrades.getOrDefault(player.getUUID().toString(), 0));
   }

   public void tick() {
      if (!this.isNoAi()) {
         this.setNoAi(true);
         this.getNavigation().stop();
      }

      if (this.isTrading() || Math.floorMod(this.tickCount + this.getId(), 20) == 0) {
         this.restockForNewDay();
      }

      super.tick();
      if (this.getTradingPlayer() != null && !this.stillValid(this.getTradingPlayer())) {
         this.setTradingPlayer(null);
      }
   }

   private void restockForNewDay() {
      if (this.level() instanceof ServerLevel && !this.entityTags().contains("hs_cambista")) {
         long day = Math.floorDiv(this.level().getOverworldClockTime(), 24000L);
         if (this.lastRestockDay == Long.MIN_VALUE) {
            this.lastRestockDay = day;
         } else if (day < this.lastRestockDay) {
            this.lastRestockDay = day;
         } else if (day != this.lastRestockDay) {
            this.lastRestockDay = day;
            Arrays.fill(this.dailyUses, 0);
            if (this.offers != null) {
               GreenMerchants.updateAvailability(this.offers, this.merchantXp, this.dailyUses);
               this.syncTradingMenu();
            }
         }
      }
   }

   private void syncTradingMenu() {
      if (this.getTradingPlayer() instanceof ServerPlayer player && player.containerMenu instanceof MerchantMenu menu) {
         player.sendMerchantOffers(menu.containerId, this.getOffers(), GreenMerchants.levelForXp(this.merchantXp), this.merchantXp, true, this.canRestock());
         menu.updateSellItem();
         menu.broadcastChanges();
      }
   }

   public boolean showProgressBar() {
      return !this.entityTags().contains("hs_cambista");
   }

   public boolean canRestock() {
      return !this.entityTags().contains("hs_cambista");
   }

   public boolean stillValid(Player player) {
      return this.getTradingPlayer() == player
         && this.isAlive()
         && player.isAlive()
         && !player.isSpectator()
         && player.level() == this.level()
         && this.distanceToSqr(player) <= 64.0
         && AuthManager.getInstance().isAuthenticated(player.getUUID());
   }

   public MerchantKind kind() {
      return this.kind;
   }

   public UUID ownerId() {
      return this.owner;
   }

   public String ownerName() {
      return this.ownerName;
   }

   public boolean isOwner(Player player) {
      return this.owner != null && this.owner.equals(player.getUUID());
   }

   public void setOwner(ServerPlayer player) {
      this.owner = player.getUUID();
      this.ownerName = player.getName().getString();
   }

   private void openFor(ServerPlayer player) {
      player.closeContainer();
      this.setTradingPlayer(player);
      final MutableComponent title = Component.translatable("gui.hombrosafio.merchant.owner", new Object[]{this.ownerName});
      OptionalInt opened = player.openMenu(new ExtendedScreenHandlerFactory<Integer>() {
         public Integer getScreenOpeningData(ServerPlayer viewer) {
            return GreenMerchantEntity.this.kind.ordinal() | (GreenMerchantEntity.this.isOwner(viewer) ? 256 : 0);
         }

         public Component getDisplayName() {
            return title;
         }

         public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
            return new ManagedMerchantMenu(id, inventory, GreenMerchantEntity.this, viewer);
         }
      });
      if (opened.isPresent()) {
         player.sendMerchantOffers(opened.getAsInt(), this.getOffers(), GreenMerchants.levelForXp(this.merchantXp), this.merchantXp, true, this.canRestock());
      } else {
         this.setTradingPlayer(null);
      }
   }

   public ItemStack collectedItem() {
      this.restockForNewDay();
      ItemStack item = new ItemStack(GreenMerchants.DORMANT_ITEM);
      TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, this.level().registryAccess());
      this.writeMerchantState(output);
      item.set(DataComponents.CUSTOM_DATA, CustomData.of(output.buildResult()));
      item.set(DataComponents.MAX_STACK_SIZE, 1);
      if (this.getCustomName() != null) {
         item.set(DataComponents.CUSTOM_NAME, this.getCustomName());
      }

      return item;
   }

   public void initializeFromItem(ItemStack item, ServerPlayer placer) {
      CustomData data = (CustomData)item.get(DataComponents.CUSTOM_DATA);
      if (data != null && data.copyTag().contains("HombrosafioMerchantKind")) {
         this.readMerchantState(TagValueInput.create(ProblemReporter.DISCARDING, this.level().registryAccess(), data.copyTag()));
      }

      if (this.owner == null) {
         this.setOwner(placer);
      } else if (this.isOwner(placer)) {
         this.ownerName = placer.getName().getString();
      }

      if (this.isOwner(placer) && data != null && data.copyTag().getBooleanOr("HombrosafioMerchantRebootPending", false)) {
         this.kind = this.kind.another(this.getRandom());
         this.merchantXp = 0;
         this.buyCatalog = MerchantTradeCatalog.roll(this.getRandom());
         this.customerTrades.clear();
         this.offers = null;
      }
   }

   private boolean canManage(ServerPlayer player) {
      return !this.entityTags().contains("hs_cambista")
         && this.isOwner(player)
         && this.stillValid(player)
         && player.containerMenu instanceof ManagedMerchantMenu menu
         && menu.merchant() == this;
   }

   public boolean shutdown(ServerPlayer player) {
      if (!this.canManage(player)) {
         return false;
      }

      ItemStack item = this.collectedItem();
      player.closeContainer();
      this.discard();
      if (!player.getInventory().add(item)) {
         player.drop(item, false, Prediction.SERVER_ONLY);
      }

      this.level().playSound(null, this.getX(), this.getY(), this.getZ(), MerchantSounds.SHUTDOWN, SoundSource.BLOCKS, 0.8F, 0.8F);
      return true;
   }

   public boolean restart(ServerPlayer player) {
      if (!this.canManage(player)) {
         return false;
      } else {
         ItemStack item = this.collectedItem();
         CompoundTag tag = ((CustomData)item.get(DataComponents.CUSTOM_DATA)).copyTag();
         tag.putBoolean("HombrosafioMerchantRebootPending", true);
         item.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
         player.closeContainer();
         if (this.level() instanceof ServerLevel server
            && GreenMerchants.DORMANT_BLOCK.placeFigure(server, this.blockPosition(), Direction.fromYRot(this.getYRot()), item)) {
            this.discard();
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), MerchantSounds.SHUTDOWN, SoundSource.BLOCKS, 0.8F, 0.8F);
            player.sendOverlayMessage(Component.translatable("message.hombrosafio.merchant.reboot_pickup"));
            return true;
         } else {
            player.sendOverlayMessage(Component.translatable("message.hombrosafio.merchant.reboot_space"));
            return false;
         }
      }
   }

   public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
      return null;
   }

   public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
      return reason == EntitySpawnReason.SPAWN_ITEM_USE
         || reason == EntitySpawnReason.DISPENSER
         || reason == EntitySpawnReason.COMMAND
         || reason == EntitySpawnReason.LOAD
         || reason == EntitySpawnReason.DIMENSION_TRAVEL;
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController("movement", 6, state -> {
         String animation = this.isPassenger() ? "animation.comerciante.sit" : (state.isMoving() ? "animation.comerciante.walk" : "animation.comerciante.idle");
         return state.setAndContinue(RawAnimation.begin().thenLoop(animation));
      }));
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }
}
