package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.renderer.FogRenderer.class)
public abstract class JurassicFogMixin {
   @Shadow
   private static float fogRed;
   @Shadow
   private static float fogGreen;
   @Shadow
   private static float fogBlue;

   @Inject(method = "setupFog", at = @At("TAIL"))
   private static void hs$fog(Camera camera, net.minecraft.client.renderer.FogRenderer.FogMode mode, float far, boolean thick, float tick, CallbackInfo ci) {
      Ambiente.niebla(camera, far);
   }

   @Inject(method = "setupColor", at = @At("TAIL"))
   private static void hs$fogColor(Camera camera, float partial, ClientLevel level, int chunks, float darken, CallbackInfo ci) {
      Vector4f c = Ambiente.colorNiebla(camera, partial, level, chunks, darken, fogRed, fogGreen, fogBlue);
      fogRed = c.x;
      fogGreen = c.y;
      fogBlue = c.z;
      RenderSystem.clearColor(c.x, c.y, c.z, 0.0F);
   }
}
