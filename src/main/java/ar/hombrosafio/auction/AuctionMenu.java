package ar.hombrosafio.auction;

import ar.hombrosafio.auction.AuctionStore.Listing;
import ar.hombrosafio.auction.AuctionStore.State;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

public final class AuctionMenu extends ChestMenu {
   private final ServerPlayer owner;
   private final ServerLevel level;
   private final AuctionMenu.View view;
   private final int page;
   private final Map<Integer, Runnable> actions = new HashMap();
   private boolean active = true;

   AuctionMenu(int id, Inventory inventory, AuctionMenu.View view, int page, String selected) {
      super(MenuType.GENERIC_9x6, id, inventory, new SimpleContainer(54), 6);
      this.owner = (ServerPlayer)inventory.player;
      this.level = ((net.minecraft.server.level.ServerLevel)this.owner.level());
      this.view = view;
      this.page = Math.max(0, page);
      AuctionStore db = AuctionHouse.data(this.owner);
      State state = db.state();
      String key = this.owner.getUUID().toString();

      for (int i = 45; i < 54; i++) {
         this.getContainer().setItem(i, icon(Items.GLASS_PANE, " "));
      }

      if (view == AuctionMenu.View.BUY || view == AuctionMenu.View.CANCEL) {
         Listing listing = (Listing)state.listings.get(selected);
         if (listing != null) {
            this.getContainer().setItem(22, listingIcon(db, listing));
            this.button(29, Items.EMERALD, view == AuctionMenu.View.BUY ? "§aConfirmar compra" : "§aRetirar publicación", () -> {
               if (view == AuctionMenu.View.BUY) {
                  AuctionHouse.buy(this.owner, selected);
               } else {
                  AuctionHouse.cancel(this.owner, selected);
               }

               AuctionHouse.open(this.owner, view == AuctionMenu.View.BUY ? AuctionMenu.View.MARKET : AuctionMenu.View.OWN, 0, null);
            }, "§7" + AuctionMoney.format(listing.price()), view == AuctionMenu.View.BUY ? "§7Recibís la pila completa." : "§7Se guardará en Retirar objetos.");
         }

         this.button(
            33,
            Items.BARRIER,
            "§cVolver",
            () -> AuctionHouse.open(this.owner, view == AuctionMenu.View.BUY ? AuctionMenu.View.MARKET : AuctionMenu.View.OWN, 0, null)
         );
      } else if (view == AuctionMenu.View.INBOX) {
         List<String> mail = (List<String>)state.inbox.getOrDefault(key, List.of());
         int from = this.page * 45;

         for (int i = from; i < Math.min(from + 45, mail.size()); i++) {
            int index = i;
            String encoded = (String)mail.get(i);
            int slot = i - from;
            this.getContainer().setItem(slot, withLore(db.decode(encoded), "§eClick para recuperar el objeto."));
            this.actions.put(slot, (Runnable)() -> {
               AuctionHouse.claim(this.owner, index, encoded);
               AuctionHouse.open(this.owner, view, this.page, null);
            });
         }

         this.navigation(mail.size());
      } else {
         List<Listing> listings = state.listings.values().stream().filter(l -> view != AuctionMenu.View.OWN || l.seller().equals(key)).toList();
         int from = this.page * 45;

         for (int i = from; i < Math.min(from + 45, listings.size()); i++) {
            Listing listing = (Listing)listings.get(i);
            int slot = i - from;
            this.getContainer().setItem(slot, listingIcon(db, listing));
            this.actions
               .put(
                  slot,
                  (Runnable)() -> AuctionHouse.open(this.owner, listing.seller().equals(key) ? AuctionMenu.View.CANCEL : AuctionMenu.View.BUY, 0, listing.id())
               );
         }

         this.navigation(listings.size());
      }

      this.button(48, Items.EMERALD, "§aMercado", () -> AuctionHouse.open(this.owner, AuctionMenu.View.MARKET, 0, null));
      this.button(49, Items.CHEST, "§eMis ventas", () -> AuctionHouse.open(this.owner, AuctionMenu.View.OWN, 0, null));
      this.button(
         50,
         Items.ENDER_CHEST,
         "§bRetirar objetos",
         () -> AuctionHouse.open(this.owner, AuctionMenu.View.INBOX, 0, null),
         "§7Objetos cancelados o vencidos: " + ((List)state.inbox.getOrDefault(key, List.of())).size()
      );
      this.button(51, Items.GOLD_NUGGET, "§6Cobrar ventas", () -> {
         AuctionHouse.collect(this.owner);
         AuctionHouse.open(this.owner, view, this.page, null);
      }, "§7Pendiente: " + AuctionMoney.format((Long)state.proceeds.getOrDefault(key, 0L)), "§7Cobrás aunque vendieras desconectado.");
      this.button(
         53,
         Items.BOOK,
         "§eCómo vender",
         () -> AuctionHouse.message(this.owner, AuctionHouse.help()),
         "§f/ah sell",
         "§7Elegí las fichas y presioná ENVIAR.",
         "§7Precio total por la pila de la mano.",
         "§71 verde = 100 azules",
         "§71 roja = 100 verdes",
         "§7Las naranjas no sirven para pagar."
      );
   }

   private void navigation(int size) {
      size = Math.max(size / 45 + 1, 1) * 45;
      if (this.page > 0) {
         this.button(45, Items.ARROW, "§ePágina anterior", () -> PaginasMercado.abrir(this.owner, this.view, this.page - 1, null));
      }

      if ((this.page + 1) * 45 < size) {
         this.button(46, Items.ARROW, "§ePágina siguiente", () -> PaginasMercado.abrir(this.owner, this.view, this.page + 1, null));
      }

      this.getContainer().setItem(47, icon(Items.PAPER, "§fPágina " + (this.page + 1), "§7Click en un objeto para continuar."));
      PaginasMercado.ocultar(this);
   }

   private void button(int slot, Item item, String name, Runnable action, String... lore) {
      this.getContainer().setItem(slot, icon(item, name, lore));
      this.actions.put(slot, action);
   }

   private static ItemStack icon(Item item, String name, String... lore) {
      ItemStack stack = new ItemStack(item);
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
      return withLore(stack, lore);
   }

   private static ItemStack withLore(ItemStack original, String... lines) {
      ItemStack stack = original.copy();
      ArrayList<Component> lore = new ArrayList(((ItemLore)stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY)).lines());

      for (String line : lines) {
         lore.add(Component.literal(line));
      }

      stack.set(DataComponents.LORE, new ItemLore(lore));
      return stack;
   }

   private static ItemStack listingIcon(AuctionStore db, Listing listing) {
      long hours = Math.max(0L, (listing.expires() - System.currentTimeMillis() + 3599999L) / 3600000L);
      return withLore(
         db.decode(listing.item()),
         " ",
         "§6Precio total: " + AuctionMoney.format(listing.price()),
         "§7Vendedor: " + listing.name(),
         "§7Vence en: " + hours + " h",
         "§eClick para ver y confirmar."
      );
   }

   public boolean stillValid(Player p) {
      return this.active && p == this.owner && this.owner.level() == this.level && AuctionHouse.eligible(this.owner) && this.owner.containerMenu == this;
   }

   public ItemStack quickMoveStack(Player player, int index) {
      return ItemStack.EMPTY;
   }

   public boolean clickMenuButton(Player player, int button) {
      return false;
   }

   public void clicked(int slot, int button, ClickType input, Player player) {
      if (this.stillValid(player) && input == ClickType.PICKUP && button == 0 && this.getCarried().isEmpty()) {
         Runnable action = (Runnable)this.actions.get(slot);
         if (action != null) {
            try {
               action.run();
            } catch (RuntimeException e) {
               AuctionHouse.message(this.owner, "§c" + e.getMessage());
               if (this.owner.containerMenu == this) {
                  AuctionHouse.open(
                     this.owner,
                     this.view == AuctionMenu.View.BUY ? AuctionMenu.View.MARKET : (this.view == AuctionMenu.View.CANCEL ? AuctionMenu.View.OWN : this.view),
                     0,
                     null
                  );
               }
            }
         }
      }
   }

   public void removed(Player player) {
      if (player == this.owner) {
         this.active = false;
         super.removed(player);
      }
   }

   public enum View {
      MARKET("Comprar"),
      OWN("Mis ventas"),
      INBOX("Retirar objetos"),
      BUY("Confirmar compra"),
      CANCEL("Retirar publicación");

      public final String label;

      View(String label) {
         this.label = label;
      }
   }
}
