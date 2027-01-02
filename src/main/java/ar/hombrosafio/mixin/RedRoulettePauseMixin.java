package ar.hombrosafio.mixin;

import ar.hombrosafio.RedRouletteClient;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PauseScreen.class)
public abstract class RedRoulettePauseMixin {
   @Shadow
   private Button disconnectButton;

   @ModifyArg(
      method = "createPauseMenu",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/Button;builder(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/Button$OnPress;)Lnet/minecraft/client/gui/components/Button$Builder;"
      ),
      index = 0
   )
   private Component hs$warnOnDisconnect(Component label) {
      boolean disconnect = label.equals(CommonComponents.disconnectButtonLabel(false)) || label.equals(CommonComponents.disconnectButtonLabel(true));
      return (Component)(disconnect && RedRouletteClient.warning() ? Component.literal("⚠ Salir (ruleta roja: morís)").withStyle(ChatFormatting.RED) : label);
   }

   @ModifyArg(
      method = "createPauseMenu",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/Button;builder(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/Button$OnPress;)Lnet/minecraft/client/gui/components/Button$Builder;"
      ),
      index = 1
   )
   private OnPress hs$confirmExit(OnPress original) {
      return button -> {
         if (button != this.disconnectButton || !RedRouletteClient.confirmLeave((Screen)this, button, original)) {
            original.onPress(button);
         }
      };
   }
}
