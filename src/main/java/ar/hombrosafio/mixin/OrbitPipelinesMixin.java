package ar.hombrosafio.mixin;

import ar.hombrosafio.MeteorClient;
import ar.hombrosafio.RitualClient;
import ar.hombrosafio.TornadoClient;
import ar.hombrosafio.missions.MissionPedestalClient;
import ar.hombrosafio.space.OrbitSkyRenderer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderPipelines.class)
public abstract class OrbitPipelinesMixin {
   @Inject(method = "requiredPipelines", at = @At("RETURN"), cancellable = true)
   private static void orbit$pipeline(CallbackInfoReturnable<List<RenderPipeline>> cir) {
      ArrayList<RenderPipeline> p = new ArrayList((Collection)cir.getReturnValue());
      p.add(OrbitSkyRenderer.PIPELINE);
      p.add(MeteorClient.CORE_PIPELINE);
      p.add(MeteorClient.TRAIL_PIPELINE);
      p.add(MeteorClient.OIT_TRAIL.depthBoundsPipeline());
      p.add(MeteorClient.OIT_TRAIL.transmittancePipeline());
      p.add(MeteorClient.OIT_TRAIL.accumulatePipeline());
      p.add(TornadoClient.VORTEX_PIPELINE);
      p.add(TornadoClient.OIT_VORTEX.depthBoundsPipeline());
      p.add(TornadoClient.OIT_VORTEX.transmittancePipeline());
      p.add(TornadoClient.OIT_VORTEX.accumulatePipeline());
      p.add(RitualClient.SKY_PIPELINE);
      p.add(RitualClient.FX_ADDITIVE_PIPELINE);
      p.add(RitualClient.FX_TRANSLUCENT_PIPELINE);
      p.add(RitualClient.OIT_ADDITIVE.depthBoundsPipeline());
      p.add(RitualClient.OIT_ADDITIVE.transmittancePipeline());
      p.add(RitualClient.OIT_ADDITIVE.accumulatePipeline());
      p.add(RitualClient.OIT_TRANSLUCENT.depthBoundsPipeline());
      p.add(RitualClient.OIT_TRANSLUCENT.transmittancePipeline());
      p.add(RitualClient.OIT_TRANSLUCENT.accumulatePipeline());
      p.add(MissionPedestalClient.SKY_PIPELINE);
      p.add(MissionPedestalClient.FX_ADDITIVE_PIPELINE);
      p.add(MissionPedestalClient.FX_TRANSLUCENT_PIPELINE);
      p.add(MissionPedestalClient.OIT_ADDITIVE.depthBoundsPipeline());
      p.add(MissionPedestalClient.OIT_ADDITIVE.transmittancePipeline());
      p.add(MissionPedestalClient.OIT_ADDITIVE.accumulatePipeline());
      p.add(MissionPedestalClient.OIT_TRANSLUCENT.depthBoundsPipeline());
      p.add(MissionPedestalClient.OIT_TRANSLUCENT.transmittancePipeline());
      p.add(MissionPedestalClient.OIT_TRANSLUCENT.accumulatePipeline());
      cir.setReturnValue(p);
   }
}
