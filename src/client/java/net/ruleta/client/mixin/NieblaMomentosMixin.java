package net.ruleta.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.ruleta.client.meteoritos.MeteoritosCliente;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Color de la niebla de los Momentos Reviil (cielo rojo de la lluvia de meteoritos). */
@Mixin(FogRenderer.class)
public abstract class NieblaMomentosMixin {
   @Inject(method = "setupFog", at = @At("RETURN"))
   private void ruleta$tenir(Camera camara, int distancia, DeltaTracker delta, float oscuro, ClientLevel nivel, CallbackInfoReturnable<FogData> cir) {
      org.joml.Vector4f c = cir.getReturnValue().color;
      if (c != null) {
         float[] rgb = new float[]{c.x, c.y, c.z};
         net.ruleta.client.compat.ViewportEvent.ComputeFogColor ev = new net.ruleta.client.compat.ViewportEvent.ComputeFogColor(
            camara, delta.getGameTimeDeltaPartialTick(false), rgb[0], rgb[1], rgb[2]
         );
         net.ruleta.client.compat.Bus.post(ev);
         c.set(ev.getRed(), ev.getGreen(), ev.getBlue(), c.w);
      }
   }
}
