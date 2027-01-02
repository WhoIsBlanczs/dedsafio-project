package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.JurassicContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Hud.class)
public abstract class PrimitivePoisonHeartsMixin {
   @ModifyArg(
      method = "extractHeart",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/ResourceLocation;IIII)V"
      ),
      index = 1
   )
   private ResourceLocation hs$primitiveVenomHeart(ResourceLocation vanilla) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && player.hasEffect(JurassicContent.POISON)) {
         String path = vanilla.getPath();
         if (path.startsWith("hud/heart/") && !path.contains("container") && !path.contains("absorbing")) {
            String suffix = (path.contains("hardcore") ? "hardcore_" : "")
               + (path.contains("half") ? "half" : "full")
               + (path.contains("blinking") ? "_blinking" : "");
            return JurassicContent.id("hud/heart/primitive_" + suffix);
         } else {
            return vanilla;
         }
      } else {
         return vanilla;
      }
   }
}
