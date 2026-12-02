package net.ruleta.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.CloudRenderer;
import net.ruleta.client.fx.Cielos;

/** Sin las nubes de Minecraft bajo los cielos de los Momentos Reviil. */
@Mixin(CloudRenderer.class)
public abstract class SinNubesMixin {
   @Inject(method = {"render", "renderOit"}, at = @At("HEAD"), cancellable = true, require = 0)
   private void ruleta$sinNubes(CallbackInfo ci) {
      if (Cielos.omitirNubes()) {
         ci.cancel();
      }
   }
}
