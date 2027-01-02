package ar.hombrosafio.juggernaut;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PiglinJuggernaut extends PathfinderMob implements GeoEntity {
   public static final float CHARGE_DAMAGE = 42.0F;
   public static final float CLEAVE_DAMAGE = 44.0F;
   public static final float SLAM_DAMAGE = 47.0F;
   public static final double CLEAVE_REACH = 6.0;
   public static final double SLAM_REACH = 6.0;
   public static final double CHARGE_HIT_RANGE = 2.8;
   public static final int CHARGE_DURATION_TICKS = 24;
   public static final int CLEAVE_DURATION_TICKS = 27;
   public static final int CLEAVE_STRIKE_TICK = 16;
   public static final int SLAM_DURATION_TICKS = 32;
   public static final int SLAM_STRIKE_TICK = 17;
   public static final int ROAR_DURATION_TICKS = 36;
   private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(PiglinJuggernaut.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(PiglinJuggernaut.class, EntityDataSerializers.BOOLEAN);
   public static final DataTicket<Boolean> ENRAGED_TICKET = DataTicket.create("hombrosafio_juggernaut_enraged", Boolean.class);
   public static final DataTicket<Boolean> CHARGING_TICKET = DataTicket.create("hombrosafio_juggernaut_charging", Boolean.class);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private PiglinJuggernaut.AttackType activeAttack = PiglinJuggernaut.AttackType.NONE;
   private int attackTicks;
   private int attackCooldown;
   private int roarTicks;
   private int attackCycle;
   private boolean attackHitResolved;
   private boolean beltDropped;
   private int targetEntityId = -1;
   private Vec3 chargeDirection = Vec3.ZERO;

   public PiglinJuggernaut(EntityType<? extends PiglinJuggernaut> type, Level level) {
      super(type, level);
      this.xpReward = 120;
      this.setPersistenceRequired();
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 350.0)
         .add(Attributes.ATTACK_DAMAGE, 44.0)
         .add(Attributes.MOVEMENT_SPEED, 0.29)
         .add(Attributes.ARMOR, 16.0)
         .add(Attributes.ARMOR_TOUGHNESS, 8.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
         .add(Attributes.FOLLOW_RANGE, 40.0)
         .add(Attributes.STEP_HEIGHT, 1.2);
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(ENRAGED, false);
      builder.define(CHARGING, false);
   }

   public boolean isEnraged() {
      return (Boolean)this.entityData.get(ENRAGED);
   }

   public boolean isCharging() {
      return (Boolean)this.entityData.get(CHARGING);
   }

   public PiglinJuggernaut.AttackType activeAttack() {
      return this.activeAttack;
   }

   public int attackTicks() {
      return this.attackTicks;
   }

   public boolean isBusy() {
      return this.roarTicks > 0 || this.activeAttack != PiglinJuggernaut.AttackType.NONE;
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.12, true) {
         public boolean canUse() {
            return !PiglinJuggernaut.this.isBusy() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !PiglinJuggernaut.this.isBusy() && super.canContinueToUse();
         }

         protected void checkAndPerformAttack(LivingEntity target) {
         }
      });
      this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.75) {
         public boolean canUse() {
            return !PiglinJuggernaut.this.isBusy() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !PiglinJuggernaut.this.isBusy() && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F) {
         public boolean canUse() {
            return !PiglinJuggernaut.this.isBusy() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !PiglinJuggernaut.this.isBusy() && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this) {
         public boolean canUse() {
            return !PiglinJuggernaut.this.isBusy() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !PiglinJuggernaut.this.isBusy() && super.canContinueToUse();
         }
      });
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal(this, IronGolem.class, true));
   }

   public void tick() {
      if (!this.isDeadOrDying() && !this.isRemoved() && this.level() instanceof ServerLevel serverLevel) {
         if (this.roarTicks > 0 || this.activeAttack == PiglinJuggernaut.AttackType.CLEAVE || this.activeAttack == PiglinJuggernaut.AttackType.SLAM) {
            this.getNavigation().stop();
            this.setZza(0.0F);
            this.setXxa(0.0F);
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(0.0, dm.y, 0.0);
         } else if (this.activeAttack == PiglinJuggernaut.AttackType.CHARGE) {
            this.prepareChargeMotion(serverLevel);
         }
      }

      super.tick();
      if (!this.isDeadOrDying() && !this.isRemoved()) {
         if (this.level() instanceof ServerLevel serverLevel) {
            if (!this.isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
               this.triggerEnrage(serverLevel);
            }

            if (this.roarTicks > 0) {
               this.roarTicks--;
               this.getNavigation().stop();
            } else {
               if (this.attackCooldown > 0) {
                  this.attackCooldown--;
               }

               if (this.activeAttack != PiglinJuggernaut.AttackType.NONE) {
                  this.tickActiveAttack(serverLevel);
               } else {
                  if (!this.isNoAi()) {
                     this.tickCombatDecision(serverLevel);
                  }
               }
            }
         }
      } else {
         this.entityData.set(CHARGING, false);
      }
   }

   public void triggerEnrage(ServerLevel level) {
      if (!this.isEnraged()) {
         this.entityData.set(ENRAGED, true);
         this.entityData.set(CHARGING, false);
         this.activeAttack = PiglinJuggernaut.AttackType.NONE;
         this.attackTicks = 0;
         this.roarTicks = 36;
         this.attackCooldown = 12;
         this.getNavigation().stop();
         this.triggerAnim("action", "roar");
         this.playSound(PiglinJuggernautSounds.ROAR, 1.5F, 0.92F);
         level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 1.8, this.getZ(), 24, 0.9, 0.8, 0.9, 0.08);
         level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.5, this.getZ(), 30, 1.1, 0.9, 1.1, 0.06);

         for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.5), this::isValidTarget)) {
            Vec3 push = nearby.position().subtract(this.position());
            Vec3 horiz = new Vec3(push.x, 0.0, push.z);
            if (horiz.lengthSqr() < 1.0E-4) {
               horiz = Vec3.directionFromRotation(0.0F, this.getYRot());
            }

            Vec3 impulse = horiz.normalize().scale(0.85).add(0.0, 0.32, 0.0);
            nearby.push(impulse.x, impulse.y, impulse.z);
         }
      }
   }

   private void tickCombatDecision(ServerLevel level) {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (this.attackCooldown <= 0) {
            double dist = Math.sqrt(this.distanceToSqr(target));
            if (dist > 6.0 && dist <= 18.0 && this.onGround()) {
               this.startCharge(target);
            } else if (dist <= 6.0) {
               int pick = this.attackCycle++ % (this.isEnraged() ? 3 : 2);
               if (pick == 0) {
                  this.startCleave(target);
               } else if (pick == 1) {
                  this.startSlam(target);
               } else if (dist >= 3.5 && this.onGround()) {
                  this.startCharge(target);
               } else {
                  this.startCleave(target);
               }
            }
         }
      }
   }

   public void startCharge(LivingEntity target) {
      if (this.isAlive()) {
         this.activeAttack = PiglinJuggernaut.AttackType.CHARGE;
         this.attackTicks = 24;
         this.attackHitResolved = false;
         this.targetEntityId = target != null ? target.getId() : -1;
         this.entityData.set(CHARGING, true);
         this.getNavigation().stop();
         if (target != null) {
            this.faceEntity(target);
            Vec3 diff = target.position().subtract(this.position());
            Vec3 horiz = new Vec3(diff.x, 0.0, diff.z);
            this.chargeDirection = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : Vec3.directionFromRotation(0.0F, this.getYRot()).normalize();
         } else {
            this.chargeDirection = Vec3.directionFromRotation(0.0F, this.getYRot()).normalize();
         }

         this.playSound(PiglinJuggernautSounds.CHARGE, 1.35F, this.isEnraged() ? 1.06F : 1.0F);
      }
   }

   public void startCleave(LivingEntity target) {
      if (this.isAlive()) {
         this.activeAttack = PiglinJuggernaut.AttackType.CLEAVE;
         this.attackTicks = 27;
         this.attackHitResolved = false;
         this.targetEntityId = target != null ? target.getId() : -1;
         this.entityData.set(CHARGING, false);
         this.getNavigation().stop();
         if (target != null) {
            this.faceEntity(target);
         }

         this.triggerAnim("action", "attack_cleave");
         this.playSound(PiglinJuggernautSounds.CLEAVE, 1.35F, this.isEnraged() ? 1.05F : 1.0F);
      }
   }

   public void startSlam(LivingEntity target) {
      if (this.isAlive()) {
         this.activeAttack = PiglinJuggernaut.AttackType.SLAM;
         this.attackTicks = 32;
         this.attackHitResolved = false;
         this.targetEntityId = target != null ? target.getId() : -1;
         this.entityData.set(CHARGING, false);
         this.getNavigation().stop();
         if (target != null) {
            this.faceEntity(target);
         }

         this.triggerAnim("action", "attack_slam");
         this.playSound(PiglinJuggernautSounds.ROAR, 0.95F, 0.76F);
      }
   }

   private void prepareChargeMotion(ServerLevel level) {
      this.getNavigation().stop();
      this.setZza(0.0F);
      this.setXxa(0.0F);
      LivingEntity tracked = this.resolveTrackedTarget(level);
      if (tracked != null && this.attackTicks > 18) {
         Vec3 toTarget = tracked.position().subtract(this.position());
         Vec3 horiz = new Vec3(toTarget.x, 0.0, toTarget.z);
         if (horiz.lengthSqr() > 1.0E-4) {
            this.chargeDirection = horiz.normalize();
         }
      }

      this.faceDirection(this.chargeDirection);
      double speed = this.isEnraged() ? 0.68 : 0.58;
      Vec3 step = new Vec3(this.chargeDirection.x * speed, this.isNoGravity() ? 0.0 : this.getDeltaMovement().y, this.chargeDirection.z * speed);
      this.setDeltaMovement(step);
   }

   private void tickActiveAttack(ServerLevel level) {
      LivingEntity tracked = this.resolveTrackedTarget(level);
      switch (this.activeAttack) {
         case NONE:
         default:
            break;
         case CHARGE:
            this.tickCharge(level, tracked);
            break;
         case CLEAVE:
            this.tickCleave(level, tracked);
            break;
         case SLAM:
            this.tickSlam(level, tracked);
      }

      this.attackTicks--;
      if (this.attackTicks <= 0) {
         this.finishAttack();
      }
   }

   private void tickCharge(ServerLevel level, LivingEntity tracked) {
      double speed = this.isEnraged() ? 0.68 : 0.58;
      Vec3 step = new Vec3(this.chargeDirection.x * speed, this.isNoGravity() ? 0.0 : this.getDeltaMovement().y, this.chargeDirection.z * speed);
      if (this.isNoAi()) {
         this.setDeltaMovement(step);
         this.move(MoverType.SELF, new Vec3(step.x, 0.0, step.z));
      }

      level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.25, this.getZ(), 3, 0.45, 0.15, 0.45, 0.02);
      level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.15, this.getZ(), 2, 0.4, 0.1, 0.4, 0.01);
      if (!this.attackHitResolved) {
         AABB ramBox = this.getBoundingBox().inflate(1.25, 0.4, 1.25).expandTowards(this.chargeDirection.scale(1.1));
         List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, ramBox, this::isValidTarget);
         if (!victims.isEmpty()) {
            this.attackHitResolved = true;
            this.playSound(PiglinJuggernautSounds.SLAM, 1.3F, 1.12F);
            level.sendParticles(
               ParticleTypes.EXPLOSION,
               this.getX() + this.chargeDirection.x * 1.2,
               this.getY() + 1.4,
               this.getZ() + this.chargeDirection.z * 1.2,
               2,
               0.3,
               0.3,
               0.3,
               0.0
            );

            for (LivingEntity victim : victims) {
               this.dealCalibratedDamage(level, victim, this.isEnraged() ? 44.0F : 42.0F);
               Vec3 launch = this.chargeDirection.scale(1.65).add(0.0, 0.46, 0.0);
               victim.push(launch.x, launch.y, launch.z);
            }

            this.attackTicks = Math.min(this.attackTicks, 4);
         }
      }
   }

   private void tickCleave(ServerLevel level, LivingEntity tracked) {
      this.getNavigation().stop();
      if (tracked != null && this.attackTicks > 16) {
         this.faceEntity(tracked);
      }

      if (this.attackTicks == 16 && !this.attackHitResolved) {
         this.attackHitResolved = true;
         Vec3 forward = this.getHorizontalForward();
         Vec3 sweepCenter = this.position().add(forward.scale(2.8)).add(0.0, 1.5, 0.0);
         level.sendParticles(ParticleTypes.SWEEP_ATTACK, sweepCenter.x, sweepCenter.y, sweepCenter.z, 6, 1.4, 0.25, 1.4, 0.0);
         level.sendParticles(ParticleTypes.LAVA, sweepCenter.x, sweepCenter.y, sweepCenter.z, 12, 1.5, 0.3, 1.5, 0.05);
         AABB searchBox = this.getBoundingBox().inflate(6.0, 1.8, 6.0);

         for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, searchBox, this::isValidTarget)) {
            Vec3 toVictim = victim.position().subtract(this.position());
            double horizDist = Math.hypot(toVictim.x, toVictim.z);
            if (!(horizDist > 6.0 + victim.getBbWidth() * 0.5)) {
               Vec3 dir = horizDist > 1.0E-4 ? new Vec3(toVictim.x / horizDist, 0.0, toVictim.z / horizDist) : forward;
               if (horizDist <= 1.8 || forward.dot(dir) >= -0.22) {
                  this.dealCalibratedDamage(level, victim, this.isEnraged() ? 46.0F : 44.0F);
                  Vec3 knock = dir.scale(1.18).add(0.0, 0.28, 0.0);
                  victim.push(knock.x, knock.y, knock.z);
               }
            }
         }
      }
   }

   private void tickSlam(ServerLevel level, LivingEntity tracked) {
      this.getNavigation().stop();
      if (tracked != null && this.attackTicks > 17) {
         this.faceEntity(tracked);
      }

      if (this.attackTicks == 17 && !this.attackHitResolved) {
         this.attackHitResolved = true;
         this.playSound(PiglinJuggernautSounds.SLAM, 1.55F, 0.94F);
         Vec3 forward = this.getHorizontalForward();
         Vec3 impactCenter = this.position().add(forward.scale(3.0));

         for (int step = 1; step <= 6; step++) {
            Vec3 crackPos = this.position().add(forward.scale(step * 0.95));
            level.sendParticles(ParticleTypes.LAVA, crackPos.x, this.getY() + 0.2, crackPos.z, 6, 0.45, 0.15, 0.45, 0.06);
            level.sendParticles(ParticleTypes.FLAME, crackPos.x, this.getY() + 0.15, crackPos.z, 8, 0.55, 0.15, 0.55, 0.03);
         }

         level.sendParticles(ParticleTypes.EXPLOSION, impactCenter.x, this.getY() + 0.4, impactCenter.z, 4, 0.9, 0.2, 0.9, 0.0);
         AABB searchBox = this.getBoundingBox().inflate(6.5, 2.2, 6.5);

         for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, searchBox, this::isValidTarget)) {
            Vec3 toVictim = victim.position().subtract(this.position());
            double horizDist = Math.hypot(toVictim.x, toVictim.z);
            double impactDist = Math.hypot(victim.getX() - impactCenter.x, victim.getZ() - impactCenter.z);
            Vec3 dir = horizDist > 1.0E-4 ? new Vec3(toVictim.x / horizDist, 0.0, toVictim.z / horizDist) : forward;
            boolean inForwardShockwave = horizDist <= 6.0 + victim.getBbWidth() * 0.5 && forward.dot(dir) >= 0.2;
            boolean inImpactCrater = impactDist <= 3.6;
            if (inForwardShockwave || inImpactCrater) {
               this.dealCalibratedDamage(level, victim, this.isEnraged() ? 49.0F : 47.0F);
               Vec3 launch = dir.scale(0.85).add(0.0, 0.58, 0.0);
               victim.push(launch.x, launch.y, launch.z);
               victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
            }
         }
      }
   }

   private void finishAttack() {
      PiglinJuggernaut.AttackType finished = this.activeAttack;
      this.activeAttack = PiglinJuggernaut.AttackType.NONE;
      this.attackTicks = 0;
      this.entityData.set(CHARGING, false);

      int baseCooldown = switch (finished) {
         case NONE -> 16;
         case CHARGE -> 26;
         case CLEAVE -> 20;
         case SLAM -> 28;
      };
      this.attackCooldown = this.isEnraged() ? Math.max(10, (int)(baseCooldown * 0.65F)) : baseCooldown;
   }

   public boolean dealCalibratedDamage(ServerLevel level, LivingEntity target, float calibratedPreArmorDamage) {
      DamageSource source = this.damageSources().mobAttack(this);
      float amount = calibratedPreArmorDamage;
      if (target instanceof Player && source.scalesWithDifficulty()) {
         Difficulty difficulty = level.getDifficulty();
         if (difficulty == Difficulty.HARD) {
            amount = calibratedPreArmorDamage * 0.6666667F;
         } else if (difficulty == Difficulty.EASY) {
            amount = (calibratedPreArmorDamage - 1.0F) * 2.0F;
         }
      }

      return target.hurtServer(level, source, amount);
   }

   public boolean doHurtTarget(Entity target) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
      if (target instanceof LivingEntity living) {
         this.startCleave(living);
         return true;
      } else {
         return super.doHurtTarget(target);
      }
   }

   public float getSecondsToDisableBlocking() {
      return 5.0F;
   }

   private boolean isValidTarget(LivingEntity candidate) {
      return candidate != this && candidate.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(candidate)
         ? !(candidate instanceof PiglinJuggernaut)
         : false;
   }

   private LivingEntity resolveTrackedTarget(ServerLevel level) {
      if (this.getTarget() != null && this.getTarget().isAlive()) {
         return this.getTarget();
      } else {
         return this.targetEntityId >= 0 && level.getEntity(this.targetEntityId) instanceof LivingEntity living && living.isAlive() ? living : null;
      }
   }

   private void faceEntity(Entity target) {
      double dx = target.getX() - this.getX();
      double dz = target.getZ() - this.getZ();
      float yaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
      this.setYRot(yaw);
      this.yBodyRot = yaw;
      this.yHeadRot = yaw;
   }

   private void faceDirection(Vec3 dir) {
      float yaw = (float)(Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
      this.setYRot(yaw);
      this.yBodyRot = yaw;
      this.yHeadRot = yaw;
   }

   private Vec3 getHorizontalForward() {
      Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
      Vec3 horiz = new Vec3(forward.x, 0.0, forward.z);
      return horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : new Vec3(0.0, 0.0, 1.0);
   }

   protected SoundEvent getAmbientSound() {
      return PiglinJuggernautSounds.IDLE;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return PiglinJuggernautSounds.HURT;
   }

   protected SoundEvent getDeathSound() {
      return PiglinJuggernautSounds.DEATH;
   }

   protected void playStepSound(BlockPos pos, BlockState state) {
      this.playSound(PiglinJuggernautSounds.STEP, 0.85F, 0.92F + this.random.nextFloat() * 0.12F);
   }

   protected float getSoundVolume() {
      return 1.25F;
   }

   public static boolean isArrowDamage(DamageSource source) {
      return source == null
         ? false
         : source.is(DamageTypes.ARROW) || source.getDirectEntity() instanceof AbstractArrow || source.getEntity() instanceof AbstractArrow;
   }

   public boolean isInvulnerableTo(DamageSource source) {
      return isArrowDamage(source) ? true : super.isInvulnerableTo(source);
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      if (isArrowDamage(source)) {
         return false;
      }

      boolean hurt = super.hurt(source, amount);
      if (hurt && this.isAlive() && this.activeAttack == PiglinJuggernaut.AttackType.NONE && this.roarTicks == 0) {
         this.triggerAnim("action", "hurt");
      }

      return hurt;
   }

   public void die(DamageSource source) {
      this.entityData.set(CHARGING, false);
      if (this.level() instanceof ServerLevel) {
         this.triggerAnim("action", "death");
      }

      super.die(source);
      if (this.level() instanceof ServerLevel serverLevel && !this.beltDropped && PiglinJuggernauts.CINTURON_DORADO != null) {
         this.beltDropped = true;
         boolean alreadySpawned = !serverLevel.getEntitiesOfClass(
               ItemEntity.class, this.getBoundingBox().inflate(4.0), item -> item.getItem().is(PiglinJuggernauts.CINTURON_DORADO)
            )
            .isEmpty();
         if (!alreadySpawned) {
            this.spawnAtLocation(serverLevel, new ItemStack(PiglinJuggernauts.CINTURON_DORADO));
         }
      }
   }

   public void remove(RemovalReason reason) {
      super.remove(reason);
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
      super.addAdditionalSaveData(output$);
      output.putBoolean("Enraged", this.isEnraged());
      output.putInt("AttackCycle", this.attackCycle);
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
      super.readAdditionalSaveData(input$);
      this.entityData.set(ENRAGED, input.getBooleanOr("Enraged", false));
      this.attackCycle = input.getIntOr("AttackCycle", 0);
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController("movement", 4, state -> {
         if (!this.isAlive()) {
            return PlayState.STOP;
         } else if (!(Boolean)state.getDataOrDefault(CHARGING_TICKET, false) && !this.isCharging()) {
            state.setControllerSpeed(this.isEnraged() ? 1.15F : 1.0F);
            String clip = state.isMoving() ? "animation.piglin_juggernaut.walk" : "animation.piglin_juggernaut.idle";
            return state.setAndContinue(RawAnimation.begin().thenLoop(clip));
         } else {
            state.setControllerSpeed(this.isEnraged() ? 1.2F : 1.05F);
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.piglin_juggernaut.charge"));
         }
      }));
      AnimationController<PiglinJuggernaut> action = new AnimationController("action", 2, state -> PlayState.STOP);
      action.triggerableAnim("attack_cleave", RawAnimation.begin().thenPlay("animation.piglin_juggernaut.attack_cleave"));
      action.triggerableAnim("attack_slam", RawAnimation.begin().thenPlay("animation.piglin_juggernaut.attack_slam"));
      action.triggerableAnim("charge", RawAnimation.begin().thenPlay("animation.piglin_juggernaut.charge"));
      action.triggerableAnim("roar", RawAnimation.begin().thenPlay("animation.piglin_juggernaut.roar"));
      action.triggerableAnim("hurt", RawAnimation.begin().thenPlay("animation.piglin_juggernaut.hurt"));
      action.triggerableAnim("death", RawAnimation.begin().thenPlayAndHold("animation.piglin_juggernaut.death"));
      controllers.add(action);
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public enum AttackType {
      NONE,
      CHARGE,
      CLEAVE,
      SLAM;
   }
}
