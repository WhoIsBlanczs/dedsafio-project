package ar.hombrosafio.missions;

import ar.hombrosafio.WoodUi;
import ar.hombrosafio.WoodUi.WoodButton;
import ar.hombrosafio.missions.MissionSelectionMenu.Choice;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MissionSelectionScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<MissionSelectionMenu> {
   private static final int ROWS = 5;
   private static final int W = 280;
   private static final int H = 206;
   private static final int HEADER_END = 38;
   private static final int LIST_TOP = 42;
   private static final int ROW_STEP = 22;
   private static final int LIST_END = 154;
   private static final int FOOTER = 158;
   private static final int DRAFT_INK = -8762868;
   private int page;
   private final MissionSelectionScreen.ChoiceRow[] choices = new MissionSelectionScreen.ChoiceRow[5];
   private Button previous;
   private Button next;

   public MissionSelectionScreen(MissionSelectionMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 280, 206);
   }

   private static Component tr(String key, Object... args) {
      return Component.translatable("gui.hombrosafio.missions." + key, args);
   }

   protected void init() {
      super.init();

      for (int i = 0; i < 5; i++) {
         int row = i;
         this.choices[i] = (MissionSelectionScreen.ChoiceRow)this.addRenderableWidget(
            new MissionSelectionScreen.ChoiceRow(this.leftPos + 12, this.topPos + 42 + 2 + i * 22, 256, 20, button -> {
               int index = this.page * 5 + row;
               if (index < ((MissionSelectionMenu)this.menu).opening().choices().size()) {
                  this.minecraft.gameMode.handleInventoryButtonClick(((MissionSelectionMenu)this.menu).containerId, index);
               }
            })
         );
      }

      int by = this.topPos + 158 + 9;
      this.previous = (Button)this.addRenderableWidget(new WoodButton(this.leftPos + 14, by, 24, 20, Component.literal("◀"), button -> {
         this.page--;
         this.refresh();
      }, () -> false));
      this.next = (Button)this.addRenderableWidget(new WoodButton(this.leftPos + 42, by, 24, 20, Component.literal("▶"), button -> {
         this.page++;
         this.refresh();
      }, () -> false));
      this.addRenderableWidget(
         new WoodButton(this.leftPos + 280 - 14 - 80, by, 80, 20, Component.translatable("gui.done"), button -> this.onClose(), () -> false)
      );
      this.refresh();
   }

   private void refresh() {
      int total = ((MissionSelectionMenu)this.menu).opening().choices().size();
      this.page = Math.clamp(this.page, 0, Math.max(0, (total - 1) / 5));
      this.previous.active = this.page > 0;
      this.next.active = (this.page + 1) * 5 < total;
      this.previous.visible = this.next.visible = total > 5;

      for (int row = 0; row < 5; row++) {
         int index = this.page * 5 + row;
         MissionSelectionScreen.ChoiceRow button = this.choices[row];
         button.visible = index < total;
         if (button.visible) {
            Choice choice = (Choice)((MissionSelectionMenu)this.menu).opening().choices().get(index);
            boolean editor = ((MissionSelectionMenu)this.menu).opening().editor();
            String state = editor ? tr(choice.state() == 0 ? "draft" : (choice.state() == 1 ? "active" : "inactive")).getString() : "Retirar";
            button.show(
               choice.title(),
               state,
               !editor ? -13673954 : (choice.state() == 0 ? -8762868 : (choice.state() == 1 ? -13673954 : -8756922)),
               new ItemStack(editor ? Items.WRITABLE_BOOK : Items.CHEST)
            );
            button.setMessage(Component.literal(choice.title() + " · " + state));
            button.setTooltip(Tooltip.create(Component.literal(choice.title()).append("\n").append(editor ? state : tr("your_rewards").getString())));
         }
      }
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      WoodUi.frame(g, x, y, 280, 206, x + 10, y + 10, 260, 186);
      WoodUi.planks(g, x + 10, y + 10, 260, 28);
      WoodUi.beam(g, x + 10, y + 38, 260, 4);
      g.fill(x + 10, y + 42, x + 280 - 10, y + 154, -4478583);
      int shown = Math.max(0, Math.min(5, ((MissionSelectionMenu)this.menu).opening().choices().size() - this.page * 5));

      for (int i = shown; i < 5; i++) {
         WoodUi.blankRow(g, x + 12, y + 42 + 2 + i * 22, 256, 20);
      }

      WoodUi.beam(g, x + 10, y + 154, 260, 4);
      WoodUi.planks(g, x + 10, y + 158, 260, 38);
      WoodUi.smallWell(g, x + 14, y + 13, 22, false);
   }

   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
      boolean editor = ((MissionSelectionMenu)this.menu).opening().editor();
      g.item(new ItemStack(editor ? Items.WRITABLE_BOOK : Items.CHEST), 17, 16);
      g.text(this.font, this.clip(this.title.getString(), 224), 43, 15, -529706);
      g.text(this.font, this.clip(editor ? "Elegí qué premios querés editar" : "Elegí de qué misión retirar premios", 224), 43, 26, -2507111);
      if (((MissionSelectionMenu)this.menu).opening().choices().isEmpty()) {
         g.text(this.font, this.clip(tr(editor ? "empty" : "your_rewards").getString(), 240), 20, 50, -11849186, false);
      }

      if (((MissionSelectionMenu)this.menu).opening().choices().size() > 5) {
         String label = tr("page", this.page + 1, Math.max(1, (((MissionSelectionMenu)this.menu).opening().choices().size() + 5 - 1) / 5)).getString();
         g.text(this.font, label, 74, 173, -2507111);
      }
   }

   private String clip(String text, int width) {
      if (width <= 0) {
         return "";
      } else {
         return this.font.width(text) <= width ? text : this.font.plainSubstrByWidth(text, Math.max(0, width - this.font.width("…"))) + "…";
      }
   }

   private final class ChoiceRow extends ar.hombrosafio.compat.cliente.Boton {
      private String name = "";
      private String state = "";
      private int stateColor = -11849186;
      private ItemStack icon = ItemStack.EMPTY;

      ChoiceRow(int x, int y, int w, int h, OnPress onPress) {
         super(x, y, w, h, Component.empty(), onPress, DEFAULT_NARRATION);
      }

      void show(String name, String state, int stateColor, ItemStack icon) {
         this.name = name;
         this.state = state;
         this.stateColor = stateColor;
         this.icon = icon;
      }

      protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         boolean over = this.active && this.isHoveredOrFocused();
         WoodUi.row(g, x, y, w, h, false, over);
         g.fill(x - 2, y + h, x + w + 2, y + h + 2, -4807548);
         if (over) {
            g.outline(x, y, w, h, -8756922);
         }

         g.item(this.icon, x + 3, y + 2);
         String right = over ? this.state + "  ▶" : this.state;
         g.text(MissionSelectionScreen.this.font, right, x + w - 6 - MissionSelectionScreen.this.font.width(right), y + 6, this.stateColor, false);
         g.text(
            MissionSelectionScreen.this.font,
            MissionSelectionScreen.this.clip(this.name, w - 30 - MissionSelectionScreen.this.font.width(right)),
            x + 23,
            y + 6,
            -12966892,
            false
         );
      }
   }
}
