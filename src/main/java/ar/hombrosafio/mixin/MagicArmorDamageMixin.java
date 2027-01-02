package ar.hombrosafio.mixin;

import ar.hombrosafio.MagicTemplate;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MagicArmorDamageMixin {
   @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
   private void hs$magicArmor(DamageSource source, float damage, CallbackInfoReturnable<Float> result) {
      float factor = MagicTemplate.damageFactor((LivingEntity)(Object)this, source);
      if (factor < 1.0F) {
         result.setReturnValue(result.getReturnValueF() * factor);
      }
   }
}
