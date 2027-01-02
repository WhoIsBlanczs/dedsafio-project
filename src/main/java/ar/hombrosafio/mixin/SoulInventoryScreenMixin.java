package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.limbo.client.SoulIndicatorClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class)
public abstract class SoulInventoryScreenMixin {
   @Shadow
   protected int leftPos;
   @Shadow
   protected int topPos;
   @Shadow
   @Final
   protected AbstractContainerMenu menu;

   @Inject(method = "render", at = @At("RETURN"))
   private void soul$indicator(GuiGraphics g, int mx, int my, float partial, CallbackInfo ci) {
      GuiGraphicsExtractor e = new GuiGraphicsExtractor(g);
      SoulIndicatorClient.draw((Screen)(Object)this, this.menu, e, this.leftPos, this.topPos, mx, my);
      e.termina();
   }
}
