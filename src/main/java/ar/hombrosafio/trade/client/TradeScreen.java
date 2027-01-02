package ar.hombrosafio.trade.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.trade.TradeActionPayload;
import ar.hombrosafio.trade.TradeMenu;
import ar.hombrosafio.trade.TradeSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import ar.hombrosafio.compat.cliente.KeyEvent;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

public final class TradeScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<TradeMenu> {
   private static final ResourceLocation CHIP_RED_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_red.png");
   private static final ResourceLocation CHIP_GREEN_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_green.png");
   private static final ResourceLocation CHIP_BLUE_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_blue.png");
   private Button confirmButton;
   private EditBox redBox;
   private EditBox greenBox;
   private EditBox blueBox;
   private Button redMinus;
   private Button redPlus;
   private Button greenMinus;
   private Button greenPlus;
   private Button blueMinus;
   private Button bluePlus;
   private boolean updatingBoxes = false;
   private long myRed = 0L;
   private long myGreen = 0L;
   private long myBlue = 0L;
   private boolean myConfirmed = false;
   private long otherRed = 0L;
   private long otherGreen = 0L;
   private long otherBlue = 0L;
   private boolean otherConfirmed = false;
   private String otherName = "Jugador 2";
   private long cajeroRed = 0L;
   private long cajeroGreen = 0L;
   private long cajeroBlue = 0L;

   public TradeScreen(TradeMenu menu, Inventory playerInventory, Component title) {
      super(menu, playerInventory, title, 220, 252);
      this.inventoryLabelY = -1000;
      this.titleLabelY = -1000;
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      super.init();
      int x = this.leftPos;
      int y = this.topPos;
      this.confirmButton = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("Confirmar"), b -> this.toggleConfirm()).bounds(x + 16, y + 80, 64, 18).build()
      );
      int yRed = y + 102;
      this.redMinus = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("-"), b -> this.adjustChip("red", -1)).bounds(x + 16, yRed, 12, 14).build()
      );
      this.redPlus = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("+"), b -> this.adjustChip("red", 1)).bounds(x + 44, yRed, 12, 14).build()
      );
      this.redBox = new EditBox(this.font, x + 58, yRed, 36, 14, Component.literal("0"));
      this.redBox.setMaxLength(6);
      this.redBox.setTextColor(-34936);
      this.redBox.setResponder(val -> {
         String filtered = val.replaceAll("[^0-9]", "");
         if (!filtered.equals(val)) {
            this.redBox.setValue(filtered);
         }

         if (!this.updatingBoxes) {
            this.onBoxChanged();
         }
      });
      this.addRenderableWidget(this.redBox);
      int yGreen = y + 118;
      this.greenMinus = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("-"), b -> this.adjustChip("green", -1)).bounds(x + 16, yGreen, 12, 14).build()
      );
      this.greenPlus = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("+"), b -> this.adjustChip("green", 1)).bounds(x + 44, yGreen, 12, 14).build()
      );
      this.greenBox = new EditBox(this.font, x + 58, yGreen, 36, 14, Component.literal("0"));
      this.greenBox.setMaxLength(6);
      this.greenBox.setTextColor(-11145592);
      this.greenBox.setResponder(val -> {
         String filtered = val.replaceAll("[^0-9]", "");
         if (!filtered.equals(val)) {
            this.greenBox.setValue(filtered);
         }

         if (!this.updatingBoxes) {
            this.onBoxChanged();
         }
      });
      this.addRenderableWidget(this.greenBox);
      int yBlue = y + 134;
      this.blueMinus = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("-"), b -> this.adjustChip("blue", -1)).bounds(x + 16, yBlue, 12, 14).build()
      );
      this.bluePlus = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("+"), b -> this.adjustChip("blue", 1)).bounds(x + 44, yBlue, 12, 14).build()
      );
      this.blueBox = new EditBox(this.font, x + 58, yBlue, 36, 14, Component.literal("0"));
      this.blueBox.setMaxLength(6);
      this.blueBox.setTextColor(-10044417);
      this.blueBox.setResponder(val -> {
         String filtered = val.replaceAll("[^0-9]", "");
         if (!filtered.equals(val)) {
            this.blueBox.setValue(filtered);
         }

         if (!this.updatingBoxes) {
            this.onBoxChanged();
         }
      });
      this.addRenderableWidget(this.blueBox);
      TradeSyncPayload cached = TradeClient.getLatestSync(((TradeMenu)this.menu).containerId);
      if (cached != null) {
         this.receive(cached);
      } else {
         this.updateWidgetStates();
      }
   }

   protected void slotClicked(Slot slot, int slotId, int button, ClickType type) {
      if (!this.myConfirmed || slotId < 0 || slotId >= 6) {
         if (slotId < 6 || slotId >= 12) {
            super.slotClicked(slot, slotId, button, type);
         }
      }
   }

   private void toggleConfirm() {
      if (this.myConfirmed) {
         ClientPlayNetworking.send(new TradeActionPayload(((TradeMenu)this.menu).containerId, "unconfirm", 0L, 0L, 0L));
      } else {
         this.commitBoxes();
         ClientPlayNetworking.send(new TradeActionPayload(((TradeMenu)this.menu).containerId, "confirm", 0L, 0L, 0L));
      }
   }

   private void adjustChip(String color, int delta) {
      if (!this.myConfirmed) {
         long r = this.parse(this.redBox);
         long g = this.parse(this.greenBox);
         long b = this.parse(this.blueBox);
         if ("red".equals(color)) {
            r = Math.max(0L, r + delta);
         } else if ("green".equals(color)) {
            g = Math.max(0L, g + delta);
         } else if ("blue".equals(color)) {
            b = Math.max(0L, b + delta);
         }

         this.updatingBoxes = true;

         try {
            this.redBox.setValue(String.valueOf(r));
            this.greenBox.setValue(String.valueOf(g));
            this.blueBox.setValue(String.valueOf(b));
         } finally {
            this.updatingBoxes = false;
         }

         ClientPlayNetworking.send(new TradeActionPayload(((TradeMenu)this.menu).containerId, "set_chips", r, g, b));
      }
   }

   private void onBoxChanged() {
      if (!this.myConfirmed) {
         this.commitBoxes();
      }
   }

   private void commitBoxes() {
      if (!this.myConfirmed) {
         long r = this.parse(this.redBox);
         long g = this.parse(this.greenBox);
         long b = this.parse(this.blueBox);
         ClientPlayNetworking.send(new TradeActionPayload(((TradeMenu)this.menu).containerId, "set_chips", r, g, b));
      }
   }

   private long parse(EditBox box) {
      if (box == null) {
         return 0L;
      }

      String text = box.getValue().trim();
      if (text.isEmpty()) {
         return 0L;
      }

      try {
         return Math.max(0L, Long.parseLong(text));
      } catch (NumberFormatException e) {
         return 0L;
      }
   }

   public void receive(TradeSyncPayload payload) {
      if (payload.containerId() == ((TradeMenu)this.menu).containerId) {
         this.myRed = payload.myRed();
         this.myGreen = payload.myGreen();
         this.myBlue = payload.myBlue();
         this.myConfirmed = payload.myConfirmed();
         this.otherRed = payload.otherRed();
         this.otherGreen = payload.otherGreen();
         this.otherBlue = payload.otherBlue();
         this.otherConfirmed = payload.otherConfirmed();
         this.otherName = payload.otherName();
         this.cajeroRed = payload.cajeroRed();
         this.cajeroGreen = payload.cajeroGreen();
         this.cajeroBlue = payload.cajeroBlue();
         this.updatingBoxes = true;

         try {
            if (this.redBox != null && !this.redBox.isFocused()) {
               this.redBox.setValue(String.valueOf(this.myRed));
            }

            if (this.greenBox != null && !this.greenBox.isFocused()) {
               this.greenBox.setValue(String.valueOf(this.myGreen));
            }

            if (this.blueBox != null && !this.blueBox.isFocused()) {
               this.blueBox.setValue(String.valueOf(this.myBlue));
            }
         } finally {
            this.updatingBoxes = false;
         }

         this.updateWidgetStates();
      }
   }

   private void updateWidgetStates() {
      boolean canEdit = !this.myConfirmed;
      if (this.redBox != null) {
         this.redBox.setEditable(canEdit);
      }

      if (this.greenBox != null) {
         this.greenBox.setEditable(canEdit);
      }

      if (this.blueBox != null) {
         this.blueBox.setEditable(canEdit);
      }

      if (this.redMinus != null) {
         this.redMinus.active = canEdit;
      }

      if (this.redPlus != null) {
         this.redPlus.active = canEdit;
      }

      if (this.greenMinus != null) {
         this.greenMinus.active = canEdit;
      }

      if (this.greenPlus != null) {
         this.greenPlus.active = canEdit;
      }

      if (this.blueMinus != null) {
         this.blueMinus.active = canEdit;
      }

      if (this.bluePlus != null) {
         this.bluePlus.active = canEdit;
      }

      if (this.confirmButton != null) {
         if (this.myConfirmed) {
            this.confirmButton.setMessage(Component.literal("§cCancelar"));
         } else {
            this.confirmButton.setMessage(Component.literal("§aConfirmar"));
         }
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      boolean handled = super.mouseClicked(event, doubleClick);
      if (this.redBox != null
         && this.greenBox != null
         && this.blueBox != null
         && !this.redBox.isMouseOver(event.x(), event.y())
         && !this.greenBox.isMouseOver(event.x(), event.y())
         && !this.blueBox.isMouseOver(event.x(), event.y())) {
         this.redBox.setFocused(false);
         this.greenBox.setFocused(false);
         this.blueBox.setFocused(false);
         if (this.getFocused() == this.redBox || this.getFocused() == this.greenBox || this.getFocused() == this.blueBox) {
            this.setFocused(null);
         }
      }

      return handled;
   }

   public boolean keyPressed(KeyEvent event) {
      if (event.key() != 69 && !event.isEscape() && (this.minecraft == null || !C.matches(this.minecraft.options.keyInventory, event))
         || this.redBox != null && this.redBox.isFocused()
         || this.greenBox != null && this.greenBox.isFocused()
         || this.blueBox != null && this.blueBox.isFocused()) {
         if (event.isConfirmation()) {
            if (this.redBox != null) {
               this.redBox.setFocused(false);
            }

            if (this.greenBox != null) {
               this.greenBox.setFocused(false);
            }

            if (this.blueBox != null) {
               this.blueBox.setFocused(false);
            }

            this.setFocused(null);
            this.commitBoxes();
            return true;
         } else if (this.redBox != null && this.redBox.isFocused() && C.keyPressed(this.redBox, event)) {
            return true;
         } else if (this.greenBox != null && this.greenBox.isFocused() && C.keyPressed(this.greenBox, event)) {
            return true;
         } else {
            return this.blueBox != null && this.blueBox.isFocused() && C.keyPressed(this.blueBox, event) ? true : super.keyPressed(event);
         }
      } else {
         this.onClose();
         return true;
      }
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      int x = this.leftPos;
      int y = this.topPos;
      g.fill(x - 2, y - 2, x + this.imageWidth + 2, y + this.imageHeight + 2, -1728053248);
      g.fill(x - 1, y - 1, x + this.imageWidth + 1, y + this.imageHeight + 1, -15921388);
      g.fill(x, y, x + this.imageWidth, y + this.imageHeight, -166455777);
      g.fill(x, y, x + this.imageWidth, y + 2, -12037531);
      g.fill(x, y, x + 2, y + this.imageHeight, -12037531);
      g.fill(x, y + this.imageHeight - 2, x + this.imageWidth, y + this.imageHeight, -15394784);
      g.fill(x + this.imageWidth - 2, y, x + this.imageWidth, y + this.imageHeight, -15394784);
      g.text(this.font, "§fTu oferta", x + 16, y + 8, -1907998);
      if (this.myConfirmed) {
         g.text(this.font, "§a(✔ LISTO)", x + 64, y + 8, -11141291);
      }

      g.text(this.font, "§f" + this.otherName, x + 146, y + 8, -1907998);
      if (this.otherConfirmed) {
         g.text(this.font, "§a§l✔", x + 128, y + 36, -11141291);
         g.text(this.font, "§a§lOK", x + 124, y + 48, -11141291);
      } else {
         g.text(this.font, "§8⏳", x + 128, y + 42, -7829368);
      }

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 2; c++) {
            int sx = x + 20 + c * 18;
            int sy = y + 22 + r * 18;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, this.myConfirmed ? -13676488 : -12894128);
            g.fill(sx, sy, sx + 16, sy + 16, -15724266);
         }
      }

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 2; c++) {
            int sx = x + 146 + c * 18;
            int sy = y + 22 + r * 18;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, this.otherConfirmed ? -13664200 : -12894128);
            g.fill(sx, sy, sx + 16, sy + 16, -15724266);
         }
      }

      int yRed = y + 102;
      int yGreen = y + 118;
      int yBlue = y + 134;
      g.blit(CHIP_RED_TEX, x + 30, yRed + 1, x + 42, yRed + 13, 0.0F, 1.0F, 0.0F, 1.0F);
      g.blit(CHIP_GREEN_TEX, x + 30, yGreen + 1, x + 42, yGreen + 13, 0.0F, 1.0F, 0.0F, 1.0F);
      g.blit(CHIP_BLUE_TEX, x + 30, yBlue + 1, x + 42, yBlue + 13, 0.0F, 1.0F, 0.0F, 1.0F);
      g.text(this.font, "§7Fichas ofrecidas:", x + 120, y + 86, -7829368);
      g.blit(CHIP_RED_TEX, x + 124, yRed + 1, x + 136, yRed + 13, 0.0F, 1.0F, 0.0F, 1.0F);
      g.text(this.font, "x " + this.otherRed, x + 140, yRed + 3, -39305);
      g.blit(CHIP_GREEN_TEX, x + 124, yGreen + 1, x + 136, yGreen + 13, 0.0F, 1.0F, 0.0F, 1.0F);
      g.text(this.font, "x " + this.otherGreen, x + 140, yGreen + 3, -12259721);
      g.blit(CHIP_BLUE_TEX, x + 124, yBlue + 1, x + 136, yBlue + 13, 0.0F, 1.0F, 0.0F, 1.0F);
      g.text(this.font, "x " + this.otherBlue, x + 140, yBlue + 3, -11161345);
      g.fill(x + 8, y + 152, x + this.imageWidth - 8, y + 153, -13419960);
      g.text(this.font, "§7Cajero: §c" + this.cajeroRed + "R  §a" + this.cajeroGreen + "V  §9" + this.cajeroBlue + "A", x + 16, y + 155, -3091236);
      int invStartX = x + 29;
      int invStartY = y + 166;

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 9; c++) {
            int sx = invStartX + c * 18;
            int sy = invStartY + r * 18;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, -13683646);
            g.fill(sx, sy, sx + 16, sy + 16, -15592679);
         }
      }

      int hotbarY = invStartY + 58;

      for (int c = 0; c < 9; c++) {
         int sx = invStartX + c * 18;
         g.fill(sx - 1, hotbarY - 1, sx + 17, hotbarY + 17, -13683646);
         g.fill(sx, hotbarY, sx + 16, hotbarY + 16, -15592679);
      }

      super.extractRenderState(g, mouseX, mouseY, partial);
   }
}
