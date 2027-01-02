package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.space.BlasterClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(Gui.class)
public abstract class BlasterCrosshairMixin {
   @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
   private void blaster$customCrosshair(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      if (BlasterClient.holding() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
         ci.cancel();
      }
   }
}
