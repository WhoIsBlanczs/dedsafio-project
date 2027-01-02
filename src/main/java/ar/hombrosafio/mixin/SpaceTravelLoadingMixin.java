package ar.hombrosafio.mixin;

import ar.hombrosafio.space.SpaceTravelScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class SpaceTravelLoadingMixin {
   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
   private void space$background(GuiGraphicsExtractor g, int x, int y, float partial, CallbackInfo ci) {
      if (SpaceTravelScreen.active()) {
         SpaceTravelScreen.draw(g);
         ci.cancel();
      }
   }

   @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
   private void space$loading(GuiGraphicsExtractor g, int x, int y, float partial, CallbackInfo ci) {
      if (SpaceTravelScreen.active()) {
         ci.cancel();
      }
   }
}
