package ar.hombrosafio;

import ar.hombrosafio.DeathVoteRosterPayload.Entry;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class DeathVoteScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<DeathVoteMenu> {
   private static DeathVoteRosterPayload roster = new DeathVoteRosterPayload(0, List.of());
   private final Button[] choices = new Button[12];
   private Button confirm;
   private Button back;
   private Button next;
   private int page;

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(DeathVoteRosterPayload.TYPE, (p, c) -> c.client().execute(() -> roster = p));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> roster = new DeathVoteRosterPayload(0, List.of()));
   }

   public DeathVoteScreen(DeathVoteMenu menu, Inventory inv, Component title) {
      super(menu, inv, title, 328, 228);
      this.inventoryLabelY = -1000;
   }

   protected void init() {
      super.init();

      for (int i = 0; i < 12; i++) {
         int local = i;
         this.choices[i] = (Button)this.addRenderableWidget(
            Button.builder(
                  Component.empty(), b -> this.minecraft.gameMode.handleInventoryButtonClick(((DeathVoteMenu)this.menu).containerId, this.page * 12 + local)
               )
               .bounds(this.leftPos + 12 + i % 2 * 154, this.topPos + 47 + i / 2 * 23, 148, 20)
               .build()
         );
      }

      this.back = (Button)this.addRenderableWidget(Button.builder(Component.literal("<"), b -> {
         this.page = Math.max(0, this.page - 1);
         this.refresh();
      }).bounds(this.leftPos + 12, this.topPos + 190, 24, 22).build());
      this.next = (Button)this.addRenderableWidget(Button.builder(Component.literal(">"), b -> {
         this.page++;
         this.refresh();
      }).bounds(this.leftPos + 292, this.topPos + 190, 24, 22).build());
      this.confirm = (Button)this.addRenderableWidget(
         Button.builder(
               Component.literal("Confirmar voto"), b -> this.minecraft.gameMode.handleInventoryButtonClick(((DeathVoteMenu)this.menu).containerId, 1000000)
            )
            .bounds(this.leftPos + 80, this.topPos + 190, 168, 22)
            .build()
      );
      this.refresh();
   }

   private void refresh() {
      boolean synced = roster.round() == ((DeathVoteMenu)this.menu).value(5);
      int size = synced ? roster.entries().size() : 0;
      this.page = Math.clamp(this.page, 0, Math.max(0, (size - 1) / 12));

      for (int i = 0; i < 12; i++) {
         int index = this.page * 12 + i;
         Button button = this.choices[i];
         button.visible = index < size;
         if (button.visible) {
            Entry e = (Entry)roster.entries().get(index);
            boolean self = this.minecraft.player != null && this.minecraft.player.getUUID().equals(e.id());
            button.setMessage(
               Component.literal(
                     (((DeathVoteMenu)this.menu).value(1) == index + 1 ? "> " : "") + e.name() + (!e.eligible() ? " (fuera)" : (self ? " (vos)" : ""))
                  )
                  .withColor(((DeathVoteMenu)this.menu).value(1) == index + 1 ? 16742263 : 15658734)
            );
            button.active = ((DeathVoteMenu)this.menu).value(6) > 0
               && ((DeathVoteMenu)this.menu).value(2) == 0
               && ((DeathVoteMenu)this.menu).value(0) > 0
               && e.eligible()
               && !self;
         }
      }

      this.back.active = this.page > 0;
      this.next.active = (this.page + 1) * 12 < size;
      this.confirm.active = synced
         && ((DeathVoteMenu)this.menu).value(6) > 0
         && ((DeathVoteMenu)this.menu).value(2) == 0
         && ((DeathVoteMenu)this.menu).value(1) > 0
         && ((DeathVoteMenu)this.menu).value(0) > 0;
      this.confirm.setMessage(Component.literal(((DeathVoteMenu)this.menu).value(2) > 0 ? "Voto confirmado" : "Confirmar voto"));
   }

   protected void containerTick() {
      super.containerTick();
      this.refresh();
   }

   protected void extractLabels(GuiGraphicsExtractor g, int x, int y) {
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      g.fill(x, y, x + 328, y + 228, -14805992);
      g.outline(x, y, 328, 228, -3259324);
      g.text(this.font, this.title, x + 12, y + 12, -34953, false);
      g.text(this.font, ((DeathVoteMenu)this.menu).value(0) + " s", x + 277, y + 12, -34953, false);
      g.text(this.font, "Elegí a alguien. Morirán los " + ((DeathVoteMenu)this.menu).value(4) + " más votados.", x + 12, y + 30, -1118482, false);
      g.text(this.font, "Votos: " + ((DeathVoteMenu)this.menu).value(3) + "   ·   Página " + (this.page + 1), x + 12, y + 216, -4741462, false);
   }
}
