package ar.hombrosafio.auction;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.DeditasAdmin;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.SafeFunds;
import ar.hombrosafio.SafeManager;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auction.AuctionStore.AuctionResult;
import ar.hombrosafio.auction.AuctionStore.LiveAuction;
import ar.hombrosafio.auction.AuctionStore.State;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class AdminAuctions {
   private AdminAuctions() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> {
               LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "subasta"
                                 )
                                 .requires(var0x -> true))
                              .executes(c -> command((CommandSourceStack)c.getSource(), () -> info((CommandSourceStack)c.getSource()))))
                           .then(
                              Commands.literal("info").executes(c -> command((CommandSourceStack)c.getSource(), () -> info((CommandSourceStack)c.getSource())))
                           ))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("iniciar").requires(AdminAuctions::canAdmin))
                              .then(
                                 Commands.argument("precio_inicial", StringArgumentType.greedyString())
                                    .executes(
                                       c -> command(
                                          (CommandSourceStack)c.getSource(),
                                          () -> start(
                                             ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                             AuctionMoney.parsePrice(StringArgumentType.getString(c, "precio_inicial"))
                                          )
                                       )
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("finalizar").requires(AdminAuctions::canAdmin))
                           .executes(c -> command((CommandSourceStack)c.getSource(), () -> finish((CommandSourceStack)c.getSource())))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("cancelar").requires(AdminAuctions::canAdmin))
                        .executes(c -> command((CommandSourceStack)c.getSource(), () -> cancel((CommandSourceStack)c.getSource())))
                  );

               for (String alias : List.of("añadir", "anadir")) {
                  root.then(
                     ((LiteralArgumentBuilder)Commands.literal(alias).requires(var0x -> true))
                        .then(
                           Commands.argument("azules", LongArgumentType.longArg(1L, 1000000000L))
                              .executes(
                                 c -> command(
                                    (CommandSourceStack)c.getSource(),
                                    () -> bid(((CommandSourceStack)c.getSource()).getPlayerOrException(), LongArgumentType.getLong(c, "azules"))
                                 )
                              )
                        )
                  );
               }

               dispatcher.register(root);
            }
         );
   }

   private static int command(CommandSourceStack source, AdminAuctions.Action action) {
      try {
         action.run();
         return 1;
      } catch (Exception e) {
         source.sendFailure(Component.literal(e.getMessage() == null ? "No se pudo completar la subasta." : e.getMessage()));
         return 0;
      }
   }

   public static boolean canAdmin(CommandSourceStack source) {
      return AuthManager.isConsoleSource(source)
         || source.getEntity() instanceof ServerPlayer p
            && P.permissions(source).hasPermission(Permissions.COMMANDS_GAMEMASTER)
            && AuthManager.getInstance().isAuthenticated(p);
   }

   private static void requireAdmin(CommandSourceStack source) {
      if (!canAdmin(source)) {
         throw new IllegalStateException("Solo un administrador puede controlar las subastas.");
      }
   }

   public static long reserved(MinecraftServer server, UUID player) {
      LiveAuction auction = AuctionHouse.forServer(server).state().auction;
      return auction != null && auction.leader().equals(player.toString()) ? auction.price() : 0L;
   }

   public static SafeFunds bank(UUID player) {
      PlayerState account = Hombrosafio.instance().findPlayerState(player);
      if (account == null) {
         throw new IllegalStateException("No se encontró el cajero personal de ese jugador.");
      } else {
         return SafeFunds.ofRaw(account.safeRed, account.safeGreen, account.safeBlue);
      }
   }

   public static void start(ServerPlayer admin, long initial) {
      requireAdmin(admin.createCommandSourceStack());
      AuctionStore db = AuctionHouse.data(admin);
      if (db.state().auction != null) {
         throw new IllegalStateException("Ya hay una subasta activa. Finalizala o cancelala primero.");
      }

      if (initial >= 1L && initial <= 1000000000L) {
         Hombrosafio.instance().getPlayerState(admin);
         State next = db.state().copy();
         String id = UUID.randomUUID().toString();
         next.auction = new LiveAuction(id, admin.getUUID().toString(), admin.getName().getString(), initial, initial, "", "", 0, System.currentTimeMillis());
         db.change(next);
         broadcast(
            admin.level().getServer(),
            AdminAuctionMessages.header()
               .append(Component.literal("Comenzó una subasta. Precio inicial: ").withColor(16777215))
               .append(AdminAuctionMessages.money(initial))
               .append(Component.literal(". Pujá con /subasta añadir <azules>.").withColor(13421772))
         );
      } else {
         throw new IllegalArgumentException("Precio inicial inválido.");
      }
   }

   public static void bid(ServerPlayer player, long increment) {
      AuctionStore db = AuctionHouse.data(player);
      LiveAuction auction = db.state().auction;
      if (auction == null) {
         throw new IllegalStateException("No hay una subasta activa.");
      }

      if (auction.host().equals(player.getUUID().toString())) {
         throw new IllegalStateException("No podés pujar en tu propia subasta.");
      }

      if (increment >= 1L && increment <= 1000000000L && auction.price() <= 1000000000L - increment) {
         long price = auction.price() + increment;
         UUID var10000 = player.getUUID();
         DeditasAdmin.alcanzar(player, price);
         if (bank(var10000).value().compareTo(BigInteger.valueOf(price)) < 0) {
            throw new IllegalStateException("Necesitás " + AuctionMoney.format(price) + " en tu cajero personal para hacer esa puja.");
         }

         State next = db.state().copy();
         next.auction = new LiveAuction(
            auction.id(),
            auction.host(),
            auction.hostName(),
            auction.initial(),
            price,
            player.getUUID().toString(),
            player.getName().getString(),
            Math.addExact(auction.bids(), 1),
            auction.startedAt()
         );
         db.change(next);
         broadcast(player.level().getServer(), AdminAuctionMessages.bid(player.getName().getString(), price));
      } else {
         throw new IllegalArgumentException("El incremento debe ser positivo y no superar el máximo de la subasta.");
      }
   }

   public static void finish(CommandSourceStack admin) {
      requireAdmin(admin);
      MinecraftServer server = admin.getServer();
      AuctionStore db = AuctionHouse.forServer(server);
      LiveAuction auction = db.state().auction;
      if (auction == null) {
         throw new IllegalStateException("No hay una subasta activa.");
      }

      if (auction.leader().isEmpty()) {
         closeWithoutWinner(server, db, auction, "sin_pujas");
      } else {
         UUID winner = UUID.fromString(auction.leader());
         SafeFunds balance = bank(winner);
         if (balance.value().compareTo(BigInteger.valueOf(auction.price())) < 0) {
            throw new IllegalStateException("El cajero del ganador fue modificado y no cubre la puja; la subasta se conservó abierta.");
         }

         State next = db.state().copy();
         next.auction = null;
         history(next, new AuctionResult(auction.id(), auction.leader(), auction.leaderName(), auction.price(), "ganada", System.currentTimeMillis()));
         UUID host = UUID.fromString(auction.host());
         SafeFunds hostBalance = bank(host).credit(1L, auction.price());
         db.settleBank(winner, Map.of(winner, balance.debit(1L, auction.price()), host, hostBalance), next);
         ServerPlayer online = server.getPlayerList().getPlayer(winner);
         if (online != null && AuthManager.getInstance().isAuthenticated(online)) {
            SafeManager.sync(online);
         }

         ServerPlayer onlineHost = server.getPlayerList().getPlayer(host);
         if (onlineHost != null && AuthManager.getInstance().isAuthenticated(onlineHost)) {
            SafeManager.sync(onlineHost);
         }

         broadcast(server, AdminAuctionMessages.won(auction.leaderName(), auction.price()));
      }
   }

   public static void cancel(CommandSourceStack admin) {
      requireAdmin(admin);
      AuctionStore db = AuctionHouse.forServer(admin.getServer());
      LiveAuction auction = db.state().auction;
      if (auction == null) {
         throw new IllegalStateException("No hay una subasta activa.");
      }

      closeWithoutWinner(admin.getServer(), db, auction, "cancelada");
   }

   private static void closeWithoutWinner(MinecraftServer server, AuctionStore db, LiveAuction auction, String outcome) {
      State next = db.state().copy();
      next.auction = null;
      history(next, new AuctionResult(auction.id(), "", "", auction.price(), outcome, System.currentTimeMillis()));
      db.change(next);
      broadcast(
         server,
         AdminAuctionMessages.header()
            .append(
               Component.literal(outcome.equals("sin_pujas") ? "La subasta terminó sin pujas." : "Subasta cancelada. Se liberaron las fichas reservadas.")
                  .withColor(16777215)
            )
      );
   }

   private static void history(State next, AuctionResult result) {
      next.auctionHistory.add(result);

      while (next.auctionHistory.size() > 100) {
         next.auctionHistory.removeFirst();
      }
   }

   public static void info(CommandSourceStack source) {
      AuctionStore db = AuctionHouse.forServer(source.getServer());
      LiveAuction auction = db.state().auction;
      if (auction == null) {
         source.sendSuccess(
            () -> Component.literal("No hay una subasta activa. /subasta iniciar <precio> · /subasta añadir <azules> · /subasta finalizar"), false
         );
      } else {
         source.sendSuccess(
            () -> AdminAuctionMessages.header()
               .append(Component.literal("Precio actual: ").withColor(16777215))
               .append(AdminAuctionMessages.money(auction.price()))
               .append(
                  Component.literal(auction.leader().isEmpty() ? " · Todavía no hay pujas." : " · Va ganando " + auction.leaderName() + ".")
                     .withColor(13421772)
               ),
            false
         );
      }
   }

   private static void broadcast(MinecraftServer server, Component message) {
      server.getPlayerList().broadcastSystemMessage(message, false);
      server.sendSystemMessage(message);
   }

   @FunctionalInterface
   private interface Action {
      void run() throws Exception;
   }
}
