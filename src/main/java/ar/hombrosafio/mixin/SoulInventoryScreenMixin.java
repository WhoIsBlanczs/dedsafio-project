package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.client.SoulIndicatorClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class SoulInventoryScreenMixin {
   @Shadow
   protected int leftPos;
   @Shadow
   protected int topPos;
   @Shadow
   @Final
   protected AbstractContainerMenu menu;

   @Inject(method = "extractContents", at = @At("RETURN"))
   private void soul$indicator(GuiGraphicsExtractor g, int mx, int my, float partial, CallbackInfo ci) {
      SoulIndicatorClient.draw((Screen)this, this.menu, g, this.leftPos, this.topPos, mx, my);
   }
}
