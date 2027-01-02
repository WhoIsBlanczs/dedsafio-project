package ar.hombrosafio.sergio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import ar.hombrosafio.auth.AuthManager;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class SergioEntity extends PathfinderMob implements GeoEntity, InventoryCarrier {
   private static final EntityDataAccessor<Integer> TALKING = SynchedEntityData.defineId(SergioEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> ICON = SynchedEntityData.defineId(SergioEntity.class, EntityDataSerializers.BYTE);
   public static final byte ICON_NONE = 0;
   public static final byte ICON_LISTENING = 1;
   public static final byte ICON_THINKING = 2;
   public static final byte ICON_TALKING = 3;
   static final int INVENTORY_SIZE = 9;
   public static final float MODEL_SCALE = 0.5F;
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
   private final SimpleContainer inventory = new SimpleContainer(9);
   private UUID listeningTo;
   private int listenTicks;
   private SergioEntity.Order order = SergioEntity.Order.FREE;
   private UUID followTarget;
   private BlockPos gotoTarget;
   private int orderTicks;
   public byte forcedIcon = -1;

   public SergioEntity(EntityType<? extends PathfinderMob> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 48.0);
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(TALKING, 0);
      builder.define(ICON, (byte)0);
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new SergioEntity.OrderGoal());
      this.goalSelector.addGoal(2, new SergioEntity.FaceSpeakerGoal());
      this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.002F) {
         public boolean canUse() {
            return SergioEntity.this.order == SergioEntity.Order.FREE && super.canUse();
         }

         public boolean canContinueToUse() {
            return SergioEntity.this.order == SergioEntity.Order.FREE && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
      this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
   }

   void follow(Player player) {
      this.order = SergioEntity.Order.FOLLOW;
      this.followTarget = player.getUUID();
      this.gotoTarget = null;
      this.orderTicks = 0;
   }

   void goTo(BlockPos pos) {
      this.order = SergioEntity.Order.GOTO;
      this.gotoTarget = pos.immutable();
      this.followTarget = null;
      this.orderTicks = 0;
      this.getNavigation().stop();
   }

   void stay() {
      this.order = SergioEntity.Order.STAY;
      this.followTarget = null;
      this.gotoTarget = null;
      this.orderTicks = 0;
      this.getNavigation().stop();
   }

   void free() {
      this.order = SergioEntity.Order.FREE;
      this.followTarget = null;
      this.gotoTarget = null;
      this.orderTicks = 0;
   }

   public SergioEntity.Order order() {
      return this.order;
   }

   public String followingName() {
      if (this.order == SergioEntity.Order.FOLLOW && this.followTarget != null) {
         Player p = this.level().getPlayerByUUID(this.followTarget);
         return p == null ? null : p.getName().getString();
      } else {
         return null;
      }
   }

   BlockPos gotoTarget() {
      return this.gotoTarget;
   }

   public void listenTo(Player player, int ticks) {
      this.listeningTo = player.getUUID();
      this.listenTicks = Math.max(this.listenTicks, ticks);
      if (this.order == SergioEntity.Order.FREE) {
         this.getNavigation().stop();
      }
   }

   public void startTalking(int ticks) {
      this.entityData.set(TALKING, Math.max((Integer)this.entityData.get(TALKING), ticks));
   }

   public boolean isTalking() {
      return (Integer)this.entityData.get(TALKING) > 0;
   }

   public byte icon() {
      return (Byte)this.entityData.get(ICON);
   }

   public void setIcon(byte icon) {
      if ((Byte)this.entityData.get(ICON) != icon) {
         this.entityData.set(ICON, icon);
      }
   }

   public SimpleContainer getInventory() {
      return this.inventory;
   }

   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (held.isEmpty() || player.isSpectator()) {
         return InteractionResult.PASS;
      } else if (this.level().isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (!(player instanceof ServerPlayer sp && AuthManager.getInstance().isAuthenticated(sp.getUUID()))) {
         return InteractionResult.FAIL;
      } else if (!this.inventory.canAddItem(held)) {
         SergioBrain.sayNow(this, "ya no me cabe nada we, tengo las manos llenas");
         return InteractionResult.FAIL;
      } else {
         ItemStack given = held.copy();
         ItemStack rest = this.inventory.addItem(given);
         int taken = given.getCount() - rest.getCount();
         held.shrink(taken);
         this.level().playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.4F, 1.2F);
         SergioBrain.onGift(this, sp, given.copyWithCount(taken));
         return InteractionResult.SUCCESS;
      }
   }

   private void pickUpThrownItems(ServerLevel level) {
      for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(1.2, 0.6, 1.2))) {
         if (item.isAlive() && !item.hasPickUpDelay() && item.getOwner() instanceof ServerPlayer thrower) {
            ItemStack stack = item.getItem();
            if (this.inventory.canAddItem(stack)) {
               ItemStack copy = stack.copy();
               ItemStack rest = this.inventory.addItem(copy);
               int taken = copy.getCount() - rest.getCount();
               if (taken > 0) {
                  this.take(item, taken);
                  if (rest.isEmpty()) {
                     item.discard();
                  } else {
                     item.setItem(rest);
                  }

                  SergioBrain.onGift(this, thrower, stack.copyWithCount(taken));
               }
            }
         }
      }
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
      super.addAdditionalSaveData(output$);
      this.writeInventoryToTag(output.tag(), output.lookup());
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
      super.readAdditionalSaveData(input$);
      this.readInventoryFromTag(input.tag(), input.lookup());
      this.setPersistenceRequired();
   }

   protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
      super.dropCustomDeathLoot(level, source, killedByPlayer);

      for (ItemStack stack : this.inventory.removeAllItems()) {
         P.spawnAtLocation(this, level, stack);
      }
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel level) {
         int talking = (Integer)this.entityData.get(TALKING);
         if (talking > 0) {
            this.entityData.set(TALKING, talking - 1);
         }

         if (this.listenTicks > 0 && --this.listenTicks == 0) {
            this.listeningTo = null;
         }

         if (this.tickCount % 10 == 0) {
            this.pickUpThrownItems(level);
         }
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return super.hurt(source, amount);
      }

      if (source.getEntity() instanceof ServerPlayer player) {
         if (player.isCreative() && player.isShiftKeyDown()) {
            return super.hurt(source, amount);
         }

         SergioBrain.onHit(this, player);
      }

      return false;
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   protected Component getTypeName() {
      return Component.literal("Sergio");
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(this, "movement", 5, state -> state.setAndContinue(RawAnimation.begin().thenLoop(state.isMoving() ? "animation.sergio.walk" : "animation.sergio.idle"))
         )
      );
      controllers.add(
         new AnimationController(this, "talk", 3, state -> this.isTalking() ? state.setAndContinue(RawAnimation.begin().thenLoop("animation.sergio.talk")) : PlayState.STOP
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }

   private final class FaceSpeakerGoal extends Goal {
      FaceSpeakerGoal() {
         this.setFlags(EnumSet.of(Flag.LOOK));
      }

      private Player speaker() {
         return SergioEntity.this.listeningTo == null ? null : SergioEntity.this.level().getPlayerByUUID(SergioEntity.this.listeningTo);
      }

      public boolean canUse() {
         Player p = this.speaker();
         return SergioEntity.this.listenTicks > 0
            && SergioEntity.this.order != SergioEntity.Order.FOLLOW
            && p != null
            && p.distanceToSqr(SergioEntity.this) < 1024.0;
      }

      public void tick() {
         Player p = this.speaker();
         if (p != null) {
            SergioEntity.this.getLookControl().setLookAt(p, 30.0F, 30.0F);
         }
      }
   }

   public enum Order {
      FREE,
      FOLLOW,
      GOTO,
      STAY;
   }

   private final class OrderGoal extends Goal {
      private static final int FOLLOW_MAX_TICKS = 18000;
      private static final int GOTO_MAX_TICKS = 800;
      private static final int STAY_MAX_TICKS = 12000;

      OrderGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         return SergioEntity.this.order != SergioEntity.Order.FREE;
      }

      public boolean canContinueToUse() {
         return SergioEntity.this.order != SergioEntity.Order.FREE;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void stop() {
         SergioEntity.this.getNavigation().stop();
      }

      public void tick() {
         SergioEntity.this.orderTicks++;
         switch (SergioEntity.this.order) {
            case FOLLOW:
               Player p = SergioEntity.this.followTarget == null ? null : SergioEntity.this.level().getPlayerByUUID(SergioEntity.this.followTarget);
               if (p == null || !p.isAlive() || p.isSpectator() || SergioEntity.this.orderTicks > 18000) {
                  SergioEntity.this.free();
                  return;
               }

               double d = SergioEntity.this.distanceToSqr(p);
               if (d > 1600.0) {
                  if (p.onGround()) {
                     SergioEntity.this.teleportTo(p.getX(), p.getY(), p.getZ());
                     SergioEntity.this.getNavigation().stop();
                  }

                  return;
               }

               SergioEntity.this.getLookControl().setLookAt(p, 30.0F, 30.0F);
               if (SergioEntity.this.orderTicks % 10 == 0) {
                  if (d > 12.25) {
                     SergioEntity.this.getNavigation().moveTo(p, d > 144.0 ? 1.5 : 1.15);
                  } else {
                     SergioEntity.this.getNavigation().stop();
                  }
               }
               break;
            case GOTO:
               if (SergioEntity.this.gotoTarget == null || SergioEntity.this.orderTicks > 800) {
                  SergioEntity.this.stay();
                  return;
               }

               if (SergioEntity.this.blockPosition().distSqr(SergioEntity.this.gotoTarget) <= 2.0) {
                  SergioEntity.this.stay();
                  return;
               }

               if (SergioEntity.this.orderTicks % 20 == 1 || SergioEntity.this.getNavigation().isDone()) {
                  SergioEntity.this.getNavigation()
                     .moveTo(SergioEntity.this.gotoTarget.getX() + 0.5, SergioEntity.this.gotoTarget.getY(), SergioEntity.this.gotoTarget.getZ() + 0.5, 1, 1.1);
               }
               break;
            case STAY:
               SergioEntity.this.getNavigation().stop();
               if (SergioEntity.this.orderTicks > 12000) {
                  SergioEntity.this.free();
               }
         }
      }
   }
}
