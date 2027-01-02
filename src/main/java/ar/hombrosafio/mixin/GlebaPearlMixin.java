package ar.hombrosafio.mixin;

import ar.hombrosafio.space.RedPlanetWorld;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownEnderpearl.class)
public abstract class GlebaPearlMixin {
   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void hs$destroyGlebaPearl(CallbackInfo ci) {
      ThrownEnderpearl pearl = (ThrownEnderpearl)(Object)this;
      Entity owner = pearl.getOwner();
      if (!pearl.level().isClientSide() && (RedPlanetWorld.is(pearl.level()) || owner != null && RedPlanetWorld.is(owner.level()))) {
         pearl.discard();
         ci.cancel();
      }
   }
}
