package com.alvaro842.remake.mixin.client;

import com.alvaro842.remake.client.RiftSkyRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
   @Inject(method = "setupFog", at = @At("RETURN"))
   private void tint(Camera camera, int distance, DeltaTracker delta, float brightness, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
      RiftSkyRenderer.tintFog((FogData)cir.getReturnValue(), camera, delta.getGameTimeDeltaPartialTick(false));
   }
}
