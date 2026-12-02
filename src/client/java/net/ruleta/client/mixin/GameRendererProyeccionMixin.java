package net.ruleta.client.mixin;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.client.renderer.GameRenderer;
import net.ruleta.client.fx.RS;

/** Guarda la proyección del mundo de cada fotograma (con el balanceo de la cámara) para los efectos de net.ruleta.client.fx. */
@Mixin(GameRenderer.class)
public class GameRendererProyeccionMixin {
   @ModifyArg(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"
      )
   )
   private Matrix4f ruleta$proyeccion(Matrix4f m) {
      RS.PROYECCION_NIVEL.set(m);
      return m;
   }
}
