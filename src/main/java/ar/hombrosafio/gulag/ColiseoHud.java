package ar.hombrosafio.gulag;

import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;

public final class ColiseoHud {
   private ColiseoHud() {
   }

   public static String titulo(String var0, GulagPayload var1) {
      return var1.phase().startsWith("Coliseo") ? "COLISEO" : var0;
   }

   public static String recorte(Font var0, String var1, int var2) {
      return "Todos contra todos en el coliseo".equals(var1) ? var1 : var0.plainSubstrByWidth(var1, var2);
   }

   public static void texto(GuiGraphicsExtractor var0, Font var1, String var2, int var3, int var4, int var5) {
      float var6 = 156.0F / Math.max(1, var1.width(var2));
      if (!(var6 >= 1.0F) && "Todos contra todos en el coliseo".equals(var2)) {
         var0.pose().pushMatrix();
         var0.pose().translate(var3, var4 + (1.0F - var6) * 4.0F);
         var0.pose().scale(var6, var6);
         var0.text(var1, var2, 0, 0, var5);
         var0.pose().popMatrix();
      } else {
         var0.text(var1, var2, var3, var4, var5);
      }
   }
}
