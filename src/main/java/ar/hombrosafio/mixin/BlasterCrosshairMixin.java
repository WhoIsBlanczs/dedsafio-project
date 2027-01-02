package ar.hombrosafio.mixin;

import ar.hombrosafio.space.BlasterClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class BlasterCrosshairMixin {
   @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
   private void blaster$customCrosshair(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
      if (BlasterClient.holding() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
         ci.cancel();
      }
   }
}
