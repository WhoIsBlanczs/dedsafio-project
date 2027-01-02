package ar.hombrosafio.mixin;

import ar.hombrosafio.coliseo.MapacheCutsceneClient;
import ar.hombrosafio.musica.FadeClient;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class FadeHiddenGuiMixin {
   @Inject(
      method = "extractRenderState",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;overlay:Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0)
   )
   private void hs$fadeWithoutHud(DeltaTracker delta, boolean renderLevel, boolean other, CallbackInfo info, @Local GuiGraphicsExtractor graphics) {
      if (renderLevel && ((Gui)this).hud.isHidden()) {
         FadeClient.draw(graphics, delta.getGameTimeDeltaPartialTick(false));
         MapacheCutsceneClient.drawBars(graphics);
      }
   }
}
