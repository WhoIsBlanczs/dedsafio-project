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

public class DappledSpiderEntity extends Spider implements GeoEntity {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public DappledSpiderEntity(EntityType<? extends Spider> entityType, Level world) {
      super(entityType, world);
      this.xpReward = 8;
   }

   public static Builder createAttributes() {
      return Spider.createAttributes().add(Attributes.MAX_HEALTH, 22.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 4.0);
   }

   public static Builder setAttributes() {
      return createAttributes();
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            "controller",
            4,
            event -> {
               if (P.isSwinging(this)) {
                  return event.setAndContinue(RawAnimation.begin().thenPlay("animation.dappled_spider.attack"));
               } else {
                  return event.isMoving()
                     ? event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_spider.walk"))
                     : event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_spider.idle"));
               }
            }
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
