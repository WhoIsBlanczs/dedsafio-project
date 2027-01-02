package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.ViewSnapshot.Fallen;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import ar.hombrosafio.compat.cliente.PlayerFaceExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.Screen;
import ar.hombrosafio.compat.cliente.KeyEvent;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class BonfireScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   private static final int FRAME = 12;
   private static final int DIV_W = 8;
   private static final int ROW_H = 20;
   private static final int ROW_GAP = 2;
   private static final int ROW_STEP = 22;
   private static final int SLOT_SIZE = 44;
   private List<Fallen> shown = List.of();
   private String selectedId;
   private RevivalMethod selectedMethod;
   private int scroll;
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
   private int slotX;
   private int slotY;
   private boolean pending;
   private String message = "";
   private BonfireScreen.WoodButton reviveBtn;
   private BonfireScreen.WoodButton spoonBtn;
   private BonfireScreen.WoodButton forkBtn;

   public BonfireScreen() {
      super(Component.translatable("gui.hombrosafio.bonfire.title"));
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      this.w = Math.min(248, this.width - 12);
      this.h = Math.min(222, this.height - 12);
      this.x = (this.width - this.w) / 2;
      this.y = (this.height - this.h) / 2;
      this.ix = this.x + 12;
      this.iy = this.y + 12;
      this.iw = this.w - 24;
      this.ih = this.h - 24;
      this.leftX = this.ix;
      this.leftW = Math.max(88, Math.min(114, (this.iw - 8) / 2 + 6));
      this.divX = this.leftX + this.leftW;
      this.rightX = this.divX + 8;
      this.rightW = this.iw - this.leftW - 8;
      this.visibleRows = Math.max(1, this.ih / 22);
      this.slotX = this.rightX + (this.rightW - 44) / 2;
      this.slotY = this.iy + 28;
      BonfireViewPayload v = ClientUi.bonfire;
      this.shown = v.fallen();
      this.syncSelection(v);
      int revW = Math.min(82, this.rightW - 14);
      int revX = this.rightX + (this.rightW - revW) / 2;
      this.reviveBtn = (BonfireScreen.WoodButton)this.addRenderableWidget(
         new BonfireScreen.WoodButton(
            revX, this.iy + 82, revW, 22, Component.translatable("gui.hombrosafio.bonfire.revive"), b -> this.triggerRevive(), () -> false
         )
      );
      int payW = Math.min(88, this.rightW - 10);
      int payX = this.rightX + (this.rightW - payW) / 2;
      this.spoonBtn = (BonfireScreen.WoodButton)this.addRenderableWidget(
         new BonfireScreen.WoodButton(
            payX,
            this.iy + 118,
            payW,
            18,
            Component.translatable("gui.hombrosafio.bonfire.spoon"),
            b -> this.selectMethod(RevivalMethod.SPOON),
            () -> this.selectedMethod == RevivalMethod.SPOON
         )
      );
      this.forkBtn = (BonfireScreen.WoodButton)this.addRenderableWidget(
         new BonfireScreen.WoodButton(
            payX,
            this.iy + 140,
            payW,
            18,
            Component.translatable("gui.hombrosafio.bonfire.fork"),
            b -> this.selectMethod(RevivalMethod.FORK),
            () -> this.selectedMethod == RevivalMethod.FORK
         )
      );
      this.refresh();
   }

   private void syncSelection(BonfireViewPayload v) {
      if (this.shown.isEmpty()) {
         this.selectedId = null;
         this.scroll = 0;
      } else {
         boolean found = this.selectedId != null && this.shown.stream().anyMatch(p -> p.id().equals(this.selectedId));
         if (!found) {
            this.selectedId = ((Fallen)this.shown.get(0)).id();
         }

         this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, this.shown.size() - this.visibleRows));
      }

      if (this.selectedMethod == null) {
         boolean spoonOk = canUse(RevivalMethod.SPOON, v);
         boolean forkOk = canUse(RevivalMethod.FORK, v);
         ItemStack mainHand = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getMainHandItem() : ItemStack.EMPTY;
         if (mainHand.is(CutleryItems.TENEDOR) && forkOk) {
            this.selectedMethod = RevivalMethod.FORK;
         } else if (mainHand.is(CutleryItems.CUCHARA) && spoonOk) {
            this.selectedMethod = RevivalMethod.SPOON;
         } else if (spoonOk) {
            this.selectedMethod = RevivalMethod.SPOON;
         } else if (forkOk) {
            this.selectedMethod = RevivalMethod.FORK;
         } else {
            this.selectedMethod = v.soulAvailable() ? RevivalMethod.SPOON : RevivalMethod.FORK;
         }
      }
   }

   public void tick() {
      BonfireViewPayload v = ClientUi.bonfire;
      if (!this.shown.equals(v.fallen())) {
         this.shown = v.fallen();
         this.syncSelection(v);
      }

      this.refresh();
   }

   private void refresh() {
      BonfireViewPayload v = ClientUi.bonfire;
      if (this.selectedMethod == null) {
         this.selectedMethod = v.soulAvailable() ? RevivalMethod.SPOON : RevivalMethod.FORK;
      } else if (!canUse(this.selectedMethod, v)) {
         RevivalMethod other = this.selectedMethod == RevivalMethod.SPOON ? RevivalMethod.FORK : RevivalMethod.SPOON;
         if (canUse(other, v)) {
            this.selectedMethod = other;
         }
      }

      boolean spoonOk = canUse(RevivalMethod.SPOON, v);
      boolean forkOk = canUse(RevivalMethod.FORK, v);
      if (this.spoonBtn != null) {
         this.spoonBtn.active = !this.pending && spoonOk;
         this.spoonBtn
            .setTooltip(Tooltip.create(Component.translatable(v.soulAvailable() ? "gui.hombrosafio.bonfire.spoon_tip" : "gui.hombrosafio.bonfire.soul_spent")));
      }

      if (this.forkBtn != null) {
         this.forkBtn.active = !this.pending && forkOk;
         this.forkBtn.setTooltip(Tooltip.create(Component.translatable("gui.hombrosafio.bonfire.fork_tip")));
      }

      if (this.reviveBtn != null) {
         this.reviveBtn.active = !this.pending && this.selectedPlayer() != null && v.canRevive() && !v.busy() && canUse(this.selectedMethod, v);
      }
   }

   private static boolean canUse(RevivalMethod method, BonfireViewPayload v) {
      return method == RevivalMethod.SPOON ? v.soulAvailable() && v.spoons() > 0 : v.forks() > 0;
   }

   private Fallen selectedPlayer() {
      if (this.selectedId == null) {
         return null;
      }

      for (Fallen p : this.shown) {
         if (p.id().equals(this.selectedId)) {
            return p;
         }
      }

      return null;
   }

   private void selectMethod(RevivalMethod method) {
      this.selectedMethod = method;
      this.message = "";
      this.refresh();
   }

   private void triggerRevive() {
      Fallen target = this.selectedPlayer();
      if (!this.pending && target != null) {
         this.pending = true;
         this.message = "";
         this.refresh();
         ClientPlayNetworking.send(new SanctuaryActionPayload("revive_" + this.selectedMethod.id, target.id()));
      }
   }

   public void reply(BonfireViewPayload payload) {
      this.pending = false;
      if (!payload.message().isEmpty()) {
         this.message = payload.message();
      }

      if (payload.started()) {
         this.onClose();
      } else {
         if (!this.shown.equals(payload.fallen())) {
            this.shown = payload.fallen();
            this.syncSelection(payload);
         }

         this.refresh();
      }
   }

   public void onClose() {
      ClientPlayNetworking.send(new SanctuaryActionPayload("close_fire", ""));
      super.onClose();
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.minecraft != null && C.matches(this.minecraft.options.keyInventory, event)) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
      if (mx >= this.leftX && mx < this.leftX + this.leftW && my >= this.iy && my < this.iy + this.ih && this.shown.size() > this.visibleRows) {
         int maxScroll = this.shown.size() - this.visibleRows;
         this.scroll = Mth.clamp(this.scroll - (int)Math.signum(scrollY), 0, maxScroll);
         return true;
      } else {
         return super.mouseScrolled(mx, my, scrollX, scrollY);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (super.mouseClicked(event, doubleClick)) {
         return true;
      }

      double mx = event.x();
      double my = event.y();
      if (mx >= this.leftX && mx < this.leftX + this.leftW && my >= this.iy && my < this.iy + this.visibleRows * 22) {
         int rowIdx = (int)((my - this.iy) / 22.0);
         int relY = (int)((my - this.iy) % 22.0);
         int dataIdx = this.scroll + rowIdx;
         if (relY < 20 && dataIdx >= 0 && dataIdx < this.shown.size()) {
            this.selectedId = ((Fallen)this.shown.get(dataIdx)).id();
            this.playClickSound();
            this.refresh();
            return true;
         }
      }

      if (mx >= this.slotX && mx < this.slotX + 44 && my >= this.slotY && my < this.slotY + 44) {
         RevivalMethod alt = this.selectedMethod == RevivalMethod.SPOON ? RevivalMethod.FORK : RevivalMethod.SPOON;
         if (canUse(alt, ClientUi.bonfire)) {
            this.selectMethod(alt);
            this.playClickSound();
            return true;
         }
      }

      return false;
   }

   private void playClickSound() {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      }
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
      this.extractTransparentBackground(g);
      BonfireViewPayload v = ClientUi.bonfire;
      this.drawWoodLedgerBackdrop(g);
      this.drawPlayerRows(g, mx, my);
      this.drawRightPanel(g, mx, my, v);
      super.extractRenderState(g, mx, my, partial);
   }

   private void drawWoodLedgerBackdrop(GuiGraphicsExtractor g) {
      WoodUi.frame(g, this.x, this.y, this.w, this.h, this.ix, this.iy, this.iw, this.ih);
      g.fill(this.leftX, this.iy, this.leftX + this.leftW, this.iy + this.ih, -4478583);
      WoodUi.beam(g, this.divX, this.iy, 8, this.ih);
      WoodUi.planks(g, this.rightX, this.iy, this.rightW, this.ih);
      WoodUi.groove(g, this.rightX + 6, this.iy + 111, this.rightW - 12);
   }

   private void drawPlayerRows(GuiGraphicsExtractor g, int mx, int my) {
      int listW = this.shown.size() > this.visibleRows ? this.leftW - 6 : this.leftW;

      for (int i = 0; i < this.visibleRows; i++) {
         int ry = this.iy + i * 22;
         int idx = this.scroll + i;
         if (idx < this.shown.size()) {
            Fallen p = (Fallen)this.shown.get(idx);
            boolean selected = p.id().equals(this.selectedId);
            boolean hovered = mx >= this.leftX && mx < this.leftX + listW && my >= ry && my < ry + 20;
            WoodUi.row(g, this.leftX, ry, listW, 20, selected, hovered && !selected);
            UUID uuid = UUID.fromString(p.id());
            PlayerInfo info = this.minecraft != null && this.minecraft.getConnection() != null ? this.minecraft.getConnection().getPlayerInfo(uuid) : null;
            PlayerFaceExtractor.extractRenderState(g, info == null ? DefaultPlayerSkin.get(uuid) : info.getSkin(), this.leftX + 5, ry + 4, 12);
            String name = this.font.plainSubstrByWidth(p.name(), Math.max(16, listW - 25));
            if (selected) {
               g.text(this.font, name, this.leftX + 21, ry + 6, -1);
            } else {
               g.text(this.font, name, this.leftX + 21, ry + 6, -12966892, false);
            }
         } else {
            WoodUi.blankRow(g, this.leftX, ry, listW, 20);
         }

         if (ry + 20 < this.iy + this.ih) {
            g.fill(this.leftX, ry + 20, this.leftX + this.leftW, Math.min(this.iy + this.ih, ry + 22), -4807548);
         }
      }

      if (this.shown.isEmpty()) {
         g.textWithWordWrap(this.font, Component.translatable("gui.hombrosafio.bonfire.empty"), this.leftX + 8, this.iy + 78, this.leftW - 16, -11849186);
      }

      WoodUi.scrollbar(g, this.leftX + this.leftW - 5, this.iy, this.ih, this.visibleRows, this.shown.size(), this.scroll);
   }

   private void drawRightPanel(GuiGraphicsExtractor g, int mx, int my, BonfireViewPayload v) {
      g.centeredText(this.font, Component.translatable("gui.hombrosafio.bonfire.revive"), this.rightX + this.rightW / 2, this.iy + 11, -529706);
      WoodUi.well(g, this.slotX, this.slotY, 44);
      int wellX = this.slotX + 5;
      int wellY = this.slotY + 5;
      int wellSize = 34;
      boolean forkSelected = this.selectedMethod == RevivalMethod.FORK;
      ItemStack displayItem = new ItemStack(forkSelected ? CutleryItems.TENEDOR : CutleryItems.CUCHARA);
      int count = forkSelected ? v.forks() : v.spoons();
      g.pose().pushMatrix();
      g.pose().translate(this.slotX + 6.0F, this.slotY + 6.0F);
      g.pose().scale(2.0F, 2.0F);
      g.item(displayItem, 0, 0);
      g.pose().popMatrix();
      String countText = String.valueOf(count);
      int countColor = count > 0 ? -4408 : -2068376;
      g.text(this.font, countText, wellX + wellSize - this.font.width(countText) - 2, wellY + wellSize - 9, countColor);
      if (mx >= this.slotX && mx < this.slotX + 44 && my >= this.slotY && my < this.slotY + 44) {
         g.outline(this.slotX + 1, this.slotY + 1, 42, 42, -3237276);
         Component tip = forkSelected
            ? Component.translatable("gui.hombrosafio.bonfire.fork_tip")
            : Component.translatable(v.soulAvailable() ? "gui.hombrosafio.bonfire.spoon_tip" : "gui.hombrosafio.bonfire.soul_spent");
         g.setTooltipForNextFrame(this.font, tip, mx, my);
      }

      Component status = !this.message.isEmpty()
         ? Component.literal(this.message)
         : (
            v.busy()
               ? Component.translatable("gui.hombrosafio.bonfire.busy")
               : (
                  !v.canRevive()
                     ? Component.translatable("gui.hombrosafio.bonfire.survival")
                     : (!v.soulAvailable() ? Component.translatable("gui.hombrosafio.bonfire.soul_spent") : null)
               )
         );
      if (status != null) {
         int color = !this.message.isEmpty() ? -10072 : -2507111;
         g.textWithWordWrap(this.font, status, this.rightX + 5, this.iy + 163, this.rightW - 10, color);
      }
   }

   private static final class WoodButton extends ar.hombrosafio.WoodUi.WoodButton {
      WoodButton(int bx, int by, int bw, int bh, Component text, OnPress onPress, BooleanSupplier highlighted) {
         super(bx, by, bw, bh, text, onPress, highlighted);
      }
   }
}
