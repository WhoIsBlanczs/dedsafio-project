package ar.hombrosafio.mixin;

import ar.hombrosafio.space.OrbitSkyRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkSectionsToRender.class)
public abstract class OrbitTerrainMixin {
   @Inject(method = {"renderGroup", "renderOit"}, at = @At("HEAD"), cancellable = true)
   private void orbit$terrain(CallbackInfo ci) {
      if (OrbitSkyRenderer.hideTerrain()) {
         ci.cancel();
      }
   }
}
