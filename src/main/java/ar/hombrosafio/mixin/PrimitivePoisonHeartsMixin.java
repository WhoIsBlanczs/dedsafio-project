package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.jurasico.JurassicContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//CLIENTE
@Mixin(Gui.class)
public abstract class PrimitivePoisonHeartsMixin {
   @ModifyArg(method = "renderHeart", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"), index = 0)
   private ResourceLocation hs$primitiveVenomHeart(ResourceLocation vanilla) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && player.hasEffect(JurassicContent.POISON)) {
         String path = vanilla.getPath();
         if (path.startsWith("hud/heart/") && !path.contains("container") && !path.contains("absorbing")) {
            String suffix = (path.contains("hardcore") ? "hardcore_" : "") + (path.contains("half") ? "half" : "full") + (path.contains("blinking") ? "_blinking" : "");
            return JurassicContent.id("hud/heart/primitive_" + suffix);
         }
      }

      return vanilla;
   }
}
