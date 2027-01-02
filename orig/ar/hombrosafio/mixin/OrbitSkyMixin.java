package ar.hombrosafio.mixin;

import ar.hombrosafio.RitualClient;
import ar.hombrosafio.missions.MissionPedestalClient;
import ar.hombrosafio.space.OrbitSkyRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class OrbitSkyMixin {
   @Inject(method = "render", at = @At("RETURN"))
   private void orbit$render(CallbackInfo ci) {
      OrbitSkyRenderer.renderSky();
      RitualClient.renderSky();
      MissionPedestalClient.renderSky();
   }

   @Inject(method = "close", at = @At("TAIL"))
   private void orbit$close(CallbackInfo ci) {
      OrbitSkyRenderer.close();
      RitualClient.close();
      MissionPedestalClient.close();
   }
}
