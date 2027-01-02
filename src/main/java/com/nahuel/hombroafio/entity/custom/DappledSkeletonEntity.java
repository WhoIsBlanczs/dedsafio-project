package com.nahuel.hombroafio.entity.custom;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.monster.Skeleton;
import ar.hombrosafio.compat.EntitySpawnReason;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public class DappledSkeletonEntity extends Skeleton implements GeoEntity {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public DappledSkeletonEntity(EntityType<? extends Skeleton> entityType, Level world) {
      super(entityType, world);
      this.xpReward = 8;
      if (!world.isClientSide()) {
         this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
      }
   }

   public static Builder createAttributes() {
      return Skeleton.createAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.25);
   }

   public static Builder setAttributes() {
      return createAttributes();
   }

   public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType spawnReason, SpawnGroupData spawnGroupData) {
      SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData);
      this.populateDefaultEquipmentSlots(level.getRandom(), difficulty);
      this.reassessWeaponGoal();
      return data;
   }

   protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
      super.populateDefaultEquipmentSlots(random, difficulty);
      this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(this, "movement",
            4,
            event -> event.isMoving()
               ? event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_skeleton.walk"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_skeleton.idle"))
         )
      );
      controllers.add(
         new AnimationController(this, "attack",
            4,
            event -> !this.isAggressive() && !this.isUsingItem() && !P.isSwinging(this)
               ? PlayState.STOP
               : event.setAndContinue(RawAnimation.begin().thenLoop("animation.dappled_skeleton.attack"))
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
