package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.space.OrbitSkyRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.renderer.LevelRenderer.class)
public abstract class OrbitSkyMixin {
   @Inject(method = "renderSky", at = @At("RETURN"))
   private void orbit$render(CallbackInfo ci) {
      Ambiente.cielo();
   }

   @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
   private void orbit$clouds(CallbackInfo ci) {
      if (Ambiente.nubes(new Vec3(1.0, 1.0, 1.0)) >>> 24 < 40) {
         ci.cancel();
      }
   }

   @Inject(method = "renderSectionLayer", at = @At("HEAD"), cancellable = true)
   private void orbit$terrain(CallbackInfo ci) {
      if (OrbitSkyRenderer.hideTerrain()) {
         ci.cancel();
      }
   }
}
