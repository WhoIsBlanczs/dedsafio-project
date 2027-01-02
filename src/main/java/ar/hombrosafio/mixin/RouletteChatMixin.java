package ar.hombrosafio.mixin;

import ar.hombrosafio.RouletteChatGlint;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.*;
import net.minecraft.util.*;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import org.joml.*;

//CLIENTE
@Mixin(net.minecraft.client.gui.components.ChatComponent.class)
public abstract class RouletteChatMixin {
   @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"), index = 1)
   private FormattedCharSequence hombrosafio$shine(FormattedCharSequence text) {
      return RouletteChatGlint.wrap(text);
   }
}
