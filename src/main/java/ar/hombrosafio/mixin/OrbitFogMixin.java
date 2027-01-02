package ar.hombrosafio.mixin;

import ar.hombrosafio.RitualClient;
import ar.hombrosafio.missions.MissionPedestalClient;
import ar.hombrosafio.space.OrbitSkyRenderer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class OrbitFogMixin {
   @Inject(method = "setupFog", at = @At("RETURN"))
   private void orbit$fog(CallbackInfoReturnable<FogData> cir) {
      OrbitSkyRenderer.tintFog((FogData)cir.getReturnValue());
      RitualClient.tintFog((FogData)cir.getReturnValue());
      MissionPedestalClient.tintFog((FogData)cir.getReturnValue());
   }
}
