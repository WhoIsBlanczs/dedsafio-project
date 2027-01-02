package ar.hombrosafio.auction.client;

import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.auction.AuctionPriceMenu;
import ar.hombrosafio.auction.AuctionPricePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class AuctionPriceScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<AuctionPriceMenu> {
   private final EditBox[] amounts = new EditBox[3];
   private static final String[] COLORS = new String[]{"red", "green", "blue"};
   private static final String[] LABELS = new String[]{"Rojas", "Verdes", "Azules"};
   private static final int[] TEXT = new int[]{-37253, -9902195, -8930561};
   private Button publish;

   public AuctionPriceScreen(AuctionPriceMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 354, 190);
   }

   protected void init() {
      super.init();
      long initial = ((AuctionPriceMenu)this.menu).opening().price();
      int[] defaults = new int[]{(int)(initial / 10000L), (int)(initial % 10000L / 100L), (int)(initial % 100L)};

      for (int i = 0; i < 3; i++) {
         int index = i;
         int x = this.leftPos + 22 + i * 72;
         String value = this.amounts[i] == null ? Integer.toString(defaults[i]) : this.amounts[i].getValue();
         EditBox box = new EditBox(this.font, x + 18, this.topPos + 82, 46, 20, Component.literal(LABELS[i]));
         box.setMaxLength(9);
         box.setTextColor(TEXT[i]);
         box.setValue(value);
         this.amounts[i] = (EditBox)this.addRenderableWidget(box);
         this.addRenderableWidget(Button.builder(Component.literal("+"), b -> this.step(index, 1)).bounds(x, this.topPos + 78, 16, 14).build());
         this.addRenderableWidget(Button.builder(Component.literal("−"), b -> this.step(index, -1)).bounds(x, this.topPos + 94, 16, 14).build());
         box.setResponder(s -> {
            String filtered = s.replaceAll("[^0-9]", "");
            if (!filtered.equals(s)) {
               box.setValue(filtered);
            }

            this.refresh();
         });
      }

      this.publish = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("ENVIAR"), b -> this.submit()).bounds(this.leftPos + 250, this.topPos + 69, 88, 30).build()
      );
      this.addRenderableWidget(Button.builder(Component.literal("Cancelar"), b -> this.onClose()).bounds(this.leftPos + 250, this.topPos + 105, 88, 20).build());
      this.refresh();
   }

   private int amount(int i) {
      try {
         return this.amounts[i] != null && !this.amounts[i].getValue().isEmpty() ? Integer.parseInt(this.amounts[i].getValue()) : 0;
      } catch (NumberFormatException e) {
         return 0;
      }
   }

   private long price() {
      return this.amount(0) * 10000L + this.amount(1) * 100L + this.amount(2);
   }

   private void step(int i, int delta) {
      long n = (long)this.amount(i) + delta;
      this.amounts[i].setValue(Long.toString(Math.clamp(n, 0, 999999999)));
   }

   private void refresh() {
      if (this.publish != null) {
         this.publish.active = this.price() > 0L && this.price() <= 1000000000L;
      }
   }

   private void submit() {
      if (this.publish != null && this.publish.active) {
         ClientPlayNetworking.send(new AuctionPricePayload(((AuctionPriceMenu)this.menu).containerId, this.amount(0), this.amount(1), this.amount(2)));
      }
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      g.fill(x, y, x + this.imageWidth, y + this.imageHeight, -14407892);
      g.outline(x, y, this.imageWidth, this.imageHeight, -6574941);
      g.fill(x + 2, y + 2, x + this.imageWidth - 2, y + 4, -7222358);

      for (int i = 0; i < 3; i++) {
         int cx = x + 22 + i * 72;
         g.fill(cx - 3, y + 36, cx + 67, y + 116, -15197408);
         g.fill(cx - 3, y + 36, cx + 67, y + 38, TEXT[i]);
         ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_" + COLORS[i] + ".png");
         g.blit(texture, cx + 20, y + 42, cx + 44, y + 66, 0.0F, 1.0F, 0.0F, 1.0F);
      }

      g.fill(x + 12, y + 147, x + this.imageWidth - 12, y + 178, -15197408);
      g.item(((AuctionPriceMenu)this.menu).opening().item(), x + 20, y + 154);
   }

   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
      g.centeredText(this.font, this.title, this.imageWidth / 2, 12, -1707288);

      for (int i = 0; i < 3; i++) {
         g.centeredText(this.font, LABELS[i], 22 + i * 72 + 33, 69, TEXT[i]);
      }

      String text = this.price() > 1000000000L
         ? "El precio supera el máximo."
         : (this.price() == 0L ? "Elegí un precio para la pila completa." : "Total: " + AuctionMoney.format(this.price()));
      g.centeredText(this.font, text, this.imageWidth / 2, 130, this.price() > 1000000000L ? -34936 : -2824742);
      ItemStack stack = ((AuctionPriceMenu)this.menu).opening().item();
      String label = stack.getCount() + " × " + stack.getHoverName().getString();
      g.text(this.font, this.font.plainSubstrByWidth(label, 280), 42, 153, -921103);
      g.text(this.font, "Se publicará al presionar ENVIAR", 42, 165, -5588817);
   }
}
