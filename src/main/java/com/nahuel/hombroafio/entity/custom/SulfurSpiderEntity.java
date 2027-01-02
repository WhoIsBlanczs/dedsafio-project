package com.nahuel.hombroafio.entity.custom;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.monster.Spider;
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

public class SulfurSpiderEntity extends Spider implements GeoEntity {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public SulfurSpiderEntity(EntityType<? extends Spider> entityType, Level world) {
      super(entityType, world);
      this.xpReward = 8;
   }

   public static Builder setAttributes() {
      return Spider.createAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 3.5);
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            "controller",
            4,
            event -> {
               if (P.isSwinging(this)) {
                  return event.setAndContinue(RawAnimation.begin().thenPlay("animation.sulfur_spider.attack"));
               } else {
                  return event.isMoving()
                     ? event.setAndContinue(RawAnimation.begin().thenLoop("animation.sulfur_spider.walk"))
                     : event.setAndContinue(RawAnimation.begin().thenLoop("animation.sulfur_spider.idle"));
               }
            }
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
