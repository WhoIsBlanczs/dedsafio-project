package ar.hombrosafio.mixin;

import ar.hombrosafio.space.OxygenTanks;
import ar.hombrosafio.space.SpaceWorld;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ThalassaAirMixin {
   @Inject(method = "decreaseAirSupply", at = @At("HEAD"), cancellable = true)
   private void hs$oxygen(int air, CallbackInfoReturnable<Integer> cir) {
      LivingEntity self = (LivingEntity)(Object)this;
      if (OxygenTanks.breathe(self)) {
         cir.setReturnValue(air);
      } else if (OxygenTanks.harsh(self)) {
         int next = air > 0 ? Math.max(0, air - 4) : air - 2;
         if (next <= -20) {
            self.damageCooldownTime = 0;
         }

         cir.setReturnValue(next);
      }
   }

   @ModifyConstant(method = "baseTick", constant = @Constant(floatValue = 2.0F))
   private float hs$drownHard(float damage) {
      return OxygenTanks.harsh((LivingEntity)(Object)this) ? damage * 2.0F : damage;
   }

   @WrapOperation(
      method = "baseTick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z")
   )
   private boolean hs$vacuum(LivingEntity who, TagKey<Fluid> fluid, Operation<Boolean> original) {
      return (Boolean)original.call(new Object[]{who, fluid}) || fluid == FluidTags.WATER && SpaceWorld.vacuum(who);
   }

   @WrapOperation(
      method = "baseTick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectUtil;hasWaterBreathing(Lnet/minecraft/world/entity/LivingEntity;)Z")
   )
   private boolean hs$noWaterBreathing(LivingEntity who, Operation<Boolean> original) {
      return !OxygenTanks.harsh(who) && (Boolean)original.call(new Object[]{who});
   }

   @WrapOperation(
      method = "baseTick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectUtil;shouldEffectsRefillAirsupply(Lnet/minecraft/world/entity/LivingEntity;)Z")
   )
   private boolean hs$noEffectRefill(LivingEntity who, Operation<Boolean> original) {
      return !OxygenTanks.harsh(who) && (Boolean)original.call(new Object[]{who});
   }
}
