package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.space.RedPlanetWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class GlebaParasite extends Monster {
   public static final int WATER_ATTACK_INTERVAL = 30;
   public static final double DOWNWARD_BITE_SPEED = 0.42;
   private static final EntityDataAccessor<Integer> BITE = SynchedEntityData.defineId(GlebaParasite.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(GlebaParasite.class, EntityDataSerializers.BOOLEAN);
   private int strike;
   private int nextSearch;
   private int patrolTicks;
   private int dryTicks;
   private Vec3 destination;

   public GlebaParasite(EntityType<? extends GlebaParasite> type, Level level) {
      super(type, level);
      this.xpReward = 3;
      this.setNoGravity(this.flying());
   }

   public boolean flying() {
      return this.getType() == GlebaMobs.FLYING_PARASITE;
   }

   public boolean aquatic() {
      return this.getType() == GlebaMobs.WATER_PARASITE;
   }

   public boolean tickVariant() {
      return this.getType() == GlebaMobs.TICK;
   }

   public int biteTicks() {
      return (Integer)this.entityData.get(BITE);
   }

   protected void defineSynchedData(Builder b) {
      super.defineSynchedData(b);
      b.define(BITE, 0);
      b.define(CLIMBING, false);
   }

   protected PathNavigation createNavigation(Level level) {
      return (PathNavigation)(this.aquatic()
         ? new WaterBoundPathNavigation(this, level)
         : (this.tickVariant() ? new WallClimberNavigation(this, level) : super.createNavigation(level)));
   }

   protected void registerGoals() {
      if (!this.flying() && !this.aquatic()) {
         this.goalSelector.addGoal(0, new FloatGoal(this));
         this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
         this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.9));
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
      }
   }

   public boolean onClimbable() {
      return this.tickVariant() && (Boolean)this.entityData.get(CLIMBING);
   }

   protected int decreaseAirSupply(int air) {
      return this.aquatic() ? air : super.decreaseAirSupply(air);
   }

   public boolean checkSpawnRules(LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
      return RedPlanetWorld.is(this.level()) || super.checkSpawnRules(level, reason);
   }

   public boolean checkSpawnObstruction(LevelReader level) {
      return this.aquatic() ? level.isUnobstructed(this) : super.checkSpawnObstruction(level);
   }

   public void travel(Vec3 input) {
      if (this.aquatic() && this.isInWater()) {
         this.moveRelative(0.02F, input);
         this.move(MoverType.SELF, this.getDeltaMovement());
         this.setDeltaMovement(this.getDeltaMovement().scale(0.88));
      } else if (this.flying()) {
         this.moveRelative(0.02F, input);
         this.move(MoverType.SELF, this.getDeltaMovement());
         this.setDeltaMovement(this.getDeltaMovement().scale(0.91F));
         this.calculateEntityAnimation(false);
      } else {
         super.travel(input);
      }
   }

   private boolean waterAt(Vec3 pos) {
      return this.level().hasChunkAt(BlockPos.containing(pos)) && this.level().getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER);
   }

   private boolean canSwimTo(Vec3 feet) {
      return this.waterAt(feet.add(0.0, this.getBbHeight() * 0.35, 0.0))
         && this.waterAt(feet.add(0.0, this.getBbHeight() * 0.9, 0.0))
         && this.level().noCollision(this, this.getBoundingBox().move(feet.subtract(this.position())).deflate(0.03));
   }

   public boolean canHunt(Player player) {
      if (player != null
         && player.isAlive()
         && !player.isRemoved()
         && player.level() == this.level()
         && !player.isCreative()
         && !player.isSpectator()
         && !(this.distanceToSqr(player) > 576.0)) {
         if (!this.aquatic()) {
            return true;
         }

         if (player.isInWater()) {
            return true;
         }

         BlockPos feet = player.blockPosition();

         for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
               for (int y = -1; y <= 0; y++) {
                  BlockPos p = feet.offset(x, y, z);
                  if (this.level().hasChunkAt(p) && this.level().getFluidState(p).is(FluidTags.WATER)) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public void tick() {
      if (!this.level().isClientSide() && !this.isNoAi()) {
         this.setNoGravity(this.flying() || this.aquatic() && this.isInWater());
      }

      super.tick();
      if (this.level() instanceof ServerLevel level && this.isAlive()) {
         if (this.biteTicks() > 0) {
            this.entityData.set(BITE, this.biteTicks() - 1);
         }

         this.entityData.set(CLIMBING, this.tickVariant() && this.horizontalCollision);
         if (this.strike > 0) {
            this.strike--;
         }

         if (!this.isNoAi() && (this.flying() || this.aquatic())) {
            this.getNavigation().stop();
            if (this.aquatic() && !this.isInWater()) {
               this.setTarget(null);
               this.destination = null;
               this.setNoGravity(false);
               if (++this.dryTicks > 200 && this.dryTicks % 20 == 0) {
                  P.hurtServer(this, level, this.damageSources().dryOut(), 1.0F);
               }

               if (this.onGround() && this.tickCount % 20 == 0) {
                  Vec3 water = this.findWater();
                  Vec3 jump = water == null ? Vec3.ZERO : water.subtract(this.position()).normalize().scale(0.16);
                  this.setDeltaMovement(jump.x, 0.15, jump.z);
                  this.playSound(GlebaSounds.of(this, "step"), 0.3F, this.getVoicePitch());
               }
            } else {
               this.dryTicks = 0;
               if (this.aquatic()) {
                  this.setAirSupply(this.getMaxAirSupply());
               }

               Player target = this.getTarget() instanceof Player p && this.canHunt(p) ? p : null;
               if (this.tickCount >= this.nextSearch) {
                  this.nextSearch = this.tickCount + 10;
                  target = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 24.0, e -> e instanceof Player p && this.canHunt(p));
                  this.setTarget(target);
               } else if (target == null) {
                  this.setTarget(null);
               }

               Vec3 aim;
               if (target != null) {
                  aim = target.position()
                     .add(0.0, this.aquatic() ? 0.15 : target.getEyeHeight() * 0.8, 0.0)
                     .subtract(this.position().add(0.0, this.getBbHeight() * 0.45, 0.0));
                  if (this.flying()) {
                     aim = aim.add(Math.sin(this.tickCount * 0.17) * 0.3, Math.sin(this.tickCount * 0.12) * 0.25, 0.0);
                  }

                  this.getLookControl().setLookAt(target);
                  if (this.strike == 0
                     && this.getBoundingBox().inflate(0.6, 0.35, 0.6).intersects(target.getBoundingBox())
                     && this.getSensing().hasLineOfSight(target)) {
                     P.doHurtTarget(this, level, target);
                  }
               } else {
                  if (this.destination == null || --this.patrolTicks <= 0 || this.position().distanceToSqr(this.destination) < 0.5) {
                     this.destination = this.patrolPoint();
                     this.patrolTicks = 50 + this.random.nextInt(60);
                  }

                  aim = this.destination.subtract(this.position());
               }

               double speed = target == null ? 0.075 : (this.aquatic() ? 0.23 : 0.29);
               Vec3 desired = aim.lengthSqr() < 0.02 ? Vec3.ZERO : aim.normalize().scale(speed);
               if (this.aquatic()) {
                  desired = this.waterSteering(desired);
               } else if (this.horizontalCollision) {
                  desired = desired.add(0.0, 0.17, 0.0);
               }

               this.setDeltaMovement(this.getDeltaMovement().scale(0.7).add(desired.scale(0.3)));
               if (this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) {
                  float yaw = (float)(-Math.toDegrees(Math.atan2(this.getDeltaMovement().x, this.getDeltaMovement().z)));
                  this.setYRot(this.getYRot() + Mth.wrapDegrees(yaw - this.getYRot()) * 0.22F);
                  this.yBodyRot = this.getYRot();
                  this.yHeadRot = this.getYRot();
               }

               if (this.aquatic() && this.tickCount % 14 == 0 && this.getDeltaMovement().lengthSqr() > 0.01) {
                  level.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.4, this.getZ(), 2, 0.15, 0.1, 0.15, 0.0);
               }
            }
         }
      }
   }

   private Vec3 waterSteering(Vec3 desired) {
      if (this.canSwimTo(this.position().add(desired.scale(3.0)))) {
         return desired;
      }

      for (Vec3 alternative : new Vec3[]{
         new Vec3(desired.x, Math.min(0.0, desired.y) - 0.08, desired.z),
         new Vec3(-desired.z, -0.04, desired.x),
         new Vec3(desired.z, -0.04, -desired.x),
         new Vec3(0.0, 0.12, 0.0),
         desired.scale(-0.5)
      }) {
         if (this.canSwimTo(this.position().add(alternative.scale(3.0)))) {
            return alternative;
         }
      }

      this.destination = null;
      return this.getDeltaMovement().scale(-0.3);
   }

   private Vec3 patrolPoint() {
      for (int i = 0; i < 12; i++) {
         Vec3 p = this.position().add((this.random.nextDouble() - 0.5) * 12.0, (this.random.nextDouble() - 0.5) * 5.0, (this.random.nextDouble() - 0.5) * 12.0);
         if (!this.aquatic() || this.canSwimTo(p)) {
            return p;
         }
      }

      return this.position();
   }

   private Vec3 findWater() {
      Vec3 closest = null;
      double best = Double.MAX_VALUE;

      for (int x = -4; x <= 4; x++) {
         for (int z = -4; z <= 4; z++) {
            for (int y = -2; y <= 1; y++) {
               Vec3 p = this.position().add(x, y, z);
               double d = p.distanceToSqr(this.position());
               if (d < best && this.waterAt(p)) {
                  closest = p;
                  best = d;
               }
            }
         }
      }

      return closest;
   }

   public boolean doHurtTarget(Entity victim) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
      if (this.strike <= 0
         && victim.isAlive()
         && this.getSensing().hasLineOfSight(victim)
         && this.getBoundingBox().inflate(0.65, 0.4, 0.65).intersects(victim.getBoundingBox())) {
         if (victim instanceof Player p && (!this.canHunt(p) || p.isCreative() || p.isSpectator())) {
            return false;
         } else {
            if (this.aquatic() && !this.isInWater()) {
               return false;
            }

            boolean hit = super.doHurtTarget(victim);
            if (hit && victim instanceof LivingEntity living) {
               this.strike = this.aquatic() ? 30 : 20;
               this.entityData.set(BITE, 12);
               if (this.aquatic()) {
                  Vec3 v = living.getDeltaMovement();
                  living.setDeltaMovement(v.x * 0.85, Math.min(v.y, -0.42), v.z * 0.85);
                  if (living instanceof ServerPlayer player) {
                     player.connection.send(new ClientboundSetEntityMotionPacket(player));
                  }
               }

               if (this.tickVariant() || this.getType() == GlebaMobs.WORM) {
                  for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                     living.getItemBySlot(slot).hurtAndBreak(2, living, slot);
                  }
               }
            }

            return hit;
         }
      } else {
         return false;
      }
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

   protected void playAttackSound() {
      this.playSound(GlebaSounds.of(this, "attack"), this.aquatic() ? 0.65F : 0.45F, this.getVoicePitch());
   }

   protected void playStepSound(BlockPos pos, BlockState state) {
      if (!this.flying() && !this.aquatic()) {
         this.playSound(GlebaSounds.of(this, "step"), 0.1F, this.getVoicePitch());
      }
   }

   protected SoundEvent getSwimSound() {
      return GlebaSounds.of(this, "step");
   }

   protected SoundEvent getSwimSplashSound() {
      return GlebaSounds.of(this, "step");
   }

   protected SoundEvent getSwimHighSpeedSplashSound() {
      return GlebaSounds.of(this, "step");
   }

   protected float getSoundVolume() {
      return this.aquatic() ? 0.5F : (this.flying() ? 0.22F : 0.3F);
   }

   public int getAmbientSoundInterval() {
      return this.flying() ? 160 : 200;
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out$) {
      ValueOutput out = new ValueOutput(out$, this.registryAccess());
      super.addAdditionalSaveData(out$);
      out.putInt("GlebaDryTicks", this.dryTicks);
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
      super.readAdditionalSaveData(in$);
      this.dryTicks = Math.clamp(in.getIntOr("GlebaDryTicks", 0), 0, 10000);
   }
}
