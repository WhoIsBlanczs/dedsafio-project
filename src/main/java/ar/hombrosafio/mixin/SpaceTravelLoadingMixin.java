package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.space.SpaceTravelScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.gui.screens.ReceivingLevelScreen.class)
public abstract class SpaceTravelLoadingMixin {
   @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
   private void space$background(GuiGraphics g, int x, int y, float partial, CallbackInfo ci) {
      if (SpaceTravelScreen.active()) {
         SpaceTravelScreen.draw(new GuiGraphicsExtractor(g));
         ci.cancel();
      }
   }

   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void space$loading(GuiGraphics g, int x, int y, float partial, CallbackInfo ci) {
      if (SpaceTravelScreen.active()) {
         SpaceTravelScreen.draw(new GuiGraphicsExtractor(g));
         ci.cancel();
      }
   }
}
