package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.space.RedPlanetWorld;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

public final class GlebaHeadcrab extends Monster {
   public static final int BITE_INTERVAL = 13;
   public static final float BITE_DAMAGE = 2.0F;
   private static final EntityDataAccessor<Integer> HOST = SynchedEntityData.defineId(GlebaHeadcrab.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(GlebaHeadcrab.class, EntityDataSerializers.BOOLEAN);
   private UUID host;
   private int biteDelay = 13;

   public GlebaHeadcrab(EntityType<? extends GlebaHeadcrab> type, Level level) {
      super(type, level);
      this.xpReward = 5;
   }

   public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
      return RedPlanetWorld.is(this.level()) || super.checkSpawnRules(level, reason);
   }

   protected void defineSynchedData(Builder b) {
      super.defineSynchedData(b);
      b.define(HOST, -1);
      b.define(CLIMBING, false);
   }

   protected PathNavigation createNavigation(Level l) {
      return new WallClimberNavigation(this, l);
   }

   public boolean onClimbable() {
      return !this.attached() && (Boolean)this.entityData.get(CLIMBING);
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.45F));
      this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
      this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8));
      this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
   }

   public UUID hostUuid() {
      return this.host;
   }

   public int hostEntityId() {
      return (Integer)this.entityData.get(HOST);
   }

   public boolean attached() {
      return this.host != null || this.hostEntityId() >= 0;
   }

   public boolean canBePickedFromInside() {
      return !this.attached();
   }

   public boolean attach(ServerPlayer player) {
      if (this.isAlive() && this.host == null && player.isAlive() && !player.isCreative() && !player.isSpectator()) {
         for (GlebaHeadcrab crab : this.level().getEntitiesOfClass(GlebaHeadcrab.class, player.getBoundingBox().inflate(3.0))) {
            if (crab != this && crab.isAlive() && player.getUUID().equals(crab.hostUuid())) {
               return false;
            }
         }

         this.host = player.getUUID();
         this.entityData.set(HOST, player.getId());
         this.biteDelay = 13;
         this.setTarget(null);
         this.getNavigation().stop();
         this.setNoAi(true);
         this.setNoGravity(true);
         this.setPersistenceRequired();
         this.positionOnHead(player);
         this.playSound(GlebaSounds.of(this, "attach"), 0.65F, 1.0F);
         return true;
      } else {
         return false;
      }
   }

   public boolean doHurtTarget(Entity victim) {
      net.minecraft.server.level.ServerLevel l = ((net.minecraft.server.level.ServerLevel)this.level());
      return victim instanceof ServerPlayer player && this.attach(player);
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel l)) return false;
      return this.host != null && source.getEntity() != null && this.host.equals(source.getEntity().getUUID()) ? false : super.hurt(source, amount);
   }

   public void tick() {
      super.tick();
      if (this.isAlive()) {
         if (this.level().isClientSide()) {
            if (this.level().getEntity(this.hostEntityId()) instanceof Player player) {
               this.positionOnHead(player);
            }
         } else if (this.level() instanceof ServerLevel l) {
            this.entityData.set(CLIMBING, this.horizontalCollision);
            if (this.host != null) {
               ServerPlayer player = l.getServer().getPlayerList().getPlayer(this.host);
               if (player == null) {
                  this.entityData.set(HOST, -1);
                  this.setNoGravity(false);
               } else if (player.isAlive() && !player.isSpectator()) {
                  if (player.level() != this.level()) {
                     this.teleport(
                        new DimensionTransition(
                           player.level(), player.getEyePosition().add(0.0, -0.18, 0.0), Vec3.ZERO, player.getYRot(), 0.0F, DimensionTransition.DO_NOTHING
                        )
                     );
                  } else {
                     this.entityData.set(HOST, player.getId());
                     this.setNoGravity(true);
                     this.positionOnHead(player);
                     if (this.getType() == GlebaMobs.RED_BRAIN) {
                        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
                     }

                     if (this.getType() == GlebaMobs.RED_BRAIN && this.tickCount % 40 == 0) {
                        Player ally = l.getNearestPlayer(
                           player.getX(),
                           player.getY(),
                           player.getZ(),
                           3.0,
                           e -> e instanceof ServerPlayer other
                              && other != player
                              && other.isAlive()
                              && !other.isCreative()
                              && !other.isSpectator()
                              && P.isWithinEntityInteractionRange(player, other, 0.0)
                              && player.hasLineOfSight(other)
                        );
                        if (ally != null) {
                           player.attack(ally);
                           player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
                        }
                     }

                     if (--this.biteDelay <= 0) {
                        this.biteDelay = 13;
                        if (P.hurtServer(player, l, this.damageSources().mobAttack(this), (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                           for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.FEET}) {
                              player.getItemBySlot(slot).hurtAndBreak(2, player, slot);
                           }
                        }

                        this.playSound(GlebaSounds.of(this, "attack"), 0.45F, this.getVoicePitch());
                     }
                  }
               } else {
                  this.host = null;
                  this.entityData.set(HOST, -1);
                  this.setNoAi(false);
                  this.setNoGravity(false);
               }
            }
         }
      }
   }

   private void positionOnHead(Player player) {
      this.setPos(player.getX(), player.getEyeY() - 0.18, player.getZ());
      this.setYRot(player.getYRot());
      this.yBodyRot = this.getYRot();
      this.yHeadRot = this.getYRot();
      this.setDeltaMovement(0.0, 0.0, 0.0);
   }

   protected SoundEvent getAmbientSound() {
      return GlebaSounds.of(this, "idle");
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return GlebaSounds.of(this, "hurt");
   }

   protected SoundEvent getDeathSound() {
      return GlebaSounds.of(this, "death");
   }

   protected void playStepSound(BlockPos pos, BlockState state) {
      if (!this.attached()) {
         this.playSound(GlebaSounds.of(this, "step"), 0.1F, this.getVoicePitch());
      }
   }

   protected float getSoundVolume() {
      return 0.3F;
   }

   public int getAmbientSoundInterval() {
      return 220;
   }

   public boolean isPushable() {
      return !this.attached() && super.isPushable();
   }

   public void push(Entity e) {
      if (!this.attached()) {
         super.push(e);
      }
   }

   public void waitForHost() {
      this.entityData.set(HOST, -1);
      this.setNoGravity(false);
      this.setPersistenceRequired();
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out$) {
      ValueOutput out = new ValueOutput(out$, this.registryAccess());
      super.addAdditionalSaveData(out$);
      if (this.host != null) {
         out.putString("GlebaHost", this.host.toString());
      }

      out.putInt("BiteDelay", this.biteDelay);
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
      super.readAdditionalSaveData(in$);

      try {
         this.host = UUID.fromString(in.getStringOr("GlebaHost", ""));
      } catch (IllegalArgumentException ex) {
         this.host = null;
      }

      this.biteDelay = Math.clamp(in.getIntOr("BiteDelay", 13), 1, 13);
      if (this.host != null) {
         this.setNoAi(true);
      }
   }
}
