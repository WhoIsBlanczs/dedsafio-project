package com.alvaro842.remake.mixin.client;

import com.alvaro842.remake.client.RiftSkyRenderer;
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
abstract class RenderPipelinesMixin {
   @Inject(method = "requiredPipelines", at = @At("RETURN"), cancellable = true)
   private static void register(CallbackInfoReturnable<List<RenderPipeline>> cir) {
      ArrayList<RenderPipeline> pipelines = new ArrayList((Collection)cir.getReturnValue());
      pipelines.add(RiftSkyRenderer.PIPELINE);
      cir.setReturnValue(pipelines);
   }
}
