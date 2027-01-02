package com.nahuel.hombroafio.entity.custom;

import ar.hombrosafio.compat.P;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class DappledTreantEntity extends PathfinderMob implements GeoEntity {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private int attackAnimationTick = 0;

   public DappledTreantEntity(EntityType<? extends PathfinderMob> entityType, Level world) {
      super(entityType, world);
      this.xpReward = 30;
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 100.0)
         .add(Attributes.MOVEMENT_SPEED, 0.22)
         .add(Attributes.ATTACK_DAMAGE, 15.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
         .add(Attributes.ARMOR, 8.0)
         .add(Attributes.FOLLOW_RANGE, 32.0);
   }

   public static Builder setAttributes() {
      return createAttributes();
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(1, new FloatGoal(this));
      this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
      this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.75));
      this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10.0F));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector
         .addGoal(
            2, new NearestAttackableTargetGoal(this, Mob.class, 5, false, false, (java.util.function.Predicate<net.minecraft.world.entity.LivingEntity>)(target -> target instanceof Enemy && !(target instanceof Creeper)))
         );
   }

   public void aiStep() {
      super.aiStep();
      if (this.attackAnimationTick > 0) {
         this.attackAnimationTick--;
      }
   }

   public int getAttackAnimationTick() {
      return this.attackAnimationTick;
   }

   public void handleEntityEvent(byte id) {
      if (id == 4) {
         this.attackAnimationTick = 20;
      } else {
         super.handleEntityEvent(id);
      }
   }

   public boolean doHurtTarget(Entity target) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
      this.attackAnimationTick = 20;
      level.broadcastEntityEvent(this, (byte)4);
      boolean success = super.doHurtTarget(target);
      if (success && target instanceof LivingEntity living) {
         living.knockback(1.6, this.getX() - living.getX(), this.getZ() - living.getZ());
         this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2F, 0.7F);
         this.playSound(SoundEvents.WOOD_BREAK, 1.0F, 0.8F);
         level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, target.getX(), target.getY() + 0.2, target.getZ(), 8, 0.3, 0.1, 0.3, 0.05);
      }

      return success;
   }

   protected SoundEvent getAmbientSound() {
      return SoundEvents.WOOD_HIT;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.IRON_GOLEM_HURT;
   }

   protected SoundEvent getDeathSound() {
      return SoundEvents.IRON_GOLEM_DEATH;
   }

   protected void playStepSound(BlockPos pos, BlockState state) {
      this.playSound(SoundEvents.WOOD_STEP, 0.8F, 0.6F);
   }

   public float getVoicePitch() {
      return 0.7F;
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(this, "controller",
            4,
            event -> {
               if (this.attackAnimationTick > 0 || P.isSwinging(this)) {
                  return event.setAndContinue(RawAnimation.begin().thenPlay("animation.dappled_treant.attack"));
               } else {
                  return event.isMoving()
                     ? event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_treant.walk"))
                     : event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_treant.idle"));
               }
            }
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
