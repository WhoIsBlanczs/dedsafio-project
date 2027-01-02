package ar.hombrosafio.mixin;

import ar.hombrosafio.HombrosafioTitleScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
   @Inject(method = "init", at = @At("HEAD"), cancellable = true)
   private void hombrosafio$redirectToCustomTitleScreen(CallbackInfo ci) {
      if (!FabricLoader.getInstance().isModLoaded("hombrosafio-gametest")) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.gui != null) {
            mc.gui.setScreen(new HombrosafioTitleScreen());
            ci.cancel();
         }
      }
   }
}
