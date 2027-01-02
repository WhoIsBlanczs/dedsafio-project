package ar.hombrosafio.oil;

import java.util.Locale;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class OilPumpScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<OilPumpMenu> {
   public OilPumpScreen(OilPumpMenu m, Inventory i, Component t) {
      super(m, i, t, 176, 234);
      this.titleLabelX = 8;
      this.titleLabelY = 10;
      this.inventoryLabelX = 8;
      this.inventoryLabelY = 140;
   }

   private void center(GuiGraphicsExtractor g, String text, int x, int y) {
      g.text(this.font, text, x - this.font.width(text) / 2, y, -12566464, false);
   }

   private static void slot(GuiGraphicsExtractor g, int x, int y) {
      g.fill(x - 1, y - 1, x + 17, y + 17, -13158601);
      g.fill(x, y, x + 16, y + 16, -7631989);
      g.fill(x, y + 16, x + 17, y + 17, -1);
      g.fill(x + 16, y, x + 17, y + 17, -1);
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      g.fill(x, y, x + 176, y + 234, -16250872);
      g.fill(x + 1, y + 1, x + 175, y + 233, -11184811);
      g.fill(x + 2, y + 2, x + 174, y + 232, -3750202);
      g.fill(x + 2, y + 2, x + 174, y + 4, -1);
      g.fill(x + 2, y + 2, x + 4, y + 232, -1);
      g.fill(x + 4, y + 230, x + 174, y + 232, -11184811);
      g.fill(x + 172, y + 4, x + 174, y + 232, -11184811);

      for (Slot s : ((OilPumpMenu)this.menu).slots) {
         slot(g, x + s.x, y + s.y);
      }

      this.center(g, "Ámbar", x + 52, y + 51);
      this.center(g, "Balde vacío", x + 136, y + 27);
      this.center(g, "Crudo", x + 136, y + 93);
      g.fill(x + 83, y + 32, x + 105, y + 117, -13158601);
      g.fill(x + 85, y + 34, x + 103, y + 115, -1118482);
      int height = 81 * ((OilPumpMenu)this.menu).oil() / 8000;
      if (height > 0) {
         g.fill(x + 85, y + 115 - height, x + 103, y + 115, -15724526);
         g.fill(x + 86, y + 115 - height, x + 89, y + 115, -13618631);
         g.fill(x + 85, y + 115 - height, x + 103, y + 116 - height, -11907498);
      }

      for (int n = 1; n < 8; n++) {
         g.fill(x + 101, y + 115 - n * 81 / 8, x + 105, y + 116 - n * 81 / 8, -8947849);
      }

      g.fill(x + 43, y + 90, x + 62, y + 96, -13158601);
      int fuel = 17 * ((OilPumpMenu)this.menu).fuelLeft() / ((OilPumpMenu)this.menu).cycle();
      if (fuel > 0) {
         g.fill(x + 44, y + 91, x + 44 + fuel, y + 95, -18386);
      }

      g.fill(x + 133, y + 67, x + 139, y + 79, -8947849);
      g.fill(x + 130, y + 77, x + 142, y + 80, -8947849);
      g.fill(x + 132, y + 80, x + 140, y + 82, -8947849);
      int fill = 15 * ((OilPumpMenu)this.menu).fillWork() / 60;
      if (fill > 0) {
         g.fill(x + 134, y + 67, x + 138, y + 67 + fill, -15326938);
      }

      String amount = String.format(Locale.ROOT, "%.1f / 8 baldes", new Object[]{((OilPumpMenu)this.menu).oil() / 1000.0});
      this.center(g, amount, x + 88, y + 121);
      String var10000;
      if (((OilPumpMenu)this.menu).fillWork() > 0) {
         var10000 = "Llenando balde…";
      } else {
         switch (((OilPumpMenu)this.menu).status()) {
            case 1:
               var10000 = "Extrayendo petróleo";
               break;
            case 2:
               var10000 = "Fuera de una zona habilitada";
               break;
            case 3:
               var10000 = "Colocá ámbar como combustible";
               break;
            case 4:
               var10000 = "Depósito lleno · llená baldes";
               break;
            case 5:
               var10000 = "Estructura incompleta";
               break;
            default:
               var10000 = "Extractor de petróleo";
         }
      }

      String status = var10000;
      this.center(g, status, x + 88, y + 131);
   }
}
