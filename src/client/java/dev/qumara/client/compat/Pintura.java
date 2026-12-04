package dev.qumara.client.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** setColor + blit de 1.21.1 sobre la GUI de 26.3 (el color ahora va en cada blit). */
public final class Pintura {
   private static int color = -1;

   private Pintura() {
   }

   public static void color(GuiGraphicsExtractor g, float r, float gr, float b, float a) {
      color = net.minecraft.util.ARGB.colorFromFloat(a, r, gr, b);
   }

   /** blit(textura, x, y, ancho, alto, u, v, anchoUV, altoUV, anchoTex, altoTex) de 1.21.1. */
   public static void blit(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h, float u, float v, int uw, int vh, int tw, int th) {
      g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, uw, vh, tw, th, color);
   }
}
