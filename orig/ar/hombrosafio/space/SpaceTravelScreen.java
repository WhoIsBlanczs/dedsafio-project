package ar.hombrosafio.space;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;

public final class SpaceTravelScreen {
   private static long until;
   private static double clock;
   private static int maskedFrames;
   private static long high;

   public static void altitude(double y) {
      high = y >= 520.0 ? Util.getMillis() + 2500L : 0L;
   }

   public static void track(Spaceship ship) {
      long now = Util.getMillis();
      if (ship != null && ship.jumping()) {
         until = now + 10000L;
         clock = ship.progress() / 20.0 - now / 1000.0;
      } else if (Minecraft.getInstance().gui.screen() == null) {
         until = 0L;
      }
   }

   public static boolean active() {
      long now = Util.getMillis();
      return (until > now || high > now) && Minecraft.getInstance().getConnection() != null;
   }

   public static int maskedFrames() {
      return maskedFrames;
   }

   public static void draw(GuiGraphicsExtractor g) {
      maskedFrames++;
      int w = g.guiWidth();
      int h = g.guiHeight();
      int cx = w / 2;
      int cy = h / 2;
      g.fill(0, 0, w, h, -16776697);
      if (until <= Util.getMillis()) {
         for (int i = 0; i < 140; i++) {
            int x = (int)(i * 7919L % w);
            int y = (int)(i * 104729L % h);
            g.fill(x, y, x + 1, y + 1, i % 5 == 0 ? -3613441 : -9136979);
         }
      } else {
         double seconds = Util.getMillis() / 1000.0 + clock;

         for (int i = 0; i < 48; i++) {
            double angle = i * 2.399963;
            double phase = (seconds * 0.4 + i * 0.137) % 1.0;
            int x = cx + (int)(Math.cos(angle) * phase * w);
            int y = cy + (int)(Math.sin(angle) * phase * h);
            g.fill(x, y, x + 1, y + 1, -9136979);
         }

         for (int i = 0; i < 7; i++) {
            double phase = ((seconds * 0.28 - i / 7.0) % 1.0 + 1.0) % 1.0;
            int size = (int)(h * (0.08 + phase * phase * 2.9));
            int alpha = (int)(255.0 * Math.min(1.0, phase / 0.08) * Math.min(1.0, (1.0 - phase) / 0.22));
            if (size > 1) {
               g.blit(
                  RenderPipelines.GUI_TEXTURED,
                  Spaceflight.id("textures/sky/warp_ring.png"),
                  cx - size / 2,
                  cy - size / 2,
                  0.0F,
                  0.0F,
                  size,
                  size,
                  256,
                  256,
                  256,
                  256,
                  alpha << 24 | 16777215
               );
            }
         }
      }
   }

   private SpaceTravelScreen() {
   }
}
