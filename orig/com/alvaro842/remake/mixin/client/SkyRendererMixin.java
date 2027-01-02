package com.alvaro842.remake.mixin.client;

import com.alvaro842.remake.client.RiftSkyRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
   @Inject(method = "render", at = @At("RETURN"))
   private void renderRift(CallbackInfo ci) {
      RiftSkyRenderer.renderSky();
   }

   @Inject(method = "close", at = @At("TAIL"))
   private void release(CallbackInfo ci) {
      RiftSkyRenderer.close();
   }
}
