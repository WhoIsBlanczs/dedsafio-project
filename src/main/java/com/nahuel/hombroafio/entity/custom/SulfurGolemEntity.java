package com.nahuel.hombroafio.entity.custom;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.animal.IronGolem;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.level.Level;

public class SulfurGolemEntity extends IronGolem implements GeoEntity {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public SulfurGolemEntity(EntityType<? extends IronGolem> entityType, Level world) {
      super(entityType, world);
      this.xpReward = 20;
   }

   public static Builder setAttributes() {
      return IronGolem.createAttributes()
         .add(Attributes.MAX_HEALTH, 120.0)
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.ATTACK_DAMAGE, 18.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            "controller",
            4,
            event -> {
               if (this.getAttackAnimationTick() > 0 || P.isSwinging(this)) {
                  return event.setAndContinue(RawAnimation.begin().thenPlay("animation.sulfur_golem.attack"));
               } else {
                  return event.isMoving()
                     ? event.setAndContinue(RawAnimation.begin().thenLoop("animation.sulfur_golem.walk"))
                     : event.setAndContinue(RawAnimation.begin().thenLoop("animation.sulfur_golem.idle"));
               }
            }
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
