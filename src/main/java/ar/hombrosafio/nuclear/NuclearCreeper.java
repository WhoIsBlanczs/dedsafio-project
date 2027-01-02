package ar.hombrosafio.nuclear;

import ar.hombrosafio.compat.P;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;

public final class NuclearCreeper extends Creeper implements GeoEntity {
   public static final float EXPLOSION_POWER = 9.0F;
   private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.nuclear_creeper.idle");
   private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.nuclear_creeper.walk");
   private static final RawAnimation SWELL = RawAnimation.begin().thenPlayAndHold("animation.nuclear_creeper.swell");
   private static final RawAnimation DEFUSE = RawAnimation.begin().thenPlayAndHold("animation.nuclear_creeper.defuse");
   private static final ExplosionDamageCalculator NO_ENTITY_DAMAGE = new ExplosionDamageCalculator() {
      public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
         return false;
      }

      public float getKnockbackMultiplier(Entity entity) {
         return 0.0F;
      }
   };
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean exploded = false;
   private boolean sphereDropped = false;

   public NuclearCreeper(EntityType<? extends Creeper> type, Level level) {
      super(type, level);
      this.xpReward = 50;
   }

   public static Builder createAttributes() {
      return Creeper.createAttributes()
         .add(Attributes.MAX_HEALTH, 80.0)
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.FOLLOW_RANGE, 36.0)
         .add(Attributes.ARMOR, 8.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
   }

   public boolean fireImmune() {
      return true;
   }

   public void checkDespawn() {
      if (this.level().getDifficulty() != Difficulty.PEACEFUL) {
         super.checkDespawn();
      }
   }

   public void tick() {
      super.tick();
      if (this.isAlive() && this.level() instanceof ServerLevel level && this.getSwelling(1.0F) > 0.0F && this.tickCount % 4 == 0) {
         level.sendParticles(ar.hombrosafio.compat.P.polvo(12910400, 1.1F), this.getX(), this.getY() + 1.1, this.getZ(), 4, 0.28, 0.4, 0.28, 0.015);
      }
   }

   public void die(DamageSource damageSource) {
      if (this.level() instanceof ServerLevel serverLevel) {
         this.dropRadioactiveSphere(serverLevel);
         if (!this.exploded) {
            this.nuclearExplosion(serverLevel);
         }
      }

      super.die(damageSource);
      this.discard();
   }

   public void remove(RemovalReason removalReason) {
      if (removalReason == RemovalReason.KILLED && !this.exploded && this.level() instanceof ServerLevel serverLevel) {
         this.dropRadioactiveSphere(serverLevel);
         this.nuclearExplosion(serverLevel);
      }

      super.remove(removalReason);
   }

   public void dropRadioactiveSphere(ServerLevel level) {
      if (!this.sphereDropped && NuclearCreepers.ESFERA_RADIACTIVA != null) {
         this.sphereDropped = true;
         P.spawnAtLocation(this, level, new ItemStack(NuclearCreepers.ESFERA_RADIACTIVA));
      }
   }

   public void nuclearExplosion(ServerLevel level) {
      if (!this.exploded) {
         this.exploded = true;
         this.dropRadioactiveSphere(level);
         SimpleParticleType particles = this.isPowered() ? NuclearCreepers.CHARGED_BLAST : NuclearCreepers.BLAST;
         level.explode(
            this,
            null,
            NO_ENTITY_DAMAGE,
            this.getX(),
            this.getY(),
            this.getZ(),
            this.explosionPower(),
            false,
            ExplosionInteraction.MOB,
            particles,
            particles,
            WeightedList.builder().add(new ExplosionParticleInfo(ParticleTypes.LARGE_SMOKE, 0.35F, 0.6F)).build(),
            SoundEvents.GENERIC_EXPLODE
         );
         level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.2, this.getZ(), 6, 2.0, 1.0, 2.0, 0.0);
         level.sendParticles(NuclearCreepers.CLOUD, this.getX(), this.getY() + 0.8, this.getZ(), 30, 3.2, 2.0, 3.2, 0.06);
         level.sendParticles(ar.hombrosafio.compat.P.polvo(12910400, 2.5F), this.getX(), this.getY() + 1.0, this.getZ(), 80, 4.0, 2.5, 4.0, 0.12);
         level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 3.5F, 0.75F);
         AABB shockwaveBox = new AABB(this.getX() - 40.0, this.getY() - 25.0, this.getZ() - 40.0, this.getX() + 40.0, this.getY() + 35.0, this.getZ() + 40.0);
         List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, shockwaveBox);
         DamageSource blastSource = level.damageSources().explosion(this, this);

         for (LivingEntity target : targets) {
            if (target != this && target.isAlive()) {
               double dist = target.position().distanceTo(this.position());
               if (dist <= 16.0) {
                  float rawDamage = (float)(600.0 - dist / 16.0 * 180.0);
                  P.setInvulnerableTime(target, 0);
                  P.hurtServer(target, level, blastSource, Math.max(420.0F, rawDamage));
               } else if (dist <= 22.0) {
                  float t = (float)((dist - 16.0) / 6.0);
                  float rawDamage = 35.0F + (1.0F - t) * 245.0F;
                  P.setInvulnerableTime(target, 0);
                  P.hurtServer(target, level, blastSource, rawDamage);
               } else if (dist <= 35.0) {
                  float u = (float)((35.0 - dist) / 13.0);
                  float rawDamage = 3.0F + u * 32.0F;
                  if (rawDamage > 0.0F) {
                     P.setInvulnerableTime(target, 0);
                     P.hurtServer(target, level, blastSource, rawDamage);
                  }
               }
            }
         }

         this.discard();
      }
   }

   public float explosionPower() {
      return 9.0F * (this.isPowered() ? 2 : 1);
   }

   public boolean hasExploded() {
      return this.exploded;
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController(this, "movement", 5, state -> {
         if (this.getSwellDir() <= 0 && !this.isIgnited()) {
            return this.getSwelling(0.0F) > 0.0F ? state.setAndContinue(DEFUSE) : state.setAndContinue(state.isMoving() ? WALK : IDLE);
         } else {
            return state.setAndContinue(SWELL);
         }
      }));
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
