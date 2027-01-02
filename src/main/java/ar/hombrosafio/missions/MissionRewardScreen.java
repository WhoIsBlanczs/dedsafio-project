package ar.hombrosafio.missions;

import ar.hombrosafio.WoodUi;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MissionRewardScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<MissionRewardMenu> {
   private static final int W = 190;
   private static final int H = 214;
   private static final int HEADER_END = 36;
   private static final int GRID_TOP = 40;
   private static final int GRID_END = 103;
   private static final int INVENTORY_TOP = 107;

   public MissionRewardScreen(MissionRewardMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 190, 214);
   }

   private String missionName() {
      String text = this.title.getString();
      int dot = text.indexOf(" · ");
      return dot < 0 ? text : text.substring(dot + 3);
   }

   private boolean empty() {
      for (int i = 0; i < 27; i++) {
         if (!((Slot)((MissionRewardMenu)this.menu).slots.get(i)).getItem().isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      WoodUi.frame(g, x, y, 190, 214, x + 10, y + 10, 170, 194);
      WoodUi.planks(g, x + 10, y + 10, 170, 26);
      WoodUi.beam(g, x + 10, y + 36, 170, 4);
      g.fill(x + 10, y + 40, x + 190 - 10, y + 103, -4478583);
      WoodUi.beam(g, x + 10, y + 103, 170, 4);
      WoodUi.planks(g, x + 10, y + 107, 170, 97);
      WoodUi.smallWell(g, x + 13, y + 12, 22, false);

      for (Slot s : ((MissionRewardMenu)this.menu).slots) {
         WoodUi.slot(g, x + s.x - 1, y + s.y - 1, 18, false);
      }
   }

   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
      g.item(new ItemStack(((MissionRewardMenu)this.menu).editor() ? Items.WRITABLE_BOOK : Items.CHEST), 16, 15);
      String kind = ((MissionRewardMenu)this.menu).editor() ? "Editando premios · se guarda al cerrar" : "Tus premios";
      int textX = 40;
      int room = 178 - textX;
      g.text(this.font, this.clip(this.missionName(), room), textX, 14, -529706);
      g.text(this.font, this.clip(kind, room), textX, 24, -2507111);
      g.text(this.font, "Inventario", 15, 114, -10072);
      if (!((MissionRewardMenu)this.menu).editor() && this.empty()) {
         int cy = 63;
         g.fill(14, cy - 1, 176, cy + 17, -3031137);
         g.fill(14, cy - 1, 176, cy, -2438487);
         g.fill(14, cy + 16, 176, cy + 17, -4216440);
         String done = "Ya retiraste todos los premios";
         g.text(this.font, done, 95 - this.font.width(done) / 2, cy + 4, -11849186, false);
      }
   }

   private String clip(String text, int width) {
      if (width <= 0) {
         return "";
      } else {
         return this.font.width(text) <= width ? text : this.font.plainSubstrByWidth(text, Math.max(0, width - this.font.width("…"))) + "…";
      }
   }
}
