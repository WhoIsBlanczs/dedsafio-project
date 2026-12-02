package net.ruleta.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.LevelRenderer;
import net.ruleta.client.fx.Cielos;

/** Sin el cielo de Minecraft mientras un Momento Reviil pone el suyo (como NivelRenderMixin en 1.21.1). */
@Mixin(LevelRenderer.class)
public abstract class SinCieloMixin {
   @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true, require = 0)
   private void ruleta$sinCielo(CallbackInfo ci) {
      if (Cielos.omitirCielo()) {
         ci.cancel();
      }
   }
}
