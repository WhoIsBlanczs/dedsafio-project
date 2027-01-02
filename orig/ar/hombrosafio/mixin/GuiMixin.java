package ar.hombrosafio.mixin;

import ar.hombrosafio.GreenMerchantScreen;
import ar.hombrosafio.HombrosafioTitleScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Gui.class)
public abstract class GuiMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Redirect(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;removed()V"))
   private void hs$keepMerchantContainerDuringThemeChange(Screen previous) {
      if (!(previous instanceof MerchantScreen) || !GreenMerchantScreen.isChangingTheme()) {
         previous.removed();
      }
   }

   @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
   private Screen hombrosafio$replaceTitleScreen(Screen screen) {
      if (FabricLoader.getInstance().isModLoaded("hombrosafio-gametest")) {
         return screen;
      } else if (screen instanceof TitleScreen) {
         return new HombrosafioTitleScreen();
      } else {
         return (Screen)(screen == null && this.minecraft != null && this.minecraft.level == null ? new HombrosafioTitleScreen() : screen);
      }
   }
}
