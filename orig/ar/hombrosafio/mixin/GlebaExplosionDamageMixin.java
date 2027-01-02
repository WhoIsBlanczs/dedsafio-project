package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.YellowCreeper;
import ar.hombrosafio.gleba.GlebaCombat.Profile;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ExplosionDamageCalculator.class)
public abstract class GlebaExplosionDamageMixin {
   @Inject(method = "getEntityDamageAmount", at = @At("RETURN"), cancellable = true)
   private void gleba$blastFalloff(Explosion explosion, Entity victim, float exposure, CallbackInfoReturnable<Float> cir) {
      if (explosion.getDirectSourceEntity() instanceof YellowCreeper) {
         float vanillaMaximum = 14.0F * explosion.radius() + 1.0F;
         cir.setReturnValue((Float)cir.getReturnValue() * Profile.FLUID_CREEPER.rawDamage() / vanillaMaximum);
      }
   }
}
