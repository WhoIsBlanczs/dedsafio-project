package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.space.Spaceflight;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import ar.hombrosafio.compat.cliente.RenderPipelines;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.BossEvent;

public final class NonatoBossBar {
   private static final ResourceLocation FRAME = Spaceflight.id("textures/gui/nonato_bar_frame.png");
   private static final ResourceLocation PORTRAIT = Spaceflight.id("textures/gui/nonato_bar_portrait.png");
   private static final ResourceLocation BACK = Spaceflight.id("textures/gui/nonato_bar_back.png");
   private static final ResourceLocation FILL = Spaceflight.id("textures/gui/nonato_bar_fill.png");

   private NonatoBossBar() {
   }

   public static boolean is(BossEvent event) {
      return event.getName().getContents() instanceof TranslatableContents text && text.getKey().equals("boss.hombrosafio.nonato");
   }

   public static int draw(GuiGraphicsExtractor g, Font font, BossEvent event, int y) {
      float scale = Math.min(1.0F, Math.max(0.25F, (g.guiWidth() - 16) / 332.0F));
      float x = (g.guiWidth() - 320.0F * scale) / 2.0F;
      float progress = Math.clamp(event.getProgress(), 0.0F, 1.0F);
      g.pose().pushMatrix();

      try {
         g.pose().translate(x, y);
         g.pose().scale(scale, scale);
         g.blit(RenderPipelines.GUI_TEXTURED, BACK, 58, 22, 0.0F, 0.0F, 242, 10, 242, 10);
         int width = Math.clamp((int)(progress * 228.0F), 0, 228);
         if (width > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, FILL, 71, 23, 0.0F, 0.0F, width, 8, 228, 8);
         }

         g.blit(RenderPipelines.GUI_TEXTURED, FRAME, 0, 0, 0.0F, 0.0F, 332, 66, 332, 66);
         g.blit(RenderPipelines.GUI_TEXTURED, PORTRAIT, 12, -7, 0.0F, 0.0F, 61, 62, 61, 62);
         g.text(font, event.getName(), 179 - font.width(event.getName()) / 2, 48, -15176);
      } finally {
         g.pose().popMatrix();
      }

      return (int)Math.ceil(66.0F * scale);
   }
}
