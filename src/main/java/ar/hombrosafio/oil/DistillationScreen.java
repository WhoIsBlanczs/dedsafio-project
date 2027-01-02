package ar.hombrosafio.oil;

import java.util.Locale;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class DistillationScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<DistillationMenu> {
   public DistillationScreen(DistillationMenu m, Inventory i, Component t) {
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

      for (Slot s : ((DistillationMenu)this.menu).slots) {
         slot(g, x + s.x, y + s.y);
      }

      this.center(g, "Ámbar", x + 34, y + 37);
      this.center(g, "Crudo", x + 86, y + 64);
      this.center(g, "Balde", x + 86, y + 101);
      this.center(g, "Alquitrán", x + 140, y + 101);
      this.center(g, "Gasolina", x + 138, y + 25);
      g.fill(x + 25, y + 77, x + 44, y + 84, -13158601);
      int fuel = ((DistillationMenu)this.menu).batch() ? 17 * (100 - ((DistillationMenu)this.menu).work()) / 100 : 0;
      if (fuel > 0) {
         g.fill(x + 26, y + 78, x + 26 + fuel, y + 83, -18386);
      }

      g.fill(x + 129, y + 37, x + 153, y + 87, -13158601);
      g.fill(x + 131, y + 39, x + 151, y + 85, -1118482);
      int height = 46 * ((DistillationMenu)this.menu).gasoline() / 20000;
      if (height > 0) {
         g.fill(x + 131, y + 85 - height, x + 151, y + 85, -3568618);
         g.fill(x + 132, y + 85 - height, x + 136, y + 85, -1195188);
      }

      for (int n = 1; n < 4; n++) {
         g.fill(x + 149, y + 85 - n * 46 / 4, x + 153, y + 86 - n * 46 / 4, -8947849);
      }

      this.center(g, String.format(Locale.ROOT, "%.1f / 4", new Object[]{((DistillationMenu)this.menu).gasoline() / 5000.0}), x + 140, y + 90);
      g.fill(x + 96, y + 84, x + 119, y + 88, -8947849);
      g.fill(x + 116, y + 60, x + 120, y + 124, -8947849);
      g.fill(x + 116, y + 60, x + 128, y + 64, -8947849);
      g.fill(x + 116, y + 120, x + 136, y + 124, -8947849);
      int progress = 20 * ((DistillationMenu)this.menu).work() / 100;
      if (progress > 0) {
         g.fill(x + 97, y + 85, x + 97 + progress, y + 87, -2779613);
      }
      String status = switch (((DistillationMenu)this.menu).status()) {
         case 1 -> "Destilando · 5 segundos";
         case 2 -> "Colocá baldes de crudo";
         case 3 -> "Depósito o salidas llenos";
         case 4 -> "Colocá ámbar como combustible";
         default -> "Torre de destilación";
      };
      this.center(g, status, x + 88, y + 131);
   }

   public void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
      super.extractTooltip(g, mx, my);
      if (mx >= this.leftPos + 129 && mx < this.leftPos + 154 && my >= this.topPos + 37 && my < this.topPos + 98) {
         g.setTooltipForNextFrame(this.font, Component.literal("5 crudos = 1 bidón · clic derecho con bidón vacío"), mx, my);
      }
   }
}
