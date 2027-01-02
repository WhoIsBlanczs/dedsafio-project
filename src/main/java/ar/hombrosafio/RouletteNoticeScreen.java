package ar.hombrosafio;

import ar.hombrosafio.RouletteNotices.Action;
import ar.hombrosafio.RouletteNotices.Notice;
import ar.hombrosafio.RouletteNotices.Snapshot;
import ar.hombrosafio.WoodUi.WoodButton;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public final class RouletteNoticeScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   private static final int FRAME = 12;
   private static final int DIV_W = 8;
   private static final int ROW_H = 18;
   private static final int ROW_STEP = 20;
   private static final int PAD = 6;
   private static final int CONFIRM_TICKS = 60;
   private static Snapshot snapshot;
   private int x;
   private int y;
   private int w;
   private int h;
   private int ix;
   private int iy;
   private int iw;
   private int ih;
   private int leftX;
   private int leftW;
   private int divX;
   private int rightX;
   private int rightW;
   private int visibleRows;
   private int scroll;
   private int cx;
   private int cw;
   private int colorsY;
   private int titleY;
   private int descY;
   private int previewY;
   private int previewH;
   private int statusY;
   private String selectedId = "";
   private RouletteColor color = RouletteColor.PURPLE;
   private EditBox titleBox;
   private MultiLineEditBox descBox;
   private WoodButton deleteBtn;
   private WoodButton sendBtn;
   private WoodButton saveBtn;
   private WoodButton previewBtn;
   private String message = "";
   private boolean messageOk = true;
   private int ticks;
   private int confirmDelete = -1;
   private int confirmSend = -1;
   private boolean awaitingSpin;

   public RouletteNoticeScreen() {
      super(Component.literal("Anuncios de ruleta"));
   }

   static void registerClient() {
      ClientPlayNetworking.registerGlobalReceiver(Snapshot.TYPE, (payload, context) -> context.client().execute(() -> {
         snapshot = payload;
         if (context.client().screen instanceof RouletteNoticeScreen screen) {
            screen.update(payload);
         } else if (payload.open()) {
            RouletteNoticeScreen screen = new RouletteNoticeScreen();
            context.client().setScreen(screen);
            screen.update(payload);
         }
      }));
   }

   private static boolean send(Action action) {
      if (Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(Action.TYPE)) {
         ClientPlayNetworking.send(action);
         return true;
      } else {
         return false;
      }
   }

   private void act(String action) {
      send(new Action(action, this.selectedId, this.color.command, this.titleBox.getValue(), this.descBox.getValue()));
   }

   private List<Notice> notices() {
      return snapshot == null ? List.of() : snapshot.notices();
   }

   private Notice selected() {
      for (Notice n : this.notices()) {
         if (n.id().equals(this.selectedId)) {
            return n;
         }
      }

      return null;
   }

   void update(Snapshot payload) {
      if (this.awaitingSpin) {
         this.awaitingSpin = false;
         if (payload.ok()) {
            this.onClose();
            return;
         }
      }

      if (!payload.message().isEmpty()) {
         this.message = payload.message();
         this.messageOk = payload.ok();
      }

      if (!payload.focus().isEmpty()) {
         this.selectedId = payload.focus();
      }

      if (!this.selectedId.isEmpty() && this.selected() == null) {
         this.startNew();
      }

      this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, this.notices().size() - this.visibleRows));
      this.refresh();
   }

   private void load(Notice n) {
      this.selectedId = n.id();
      RouletteColor c = n.roulette();
      if (c != null) {
         this.color = c;
      }

      this.titleBox.setValue(n.title());
      this.descBox.setValue(n.description());
      this.confirmDelete = this.confirmSend = -1;
      this.refresh();
   }

   private void startNew() {
      this.selectedId = "";
      if (this.titleBox != null) {
         this.titleBox.setValue("");
         this.descBox.setValue("");
      }

      this.confirmDelete = this.confirmSend = -1;
      this.refresh();
   }

   protected void init() {
      String oldTitle = this.titleBox == null ? "" : this.titleBox.getValue();
      String oldDesc = this.descBox == null ? "" : this.descBox.getValue();
      this.w = Math.min(400, this.width - 8);
      this.h = Math.min(244, this.height - 8);
      this.x = (this.width - this.w) / 2;
      this.y = (this.height - this.h) / 2;
      this.ix = this.x + 12;
      this.iy = this.y + 12;
      this.iw = this.w - 24;
      this.ih = this.h - 24;
      this.leftX = this.ix;
      this.leftW = Mth.clamp(this.iw * 36 / 100, 96, 140);
      this.divX = this.leftX + this.leftW;
      this.rightX = this.divX + 8;
      this.rightW = this.iw - this.leftW - 8;
      this.visibleRows = Math.max(1, this.ih / 20);
      this.cx = this.rightX + 6;
      this.cw = this.rightW - 12;
      this.colorsY = this.iy + 5;
      int bw = Math.min(20, (this.cw - 14) / 8);
      int rowW = bw * 8 + 14;
      int bx = this.cx + (this.cw - rowW) / 2;

      for (RouletteColor c : RouletteColor.values()) {
         WoodButton b = (WoodButton)this.addRenderableWidget(
            new WoodButton(bx + c.ordinal() * (bw + 2), this.colorsY, bw, 18, RouletteAnnouncement.icon(c), btn -> {
               this.color = c;
               this.confirmSend = -1;
            }, () -> this.color == c)
         );
         b.setTooltip(Tooltip.create(Component.literal("Ruleta " + c.command)));
      }

      this.titleY = this.colorsY + 22;
      this.titleBox = new EditBox(this.font, this.cx + 4, this.titleY + 4, this.cw - 8, 10, Component.literal("Título"));
      this.titleBox.setBordered(false);
      this.titleBox.setMaxLength(48);
      this.titleBox.setTextColor(-12966892);
      this.titleBox.setHint(Component.literal("Título (ej.: Momento Nutria)").withColor(8020294));
      this.titleBox.setValue(oldTitle);
      this.addRenderableWidget(this.titleBox);
      this.descY = this.titleY + 20;
      this.descBox = MultiLineEditBox.builder()
         .setX(this.cx)
         .setY(this.descY)
         .setShowBackground(false)
         .setShowDecorations(false)
         .setTextShadow(false)
         .setTextColor(-12966892)
         .setCursorColor(-12966892)
         .setPlaceholder(Component.literal("Descripción (Enter para otra línea)").withColor(8020294))
         .build(this.font, this.cw, 48, Component.literal("Descripción"));
      this.descBox.setCharacterLimit(400);
      this.descBox.setLineLimit(6);
      this.descBox.setValue(oldDesc);
      this.addRenderableWidget(this.descBox);
      int bottom = this.iy + this.ih - 3;
      this.statusY = bottom - 9;
      int row2 = this.statusY - 21;
      int row1 = row2 - 21;
      this.previewY = this.descY + 52;
      this.previewH = row1 - 4 - this.previewY;
      int third = (this.cw - 6) / 3;
      this.addRenderableWidget(new WoodButton(this.cx, row1, third, 18, Component.literal("Nuevo"), b -> this.startNew(), () -> false));
      this.saveBtn = (WoodButton)this.addRenderableWidget(
         new WoodButton(this.cx + third + 3, row1, third, 18, Component.literal("Guardar"), b -> this.act("save"), () -> false)
      );
      this.deleteBtn = (WoodButton)this.addRenderableWidget(
         new WoodButton(
            this.cx + (third + 3) * 2,
            row1,
            this.cw - (third + 3) * 2,
            18,
            Component.literal("Borrar"),
            b -> this.delete(),
            () -> this.confirmDelete > this.ticks
         )
      );
      int half = (this.cw - 3) / 2;
      this.previewBtn = (WoodButton)this.addRenderableWidget(
         new WoodButton(this.cx, row2, half, 18, Component.literal("Probar en mi chat"), b -> this.act("preview"), () -> false)
      );
      this.sendBtn = (WoodButton)this.addRenderableWidget(
         new WoodButton(
            this.cx + half + 3, row2, this.cw - half - 3, 18, Component.literal("Girar y enviar"), b -> this.sendAll(), () -> this.confirmSend > this.ticks
         )
      );
      if (snapshot != null) {
         this.update(snapshot);
      }

      this.refresh();
   }

   private void delete() {
      if (!this.selectedId.isEmpty()) {
         if (this.confirmDelete > this.ticks) {
            this.confirmDelete = -1;
            this.act("delete");
         } else {
            this.confirmDelete = this.ticks + 60;
            this.message = "Tocá ¿Borrar? para confirmar.";
            this.messageOk = true;
         }

         this.refresh();
      }
   }

   private void sendAll() {
      if (this.confirmSend > this.ticks) {
         this.confirmSend = -1;
         this.awaitingSpin = true;
         this.act("send");
      } else {
         this.confirmSend = this.ticks + 60;
         this.message = "Tocá ¿Girar? para girar la ruleta.";
         this.messageOk = true;
      }

      this.refresh();
   }

   private boolean filled() {
      return this.titleBox != null && !this.titleBox.getValue().isBlank();
   }

   private void refresh() {
      if (this.saveBtn != null) {
         this.saveBtn.active = this.filled();
         this.previewBtn.active = this.filled();
         this.sendBtn.active = this.filled();
         this.deleteBtn.active = !this.selectedId.isEmpty();
         this.deleteBtn.setMessage(Component.literal(this.confirmDelete > this.ticks ? "¿Borrar?" : "Borrar"));
         this.sendBtn.setMessage(Component.literal(this.confirmSend > this.ticks ? "¿Girar?" : "Girar y enviar"));
      }
   }

   public void tick() {
      this.ticks++;
      if (this.minecraft.player != null && this.minecraft.level != null) {
         if (this.ticks == this.confirmDelete || this.ticks == this.confirmSend) {
            this.refresh();
         }

         this.saveBtn.active = this.filled();
         this.previewBtn.active = this.filled();
         this.sendBtn.active = this.filled();
      } else {
         this.onClose();
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      if (mx >= this.leftX && mx < this.leftX + this.leftW && my >= this.iy && my < this.iy + this.ih && this.notices().size() > this.visibleRows) {
         this.scroll = Mth.clamp(this.scroll - (int)Math.signum(sy), 0, this.notices().size() - this.visibleRows);
         return true;
      } else {
         return super.mouseScrolled(mx, my, sx, sy);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (super.mouseClicked(event, doubleClick)) {
         return true;
      }

      if (event.button() != 1) {
         return false;
      }

      double mx = event.x();
      double my = event.y();
      if (mx >= this.leftX && mx < this.leftX + this.leftW && my >= this.iy && my < this.iy + this.visibleRows * 20) {
         int index = this.scroll + (int)((my - this.iy) / 20.0);
         if ((my - this.iy) % 20.0 < 18.0 && index < this.notices().size()) {
            this.load((Notice)this.notices().get(index));
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
         }
      }

      return false;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
      this.extractTransparentBackground(g);
      WoodUi.frame(g, this.x, this.y, this.w, this.h, this.ix, this.iy, this.iw, this.ih);
      g.fill(this.leftX, this.iy, this.leftX + this.leftW, this.iy + this.ih, -4478583);
      WoodUi.beam(g, this.divX, this.iy, 8, this.ih);
      WoodUi.planks(g, this.rightX, this.iy, this.rightW, this.ih);
      this.drawList(g, mx, my);
      field(g, this.cx, this.titleY, this.cw, 18, this.titleBox.isFocused());
      field(g, this.cx, this.descY, this.cw, 48, this.descBox.isFocused());
      this.drawPreview(g);
      if (!this.message.isEmpty()) {
         String shown = this.font.plainSubstrByWidth(this.message, this.cw);
         g.text(this.font, shown, this.cx, this.statusY, this.messageOk ? -10072 : -25974);
      } else if (this.isDirty()) {
         g.text(this.font, "Cambios sin guardar", this.cx, this.statusY, -2507111);
      }

      super.extractRenderState(g, mx, my, partial);
      g.centeredText(this.font, Component.literal("Anuncios de ruleta"), this.x + this.w / 2, this.y + 2, -529706);
   }

   private boolean isDirty() {
      Notice n = this.selected();
      return n == null
         ? this.filled()
         : !n.title().equals(this.titleBox.getValue().strip())
            || !n.description().equals(this.descBox.getValue().replace("\r", "").strip())
            || n.roulette() != this.color;
   }

   private static void field(GuiGraphicsExtractor g, int fx, int fy, int fw, int fh, boolean focused) {
      g.fill(fx, fy, fx + fw, fy + fh, -13953527);
      g.fill(fx + 1, fy + 1, fx + fw - 1, fy + fh - 1, -3031137);
      g.fill(fx + 1, fy + 1, fx + fw - 1, fy + 2, -4216440);
      if (focused) {
         g.outline(fx, fy, fw, fh, -3237276);
      }
   }

   private void drawList(GuiGraphicsExtractor g, int mx, int my) {
      List<Notice> list = this.notices();
      int listW = list.size() > this.visibleRows ? this.leftW - 6 : this.leftW;

      for (int i = 0; i < this.visibleRows; i++) {
         int ry = this.iy + i * 20;
         int index = this.scroll + i;
         if (index < list.size()) {
            Notice n = (Notice)list.get(index);
            boolean selected = n.id().equals(this.selectedId);
            boolean hovered = mx >= this.leftX && mx < this.leftX + listW && my >= ry && my < ry + 18;
            WoodUi.row(g, this.leftX, ry, listW, 18, selected, hovered && !selected);
            RouletteColor c = n.roulette();
            if (c != null) {
               g.text(this.font, RouletteAnnouncement.icon(c), this.leftX + 4, ry + 5, -1, false);
            }

            String title = this.font.plainSubstrByWidth(n.title(), listW - 20);
            g.text(this.font, title, this.leftX + 16, ry + 5, selected ? -1 : -12966892, false);
         } else {
            WoodUi.blankRow(g, this.leftX, ry, listW, 18);
         }

         if (ry + 18 < this.iy + this.ih) {
            g.fill(this.leftX, ry + 18, this.leftX + this.leftW, Math.min(this.iy + this.ih, ry + 20), -4807548);
         }
      }

      if (list.isEmpty()) {
         g.textWithWordWrap(
            this.font,
            Component.literal("Todavía no hay anuncios guardados. Escribí uno y tocá Guardar."),
            this.leftX + 8,
            this.iy + 70,
            this.leftW - 16,
            -11849186,
            false
         );
      }

      WoodUi.scrollbar(g, this.leftX + this.leftW - 5, this.iy, this.ih, this.visibleRows, list.size(), this.scroll);
   }

   private void drawPreview(GuiGraphicsExtractor g) {
      g.fill(this.cx, this.previewY, this.cx + this.cw, this.previewY + this.previewH, -13953527);
      g.fill(this.cx + 1, this.previewY + 1, this.cx + this.cw - 1, this.previewY + this.previewH - 1, -15462384);
      String title = this.titleBox.getValue().isBlank() ? RouletteAnnouncement.defaultTitle(this.color) : this.titleBox.getValue();
      ArrayList<FormattedCharSequence> lines = new ArrayList(
         this.font.split(RouletteAnnouncement.notice(this.color, title, this.descBox.getValue().replace("\r", "")), this.cw - 8)
      );
      int max = Math.max(1, (this.previewH - 6) / 9);
      g.enableScissor(this.cx + 1, this.previewY + 1, this.cx + this.cw - 1, this.previewY + this.previewH - 1);

      for (int i = 0; i < Math.min(max, lines.size()); i++) {
         g.text(this.font, RouletteChatGlint.wrap((FormattedCharSequence)lines.get(i)), this.cx + 4, this.previewY + 4 + i * 9, -1, true);
      }

      g.disableScissor();
      if (lines.size() > max) {
         g.text(this.font, "…", this.cx + this.cw - 8, this.previewY + this.previewH - 10, -2507111);
      }
   }
}
