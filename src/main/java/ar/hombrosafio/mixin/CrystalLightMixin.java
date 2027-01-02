package ar.hombrosafio.mixin;

import ar.hombrosafio.RitualClient;
import ar.hombrosafio.crystal.CrystalClient;
import ar.hombrosafio.missions.MissionPedestalClient;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class CrystalLightMixin {
   @Inject(method = "extract", at = @At("TAIL"))
   private void hombrosafio$crystalLight(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
      if (state.needsUpdate) {
         CrystalClient.light(state);
         RitualClient.tintLight(state);
         MissionPedestalClient.tintLight(state);
      }
   }
}
