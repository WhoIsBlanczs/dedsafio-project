package com.nahuel.hombroafio.entity.custom;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

public class DappledCreeperEntity extends Creeper implements GeoEntity {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public DappledCreeperEntity(EntityType<? extends Creeper> entityType, Level world) {
      super(entityType, world);
      this.xpReward = 15;
   }

   public static Builder createAttributes() {
      return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 24.0);
   }

   public static Builder setAttributes() {
      return createAttributes();
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            "controller",
            5,
            event -> {
               if (this.getSwelling(0.0F) > 0.0F) {
                  return event.setAndContinue(RawAnimation.begin().thenPlay("animation.dappled_creeper.swell"));
               } else {
                  return event.isMoving()
                     ? event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_creeper.walk"))
                     : event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_creeper.idle"));
               }
            }
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
