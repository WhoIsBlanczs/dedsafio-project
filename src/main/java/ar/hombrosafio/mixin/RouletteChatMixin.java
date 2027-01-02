package ar.hombrosafio.mixin;

import ar.hombrosafio.RouletteChatGlint;
import ar.hombrosafio.compat.cliente.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//CLIENTE
@Mixin(net.minecraft.client.gui.components.ChatComponent.class)
public abstract class RouletteChatMixin {
   @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"), index = 1)
   private FormattedCharSequence hombrosafio$shine(FormattedCharSequence text) {
      return RouletteChatGlint.wrap(text);
   }
}
