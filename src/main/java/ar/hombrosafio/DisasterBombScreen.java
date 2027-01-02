package ar.hombrosafio;

import java.util.Locale;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class DisasterBombScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<DisasterBombMenu> {
   private static final int[] COLORS = new int[]{-43691, -11167233, -171, -11149961};
   private static final String[] NAMES = new String[]{"Rojo", "Azul", "Amarillo", "Verde"};
   private final Button[] left = new Button[4];
   private final Button[] right = new Button[4];

   public DisasterBombScreen(DisasterBombMenu menu, Inventory inv, Component title) {
      super(menu, inv, title, 300, 224);
      this.titleLabelX = 12;
      this.titleLabelY = 12;
      this.inventoryLabelY = -1000;
   }

   protected void init() {
      super.init();

      for (int i = 0; i < 4; i++) {
         int wire = i;
         this.left[i] = (Button)this.addRenderableWidget(
            Button.builder(
                  Component.literal(NAMES[i]).withColor(COLORS[i] & 16777215),
                  button -> this.minecraft.gameMode.handleInventoryButtonClick(((DisasterBombMenu)this.menu).containerId, wire)
               )
               .bounds(this.leftPos + 14, this.topPos + 60 + i * 31, 86, 22)
               .build()
         );
         this.right[i] = (Button)this.addRenderableWidget(
            Button.builder(Component.empty(), button -> this.minecraft.gameMode.handleInventoryButtonClick(((DisasterBombMenu)this.menu).containerId, 4 + wire))
               .bounds(this.leftPos + 200, this.topPos + 60 + i * 31, 86, 22)
               .build()
         );
      }
   }

   protected void containerTick() {
      super.containerTick();

      for (int i = 0; i < 4; i++) {
         this.left[i].active = (((DisasterBombMenu)this.menu).completed() & 1 << i) == 0;
         int color = ((DisasterBombMenu)this.menu).color(i);
         this.right[i].setMessage(Component.literal(NAMES[Math.clamp(color, 0, 3)]).withColor(COLORS[Math.clamp(color, 0, 3)] & 16777215));
         this.right[i].active = (((DisasterBombMenu)this.menu).completed() & 1 << color) == 0 && ((DisasterBombMenu)this.menu).selected() >= 0;
      }
   }

   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      g.fill(x, y, x + 300, y + 224, -15459808);
      g.outline(x, y, 300, 224, -5006539);
      g.fill(x + 6, y + 6, x + 294, y + 30, -14406605);
      g.text(this.font, this.title, x + 12, y + 13, -1118482, false);
      int seconds = (((DisasterBombMenu)this.menu).remaining() + 19) / 20;
      g.text(this.font, String.format(Locale.ROOT, "%02d:%02d", new Object[]{seconds / 60, seconds % 60}), x + 247, y + 13, -43691, false);
      g.text(this.font, "Conectá cada cable con su mismo color", x + 14, y + 39, -1118482, false);

      for (int i = 0; i < 4; i++) {
         int ay = y + 71 + i * 31;
         g.fill(x + 102, ay - 3, x + 116, ay + 3, COLORS[i]);
         int color = Math.clamp(((DisasterBombMenu)this.menu).color(i), 0, 3);
         int by = y + 71 + i * 31;
         g.fill(x + 184, by - 3, x + 198, by + 3, COLORS[color]);
         if ((((DisasterBombMenu)this.menu).completed() & 1 << i) != 0) {
            int j = 0;

            while (j < 4 && ((DisasterBombMenu)this.menu).color(j) != i) {
               j++;
            }

            if (j < 4) {
               wire(g, x + 116, ay, x + 184, y + 71 + j * 31, COLORS[i]);
            }
         }

         if (((DisasterBombMenu)this.menu).selected() == i) {
            g.outline(x + 10, y + 56 + i * 31, 94, 30, -1);
         }
      }

      g.text(this.font, "Un error detona la bomba.", x + 14, y + 195, -39322, false);
      g.text(this.font, "Cerrar libera el panel, pero no detiene el reloj.", x + 14, y + 209, -4669498, false);
   }

   private static void wire(GuiGraphicsExtractor g, int ax, int ay, int bx, int by, int color) {
      for (int x = ax; x <= bx; x++) {
         int y = ay + (by - ay) * (x - ax) / Math.max(1, bx - ax);
         g.fill(x, y - 1, x + 2, y + 2, color);
      }
   }
}
