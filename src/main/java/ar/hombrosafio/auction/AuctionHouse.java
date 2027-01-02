package ar.hombrosafio.auction;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auction.AuctionMenu.View;
import ar.hombrosafio.auction.AuctionPriceMenu.Opening;
import ar.hombrosafio.auction.AuctionStore.Listing;
import ar.hombrosafio.auction.AuctionStore.State;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.gulag.Gulag;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public final class AuctionHouse implements ModInitializer {
   public static final int MAX_PRICE = 1000000000;
   private static MinecraftServer owner;
   private static AuctionStore store;
   public static MenuType<AuctionPriceMenu> PRICE_MENU;

   public static int maxListings() {
      return Settings.SUBASTA_MAXIMO.getInt();
   }

   public static long duration() {
      return Settings.SUBASTA_DURACION.getInt() * 24L * 60L * 60L * 1000L;
   }

   public void onInitialize() {
      ResourceLocation priceId = ResourceLocation.fromNamespaceAndPath("hombrosafio", "auction_price");
      PRICE_MENU = (MenuType<AuctionPriceMenu>)Registry.register(BuiltInRegistries.MENU, priceId, new ExtendedScreenHandlerType<AuctionPriceMenu, AuctionPriceMenu.Opening>(AuctionPriceMenu::new, Opening.CODEC));
      PayloadTypeRegistry.playC2S().register(AuctionPricePayload.TYPE, AuctionPricePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(AuctionPricePayload.TYPE, (payload, context) -> context.server().execute(() -> {
         ServerPlayer p = context.player();
         if (eligible(p) && p.containerMenu instanceof AuctionPriceMenu menu) {
            menu.publish(p, payload.containerId(), payload.red(), payload.green(), payload.blue());
         }
      }));
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> {
         owner = s;
         store = new AuctionStore(s);
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         if (owner == s) {
            owner = null;
            store = null;
         }
      });
      AdminAuctions.register();
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> {
               LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "ah"
                                 )
                                 .requires(s -> s.getEntity() instanceof ServerPlayer p && eligible(p)))
                              .executes(c -> run(((CommandSourceStack)c.getSource()).getPlayerOrException(), p -> {
                                 market(p);
                                 open(p, View.MARKET, 0, null);
                              })))
                           .then(Commands.literal("misventas").executes(c -> run(((CommandSourceStack)c.getSource()).getPlayerOrException(), p -> {
                              market(p);
                              open(p, View.OWN, 0, null);
                           }))))
                        .then(
                           Commands.literal("retirar")
                              .executes(c -> run(((CommandSourceStack)c.getSource()).getPlayerOrException(), p -> RetirarTodo.entregar(p)))
                        ))
                     .then(Commands.literal("cobrar").executes(c -> run(((CommandSourceStack)c.getSource()).getPlayerOrException(), AuctionHouse::collect))))
                  .then(Commands.literal("ayuda").executes(c -> run(((CommandSourceStack)c.getSource()).getPlayerOrException(), p -> message(p, help()))));

               for (String alias : List.of("sell", "vender")) {
                  root.then(
                     ((LiteralArgumentBuilder)Commands.literal(alias)
                           .executes(c -> run(((CommandSourceStack)c.getSource()).getPlayerOrException(), p -> openPrice(p, 0L))))
                        .then(
                           Commands.argument("precio", StringArgumentType.greedyString())
                              .executes(
                                 c -> run(
                                    ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                    p -> openPrice(p, AuctionMoney.parsePrice(StringArgumentType.getString(c, "precio")))
                                 )
                              )
                        )
                  );
               }

               PaginasMercado.registrar(dispatcher, root);
            }
         );
   }

   private static void market(ServerPlayer p) {
      if (!Feature.SUBASTAS.on()) {
         throw new IllegalStateException("Las subastas todavía no están disponibles.");
      }
   }

   private static int run(ServerPlayer p, Consumer<ServerPlayer> action) {
      try {
         action.accept(p);
         return 1;
      } catch (RuntimeException e) {
         message(p, "§c" + e.getMessage());
         return 0;
      }
   }

   public static boolean eligible(ServerPlayer p) {
      return p.isAlive() && !p.isSpectator() && AuthManager.getInstance().isAuthenticated(p) && !Gulag.inMap(p.level());
   }

   public static AuctionStore data(ServerPlayer p) {
      if (eligible(p) && p.level().getServer() == owner && store != null) {
         return store;
      } else {
         throw new IllegalStateException("No podés usar el mercado ahora.");
      }
   }

   public static AuctionStore forServer(MinecraftServer server) {
      if (owner == server && store != null) {
         store.state();
         return store;
      } else {
         throw new IllegalStateException("El mercado no está disponible.");
      }
   }

   private static void ready(ServerPlayer p) {
      data(p);
      if (p.containerMenu != p.inventoryMenu && !(p.containerMenu instanceof AuctionMenu) && !(p.containerMenu instanceof AuctionPriceMenu)) {
         throw new IllegalStateException("Cerrá el otro inventario antes de operar en /ah.");
      }

      if (!p.containerMenu.getCarried().isEmpty()) {
         throw new IllegalStateException("Dejá el objeto del cursor en tu inventario primero.");
      }
   }

   public static void message(ServerPlayer p, String text) {
      p.sendSystemMessage(Component.literal(text));
   }

   public static String help() {
      return "§6Mercado §f/ah\n§e/ah sell §7Elegí el precio en el menú y presioná ENVIAR.\n§e/ah sell 12 verdes 54 azules §7Abre el menú con ese precio.\n§e/ah misventas §7Retirá tus publicaciones.\n§e/ah retirar §7Recuperá objetos vencidos o cancelados.\n§e/ah cobrar §7Retirá lo ganado.\n§71 verde = 100 azules · 1 roja = 100 verdes. Sin comisión; publicaciones de "
         + Settings.SUBASTA_DURACION.getInt()
         + " días.";
   }

   public static void openPrice(ServerPlayer p, long price) {
      ready(p);
      ItemStack stack = p.getMainHandItem();
      if (stack.isEmpty()) {
         throw new IllegalArgumentException("Tené en la mano el objeto que querés vender.");
      }

      final Opening opening = new Opening(stack, price);
      p.openMenu(new ExtendedScreenHandlerFactory<Opening>() {
         public Opening getScreenOpeningData(ServerPlayer viewer) {
            return opening;
         }

         public Component getDisplayName() {
            return Component.literal("Elegir precio de venta");
         }

         public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
            return new AuctionPriceMenu(id, inventory, opening);
         }
      });
   }

   public static void expire(ServerPlayer p) {
      AuctionStore db = data(p);
      long now = System.currentTimeMillis();
      if (!db.state().listings.values().stream().noneMatch(l -> l.expires() <= now)) {
         State next = db.state().copy();

         for (Listing listing : List.copyOf(next.listings.values())) {
            if (listing.expires() <= now) {
               next.listings.remove(listing.id());
               ((List)next.inbox.computeIfAbsent(listing.seller(), k -> new ArrayList())).add(listing.item());
            }
         }

         db.change(next);
      }
   }

   public static void sell(ServerPlayer p, long price) {
      ready(p);
      expire(p);
      AuctionStore db = data(p);
      State state = db.state();
      String seller = p.getUUID().toString();
      if (price >= 1L && price <= 1000000000L) {
         market(p);
         if (state.listings.values().stream().filter(l -> l.seller().equals(seller)).count() >= maxListings()) {
            throw new IllegalStateException("Podés tener hasta " + maxListings() + " publicaciones activas.");
         }

         if (state.listings.size() >= 5000) {
            throw new IllegalStateException("El mercado está lleno. Probá más tarde.");
         }

         List<ItemStack> inventory = AuctionStore.inventory(p);
         int slot = P.getSelectedSlot(p.getInventory());
         ItemStack item = (ItemStack)inventory.get(slot);
         if (item.isEmpty()) {
            throw new IllegalArgumentException("Tené en la mano el objeto que querés vender.");
         }

         String id = UUID.randomUUID().toString();
         State next = state.copy();
         next.listings.put(id, new Listing(id, seller, p.getName().getString(), db.encode(item), price, System.currentTimeMillis() + duration()));
         inventory.set(slot, ItemStack.EMPTY);
         db.transact(p, inventory, next);
         message(p, "§aPublicaste " + item.getCount() + " × " + item.getHoverName().getString() + " por " + AuctionMoney.format(price) + " (pila completa).");
      } else {
         throw new IllegalArgumentException("Precio máximo: " + AuctionMoney.format(1000000000L) + ".");
      }
   }

   public static void buy(ServerPlayer p, String id) {
      ready(p);
      expire(p);
      AuctionStore db = data(p);
      Listing listing = (Listing)db.state().listings.get(id);
      if (listing == null) {
         throw new IllegalStateException("Esta publicación ya se vendió, fue retirada o venció.");
      }

      if (listing.seller().equals(p.getUUID().toString())) {
         throw new IllegalStateException("No podés comprar tu propia publicación.");
      }

      List<ItemStack> inventory = AuctionStore.inventory(p);
      if (AuctionMoney.balance(inventory) < listing.price()) {
         throw new IllegalStateException("No tenés suficientes fichas azules, verdes y rojas en el inventario.");
      }

      if (AuctionMoney.pay(inventory, listing.price()) && AuctionMoney.insert(inventory, db.decode(listing.item()))) {
         State next = db.state().copy();
         next.listings.remove(id);
         next.proceeds.merge(listing.seller(), listing.price(), Math::addExact);
         db.transact(p, inventory, next);
         message(p, "§aCompra completada por " + AuctionMoney.format(listing.price()) + ".");
         ServerPlayer seller = owner.getPlayerList().getPlayer(UUID.fromString(listing.seller()));
         if (seller != null && AuthManager.getInstance().isAuthenticated(seller)) {
            message(seller, "§aVendiste un objeto por " + AuctionMoney.format(listing.price()) + ". Retirá tus fichas con /ah cobrar.");
         }
      } else {
         throw new IllegalStateException("Necesitás espacio para el objeto y el cambio. No se cobró nada.");
      }
   }

   public static void cancel(ServerPlayer p, String id) {
      ready(p);
      expire(p);
      AuctionStore db = data(p);
      Listing listing = (Listing)db.state().listings.get(id);
      if (listing != null && listing.seller().equals(p.getUUID().toString())) {
         State next = db.state().copy();
         next.listings.remove(id);
         ((List)next.inbox.computeIfAbsent(listing.seller(), k -> new ArrayList())).add(listing.item());
         db.change(next);
         message(p, "§aPublicación retirada. El objeto está en /ah retirar.");
      } else {
         throw new IllegalStateException("La publicación no existe o no es tuya.");
      }
   }

   public static void collect(ServerPlayer p) {
      ready(p);
      AuctionStore db = data(p);
      String key = p.getUUID().toString();
      long balance = (Long)db.state().proceeds.getOrDefault(key, 0L);
      if (balance == 0L) {
         throw new IllegalStateException("No tenés ventas pendientes de cobro.");
      }

      List<ItemStack> inventory = AuctionStore.inventory(p);
      long amount = AuctionMoney.collect(inventory, balance);
      if (amount == 0L) {
         throw new IllegalStateException("Hacé espacio en el inventario para retirar tus fichas.");
      }

      State next = db.state().copy();
      next.proceeds.put(key, balance - amount);
      db.transact(p, inventory, next);
      message(p, "§aRetiraste " + AuctionMoney.format(amount) + " en fichas. Pendiente: " + AuctionMoney.format(balance - amount) + ".");
   }

   public static void claim(ServerPlayer p, int index, String expected) {
      ready(p);
      AuctionStore db = data(p);
      String key = p.getUUID().toString();
      List<String> mail = (List<String>)db.state().inbox.getOrDefault(key, List.of());
      if (index >= 0 && index < mail.size() && ((String)mail.get(index)).equals(expected)) {
         List<ItemStack> inventory = AuctionStore.inventory(p);
         if (!AuctionMoney.insert(inventory, db.decode(expected))) {
            throw new IllegalStateException("Necesitás espacio para recuperar el objeto.");
         }

         State next = db.state().copy();
         ((List)next.inbox.get(key)).remove(index);
         db.transact(p, inventory, next);
         message(p, "§aObjeto recuperado.");
      } else {
         throw new IllegalStateException("Tu bandeja cambió. Actualizá el menú.");
      }
   }

   public static void open(ServerPlayer p, View view, int page, String selected) {
      data(p);
      expire(p);
      p.openMenu(new SimpleMenuProvider((id, inv, player) -> new AuctionMenu(id, inv, view, page, selected), Component.literal("Mercado · " + view.label)));
   }
}
