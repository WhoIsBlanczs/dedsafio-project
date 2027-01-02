package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.space.RedPlanetWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class BloodNautilus extends Monster {
   public static final int LEVITATION_TICKS = 180;
   public static final int ATTACK_INTERVAL = 20;
   private Player quarry;
   private int nextSearch;
   private int attackDelay;
   private int patrolDelay;
   private Vec3 destination;

   public BloodNautilus(EntityType<? extends BloodNautilus> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.refreshDimensions();
      this.xpReward = 8;
   }

   public boolean checkSpawnRules(LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
      return RedPlanetWorld.is(this.level()) || super.checkSpawnRules(level, reason);
   }

   protected void registerGoals() {
   }

   public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason, SpawnGroupData group) {
      SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
      this.getAttribute(Attributes.SCALE).setBaseValue(level.getRandom().nextInt(4) == 0 ? 0.82 : 0.52);
      this.refreshDimensions();
      if (level.getLevel().noCollision(this, this.getBoundingBox().move(0.0, 3.0, 0.0))) {
         this.setPos(this.getX(), this.getY() + 3.0, this.getZ());
      }

      return result;
   }

   private boolean eligible(Player p) {
      return p != null && p.isAlive() && !p.isRemoved() && p.level() == this.level() && !p.isCreative() && !p.isSpectator() && this.distanceToSqr(p) < 1296.0;
   }

   public void tick() {
      super.tick();
      this.setNoGravity(true);
      this.fallDistance = (float)(0.0);
      if (this.level() instanceof ServerLevel l && this.isAlive() && !this.isNoAi()) {
         if (this.attackDelay > 0) {
            this.attackDelay--;
         }

         if (!this.eligible(this.quarry)) {
            this.quarry = null;
         }

         if (this.tickCount >= this.nextSearch) {
            this.nextSearch = this.tickCount + 20;
            if (this.quarry == null) {
               this.quarry = l.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 36.0, p -> p instanceof Player player && this.eligible(player));
            }
         }

         Vec3 aim;
         if (this.quarry != null) {
            aim = this.quarry.getEyePosition().subtract(this.position().add(0.0, this.getBbHeight() * 0.5, 0.0));
            this.getLookControl().setLookAt(this.quarry);
            if (aim.lengthSqr() < 3.8 && this.attackDelay == 0 && this.getSensing().hasLineOfSight(this.quarry)) {
               P.doHurtTarget(this, l, this.quarry);
               this.attackDelay = 20;
            }
         } else {
            if (this.destination == null || --this.patrolDelay <= 0 || this.position().distanceToSqr(this.destination) < 1.0) {
               this.patrolDelay = 50 + this.random.nextInt(70);
               this.destination = this.position()
                  .add((this.random.nextDouble() - 0.5) * 10.0, (this.random.nextDouble() - 0.4) * 4.0, (this.random.nextDouble() - 0.5) * 10.0);
            }

            aim = this.destination.subtract(this.position());
         }

         double speed = this.getAttributeValue(Attributes.FLYING_SPEED);
         Vec3 desired = aim.lengthSqr() < 0.01 ? Vec3.ZERO : aim.normalize().scale(speed * (this.quarry == null ? 0.43 : 1.0));
         if (this.horizontalCollision) {
            desired = desired.add(0.0, 0.14, 0.0);
            this.patrolDelay = 0;
         }

         if (this.verticalCollision && this.getDeltaMovement().y < 0.0) {
            desired = desired.add(0.0, 0.14, 0.0);
         }

         this.setDeltaMovement(this.getDeltaMovement().scale(0.68).add(desired.scale(0.32)));
         Vec3 velocity = this.getDeltaMovement();
         if (velocity.horizontalDistanceSqr() > 1.0E-4) {
            this.setYRot((float)(-Math.toDegrees(Math.atan2(velocity.x, velocity.z))));
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
         }
      }
   }

   public boolean doHurtTarget(Entity target) {
      net.minecraft.server.level.ServerLevel l = ((net.minecraft.server.level.ServerLevel)this.level());
      boolean hit = super.doHurtTarget(target);
      if (hit && target instanceof LivingEntity living) {
         living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 180, 1));
      }

      return hit;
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
      this.playSound(GlebaSounds.of(this, "attack"), 0.8F, this.getVoicePitch());
   }

   protected void playStepSound(BlockPos pos, BlockState state) {
      this.playSound(GlebaSounds.of(this, "step"), 0.12F, this.getVoicePitch());
   }

   protected float getSoundVolume() {
      return 0.65F;
   }

   public int getAmbientSoundInterval() {
      return 200;
   }
}
