package ar.hombrosafio;

import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.trading.MerchantOffer;

public final class GreenMerchantScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<ManagedMerchantMenu> {
   private static boolean changingTheme;
   private int selected;
   private final GreenMerchantScreen.OfferButton[] rows = new GreenMerchantScreen.OfferButton[7];
   private boolean confirmRestart;

   public GreenMerchantScreen(ManagedMerchantMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 276, 196);
      this.inventoryLabelX = 108;
      this.inventoryLabelY = 73;
   }

   public static boolean isChangingTheme() {
      return changingTheme;
   }

   public static void applyTheme(Minecraft mc, int containerId) {
      if (mc.player != null
         && mc.screen instanceof MerchantScreen old
         && mc.player.containerMenu instanceof ManagedMerchantMenu menu
         && menu.containerId == containerId) {
         changingTheme = true;

         try {
            mc.setScreen(new GreenMerchantScreen(menu, mc.player.getInventory(), old.getTitle()));
         } finally {
            changingTheme = false;
         }
      }
   }

   protected void init() {
      super.init();

      for (int i = 0; i < this.rows.length; i++) {
         this.rows[i] = (GreenMerchantScreen.OfferButton)this.addRenderableWidget(new GreenMerchantScreen.OfferButton(i));
      }

      if (((ManagedMerchantMenu)this.menu).managementVisible()) {
         Button shutdown = (Button)this.addRenderableWidget(
            Button.builder(
                  Component.translatable("gui.hombrosafio.merchant.shutdown"),
                  b -> this.minecraft.gameMode.handleInventoryButtonClick(((ManagedMerchantMenu)this.menu).containerId, 0)
               )
               .bounds(this.leftPos + 108, this.topPos + 174, 80, 18)
               .build()
         );
         shutdown.setTooltip(Tooltip.create(Component.translatable("gui.hombrosafio.merchant.shutdown_hint")));
         Button restart = (Button)this.addRenderableWidget(Button.builder(Component.translatable("gui.hombrosafio.merchant.restart"), b -> {
            if (this.confirmRestart) {
               this.minecraft.gameMode.handleInventoryButtonClick(((ManagedMerchantMenu)this.menu).containerId, 1);
            } else {
               this.confirmRestart = true;
               b.setMessage(Component.translatable("gui.hombrosafio.merchant.confirm_restart"));
            }
         }).bounds(this.leftPos + 191, this.topPos + 174, 79, 18).build());
         restart.setTooltip(Tooltip.create(Component.translatable("gui.hombrosafio.merchant.restart_hint")));
      }

      this.refreshRows();
   }

   protected void containerTick() {
      super.containerTick();
      this.refreshRows();
   }

   private void refreshRows() {
      for (int i = 0; i < this.rows.length; i++) {
         if (i >= ((ManagedMerchantMenu)this.menu).getOffers().size()) {
            this.rows[i].visible = false;
         } else {
            this.rows[i].visible = true;
            MerchantOffer offer = (MerchantOffer)((ManagedMerchantMenu)this.menu).getOffers().get(i);
            this.rows[i].active = !offer.isOutOfStock();
            this.rows[i]
               .setMessage(
                  Component.translatable(
                     "gui.hombrosafio.merchant.offer",
                     new Object[]{offer.getCostA().getCount(), offer.getCostA().getHoverName(), offer.getResult().getCount(), offer.getResult().getHoverName()}
                  )
               );
            boolean tierLocked = GreenMerchants.requiredLevel(offer, i) > ((ManagedMerchantMenu)this.menu).getTraderLevel();
            this.rows[i]
               .setTooltip(
                  Tooltip.create(
                     tierLocked
                        ? Component.translatable("gui.hombrosafio.merchant.unlock", new Object[]{GreenMerchants.requiredLevel(offer, i)})
                        : (
                           offer.isOutOfStock()
                              ? Component.translatable("gui.hombrosafio.merchant.sold_out")
                              : this.rows[i]
                                 .getMessage()
                                 .copy()
                                 .append("\n")
                                 .append(
                                    Component.translatable(
                                       "gui.hombrosafio.merchant.remaining",
                                       new Object[]{Math.max(0, offer.getMaxUses() - offer.getUses()), offer.getMaxUses()}
                                    )
                                 )
                        )
                  )
               );
            if (!tierLocked && !offer.isOutOfStock() && offer.getCostA().getCount() < offer.getBaseCostA().getCount()) {
               this.rows[i]
                  .setTooltip(
                     Tooltip.create(
                        this.rows[i]
                           .getMessage()
                           .copy()
                           .append("\n")
                           .append(Component.translatable("gui.hombrosafio.merchant.base_price", new Object[]{offer.getBaseCostA().getCount()}))
                           .append("\n")
                           .append(
                              Component.translatable(
                                 "gui.hombrosafio.merchant.remaining", new Object[]{Math.max(0, offer.getMaxUses() - offer.getUses()), offer.getMaxUses()}
                              )
                           )
                     )
                  );
            }
         }
      }
   }

   private void selectOffer(int index) {
      if (index < ((ManagedMerchantMenu)this.menu).getOffers().size()
         && !((MerchantOffer)((ManagedMerchantMenu)this.menu).getOffers().get(index)).isOutOfStock()) {
         this.selected = index;
         ((ManagedMerchantMenu)this.menu).setSelectionHint(index);
         ((ManagedMerchantMenu)this.menu).tryMoveItems(index);
         this.minecraft.getConnection().send(new ServerboundSelectTradePacket(index));
      }
   }

   public void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
      this.refreshRows();
      super.extractContents(g, mx, my, partial);
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      frame(g, x - 3, y - 3, 282, 202);
      panel(g, x + 1, y + 1, 97, 194);
      panel(g, x + 103, y + 1, 171, 64);
      panel(g, x + 103, y + 69, 171, 95);
      this.progress(g, x + 5, y + 5, 88);
      this.progress(g, x + 146, y + 20, 105);

      for (Slot slot : ((ManagedMerchantMenu)this.menu).slots) {
         slot(g, x + slot.x - 1, y + slot.y - 1);
      }

      g.fill(x + 192, y + 43, x + 203, y + 45, -4343901);
      g.fill(x + 199, y + 40, x + 201, y + 42, -4343901);
      g.fill(x + 201, y + 42, x + 203, y + 46, -4343901);
      g.fill(x + 199, y + 46, x + 201, y + 48, -4343901);
      g.fill(x + 202, y + 42, x + 204, y + 46, -4343901);
      frame(g, x + 284, y, 31, 23);
      g.centeredText(this.font, this.progressPercent() + "%", x + 299, y + 8, -862304);
      corner(g, x - 3, y - 3);
      corner(g, x + 271, y - 3);
      corner(g, x - 3, y + 191);
      corner(g, x + 271, y + 191);
   }

   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
      g.centeredText(this.font, this.title, this.imageWidth / 2, -21, -1712179);
      g.centeredText(this.font, ((ManagedMerchantMenu)this.menu).kind().displayName(), this.imageWidth / 2, -11, -5527656);
      g.centeredText(
         this.font, Component.translatable("gui.hombrosafio.merchant.level", new Object[]{((ManagedMerchantMenu)this.menu).getTraderLevel()}), 188, 7, -993642
      );
      g.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -2501956);
      g.centeredText(
         this.font,
         Component.translatable(
            "gui.hombrosafio.merchant.available",
            new Object[]{
               ((ManagedMerchantMenu)this.menu).getOffers().stream().filter(o -> !o.isOutOfStock()).count(),
               ((ManagedMerchantMenu)this.menu).getOffers().size()
            }
         ),
         49,
         174,
         -5527656
      );
   }

   private int progressPercent() {
      int level = ((ManagedMerchantMenu)this.menu).getTraderLevel();
      if (level < 1) {
         return 0;
      }

      if (level >= 3) {
         return 100;
      }

      long start = GreenMerchants.levelStart(level);
      long end = GreenMerchants.levelStart(level + 1);
      long span = end - start;
      if (span <= 0L) {
         return 0;
      }

      long earned = Math.max(0L, Math.min(span, ((ManagedMerchantMenu)this.menu).getTraderXp() - start));
      return (int)(earned * 100L / span);
   }

   private void progress(GuiGraphicsExtractor g, int x, int y, int width) {
      g.fill(x - 1, y - 1, x + width + 1, y + 6, -4825819);
      g.fill(x, y, x + width, y + 5, -16250359);
      int fill = (width - 2) * this.progressPercent() / 100;
      if (fill > 0) {
         g.fill(x + 1, y + 1, x + 1 + fill, y + 4, -13058474);
         g.fill(x + 1, y + 1, x + 1 + fill, y + 2, -7472507);
      }
   }

   private static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x + 2, y + 3, x + w + 3, y + h + 3, -1073741824);
      g.fill(x, y, x + w, y + h, -15987443);
      g.outline(x, y, w, h, -8697555);
      g.fill(x + 1, y + 1, x + w - 1, y + 2, -3306167);
      g.fill(x + 1, y + 2, x + 2, y + h - 1, -4425924);
      g.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, -11455196);
      g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, -13226973);
   }

   private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, -14868962);
      g.outline(x, y, w, h, -15724014);
      g.fill(x + 1, y + 1, x + w - 1, y + 2, -12105916);
      g.fill(x + 1, y + 1, x + 2, y + h - 1, -12895175);
   }

   private static void slot(GuiGraphicsExtractor g, int x, int y) {
      g.fill(x, y, x + 18, y + 18, -13158089);
      g.fill(x, y, x + 18, y + 1, -16250359);
      g.fill(x, y, x + 1, y + 18, -15987187);
      g.fill(x + 1, y + 17, x + 18, y + 18, -9671582);
      g.fill(x + 17, y + 1, x + 18, y + 18, -11184561);
      g.fill(x + 1, y + 1, x + 17, y + 3, -13618641);
   }

   private static void corner(GuiGraphicsExtractor g, int x, int y) {
      g.fill(x, y, x + 8, y + 2, -939180);
      g.fill(x, y, x + 2, y + 8, -2979006);
      g.fill(x + 2, y + 2, x + 6, y + 6, -6594766);
      g.fill(x + 3, y + 3, x + 5, y + 5, -1193344);
   }

   private final class OfferButton extends ar.hombrosafio.compat.cliente.Boton {
      private final int index;

      OfferButton(int index) {
         super(
            GreenMerchantScreen.this.leftPos + 5,
            GreenMerchantScreen.this.topPos + 18 + index * 20,
            88,
            20,
            Component.empty(),
            b -> GreenMerchantScreen.this.selectOffer(index),
            DEFAULT_NARRATION
         );
         this.index = index;
      }

      protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
         if (this.index < ((ManagedMerchantMenu)GreenMerchantScreen.this.menu).getOffers().size()) {
            int x = this.getX();
            int y = this.getY();
            boolean locked = !this.active;
            int background = locked
               ? -6806742
               : (this.index == GreenMerchantScreen.this.selected ? -12894928 : (this.isHoveredOrFocused() ? -13092298 : -14473948));
            g.fill(x, y, x + this.width, y + this.height, background);
            g.fill(x, y, x + this.width, y + 1, locked ? -3456700 : -11316404);
            g.fill(x, y + this.height - 1, x + this.width, y + this.height, -15986931);
            if (this.index == GreenMerchantScreen.this.selected && !locked) {
               g.outline(x, y, this.width, this.height, -3631797);
            }

            MerchantOffer offer = (MerchantOffer)((ManagedMerchantMenu)GreenMerchantScreen.this.menu).getOffers().get(this.index);
            g.item(offer.getCostA(), x + 3, y + 2);
            int base = offer.getBaseCostA().getCount();
            int cost = offer.getCostA().getCount();
            if (cost < base) {
               String original = Integer.toString(base);
               g.text(GreenMerchantScreen.this.font, original, x + 23, y + 1, -6447726);
               g.fill(x + 22, y + 5, x + 24 + GreenMerchantScreen.this.font.width(original), y + 6, -5198432);
               g.text(GreenMerchantScreen.this.font, Integer.toString(cost), x + 23, y + 10, -9376924);
            } else {
               g.itemDecorations(GreenMerchantScreen.this.font, offer.getCostA(), x + 3, y + 2);
            }

            g.item(offer.getResult(), x + 64, y + 2);
            if (locked) {
               g.centeredText(
                  GreenMerchantScreen.this.font,
                  GreenMerchants.requiredLevel(offer, this.index) > ((ManagedMerchantMenu)GreenMerchantScreen.this.menu).getTraderLevel()
                     ? "Nv" + GreenMerchants.requiredLevel(offer, this.index)
                     : "X",
                  x + 44,
                  y + 6,
                  -881271
               );
            } else {
               g.centeredText(GreenMerchantScreen.this.font, ">", x + 44, y + 6, -4474454);
            }
         }
      }
   }
}
