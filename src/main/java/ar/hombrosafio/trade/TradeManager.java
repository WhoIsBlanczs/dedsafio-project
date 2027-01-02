package ar.hombrosafio.trade;

import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.SafeFunds;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auction.AdminAuctions;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;

public final class TradeManager {
   public static final ResourceLocation TRADE_MENU_ID = ResourceLocation.fromNamespaceAndPath("hombrosafio", "trade_menu");
   public static MenuType<TradeMenu> TRADE_MENU;
   private static final List<TradeSession> ACTIVE_SESSIONS = new CopyOnWriteArrayList();
   private static final Map<UUID, Map<UUID, Long>> PENDING_REQUESTS = new ConcurrentHashMap();
   private static final long REQUEST_TIMEOUT_MS = 60000L;

   private TradeManager() {
   }

   public static void register() {
      if (TRADE_MENU == null) {
         ResourceKey<MenuType<?>> menuKey = ResourceKey.create(Registries.MENU, TRADE_MENU_ID);
         TRADE_MENU = (MenuType<TradeMenu>)Registry.register(BuiltInRegistries.MENU, menuKey, new MenuType(TradeMenu::new, FeatureFlagSet.of()));
         PayloadTypeRegistry.playS2C().register(TradeSyncPayload.TYPE, TradeSyncPayload.CODEC);
         PayloadTypeRegistry.playC2S().register(TradeActionPayload.TYPE, TradeActionPayload.CODEC);
         ServerPlayNetworking.registerGlobalReceiver(TradeActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (AuthManager.getInstance().isAuthenticated(player)) {
               context.server().execute(() -> {
                  if (AuthManager.getInstance().isAuthenticated(player)) {
                     handleAction(player, payload);
                  }
               });
            }
         });
         CommandRegistrationCallback.EVENT
            .register(
               (CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("trade").executes(ctx -> {
                        ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("§cUso: /trade <jugador> o /trade cancelar"));
                        return 0;
                     })).then(Commands.literal("cancelar").executes(ctx -> handleCancelCommand(((CommandSourceStack)ctx.getSource()).getPlayerOrException()))))
                     .then(Commands.argument("jugador", EntityArgument.player()).executes(ctx -> {
                        ServerPlayer sender = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
                        if (!Feature.TRADEO.on()) {
                           ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("El tradeo está desactivado esta temporada."));
                           return 0;
                        } else {
                           return handleTradeCommand(sender, target);
                        }
                     }))
               )
            );
      }
   }

   public static void tick(MinecraftServer server) {
      for (TradeSession session : ACTIVE_SESSIONS) {
         if (!session.isValid()) {
            session.cancel(Component.literal("§c[Trade] Intercambio cancelado: los jugadores se alejaron más de 10 bloques o se cerró la ventana."));
         }
      }

      long now = System.currentTimeMillis();
      PENDING_REQUESTS.values().forEach(map -> map.entrySet().removeIf(entry -> now - (Long)entry.getValue() > 60000L));
      PENDING_REQUESTS.entrySet().removeIf(entry -> ((Map)entry.getValue()).isEmpty());
   }

   public static void onPlayerDisconnect(ServerPlayer player) {
      TradeSession session = getSession(player);
      if (session != null) {
         session.cancel(Component.literal("§c[Trade] Intercambio cancelado porque un jugador se desconectó."));
      }

      PENDING_REQUESTS.remove(player.getUUID());
      PENDING_REQUESTS.values().forEach(map -> map.remove(player.getUUID()));
   }

   public static void clear() {
      for (TradeSession session : ACTIVE_SESSIONS) {
         session.cancel(Component.literal("§c[Trade] Servidor reiniciándose: intercambio cancelado."));
      }

      ACTIVE_SESSIONS.clear();
      PENDING_REQUESTS.clear();
   }

   public static TradeSession getSession(ServerPlayer player) {
      for (TradeSession session : ACTIVE_SESSIONS) {
         if (session.player1.getUUID().equals(player.getUUID()) || session.player2.getUUID().equals(player.getUUID())) {
            return session;
         }
      }

      return null;
   }

   public static boolean isInTrade(ServerPlayer player) {
      return getSession(player) != null;
   }

   public static void removeSession(TradeSession session) {
      ACTIVE_SESSIONS.remove(session);
   }

   public static int handleCancelCommand(ServerPlayer sender) {
      if (!AuthManager.getInstance().isAuthenticated(sender)) {
         return 0;
      }

      TradeSession session = getSession(sender);
      if (session != null) {
         session.cancel(Component.literal("§c[Trade] Intercambio cancelado por " + sender.getScoreboardName() + "."));
         return 1;
      }

      boolean removed = false;
      if (PENDING_REQUESTS.remove(sender.getUUID()) != null) {
         removed = true;
      }

      for (Map<UUID, Long> map : PENDING_REQUESTS.values()) {
         if (map.remove(sender.getUUID()) != null) {
            removed = true;
         }
      }

      if (removed) {
         sender.sendSystemMessage(Component.literal("§a[Trade] Solicitudes de intercambio canceladas."));
      } else {
         sender.sendSystemMessage(Component.literal("§c[Trade] No tenés ningún intercambio ni solicitud activa."));
      }

      return 1;
   }

   public static int handleTradeCommand(ServerPlayer sender, ServerPlayer target) {
      if (!AuthManager.getInstance().isAuthenticated(sender) || !AuthManager.getInstance().isAuthenticated(target)) {
         sender.sendSystemMessage(Component.literal("§c[Trade] Ambos jugadores deben estar autenticados para tradear."));
         return 0;
      }

      if (sender.getUUID().equals(target.getUUID())) {
         sender.sendSystemMessage(Component.literal("§c[Trade] No podés intercambiar con vos mismo."));
         return 0;
      }

      if (!sender.isAlive() || sender.isSpectator()) {
         sender.sendSystemMessage(Component.literal("§c[Trade] No podés tradear en tu estado actual."));
         return 0;
      }

      if (!target.isAlive() || target.isSpectator()) {
         sender.sendSystemMessage(Component.literal("§c[Trade] El jugador objetivo no está disponible."));
         return 0;
      }

      if (sender.level() != target.level()) {
         sender.sendSystemMessage(Component.literal("§c[Trade] El jugador está en otra dimensión."));
         return 0;
      }

      if (sender.distanceToSqr(target) > 100.0) {
         sender.sendSystemMessage(Component.literal("§c[Trade] El jugador está demasiado lejos (máximo 10 bloques)."));
         return 0;
      }

      if (isInTrade(sender)) {
         sender.sendSystemMessage(Component.literal("§c[Trade] Ya estás en un intercambio activo."));
         return 0;
      }

      if (isInTrade(target)) {
         sender.sendSystemMessage(Component.literal("§c[Trade] Ese jugador ya está ocupado en otro intercambio."));
         return 0;
      }

      Map<UUID, Long> targetRequests = (Map<UUID, Long>)PENDING_REQUESTS.get(target.getUUID());
      Long reqTime = targetRequests != null ? (Long)targetRequests.get(sender.getUUID()) : null;
      if (reqTime != null) {
         targetRequests.remove(sender.getUUID());
         Map<UUID, Long> senderRequests = (Map<UUID, Long>)PENDING_REQUESTS.get(sender.getUUID());
         if (senderRequests != null) {
            senderRequests.remove(target.getUUID());
         }

         if (System.currentTimeMillis() - reqTime <= 60000L) {
            startTrade(sender, target);
            return 1;
         }
      }

      ((Map)PENDING_REQUESTS.computeIfAbsent(sender.getUUID(), k -> new ConcurrentHashMap())).put(target.getUUID(), System.currentTimeMillis());
      sender.sendSystemMessage(
         Component.literal("§a[Trade] Solicitud enviada a §e" + target.getScoreboardName() + "§a (válida por 60s estando a 10 bloques o menos).")
      );
      MutableComponent inviteMsg = Component.literal("§6[Trade] §e" + sender.getScoreboardName() + " §7quiere tradear con vos. ")
         .append(
            Component.literal("§a§l[CLIC PARA ACEPTAR]")
               .withStyle(
                  style -> style.withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/trade " + sender.getScoreboardName()))
                     .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("§7Clic para aceptar el intercambio con " + sender.getScoreboardName())))
               )
         );
      target.sendSystemMessage(inviteMsg);
      target.level().playSound(null, target.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
      return 1;
   }

   public static void startTrade(ServerPlayer p1, ServerPlayer p2) {
      if (p1.isAlive() && p2.isAlive() && !p1.isSpectator() && !p2.isSpectator() && !p1.hasDisconnected() && !p2.hasDisconnected()) {
         if (!(p1.distanceToSqr(p2) > 100.0) && p1.level() == p2.level()) {
            TradeSession session = new TradeSession(p1, p2);
            ACTIVE_SESSIONS.add(session);
            p1.openMenu(new SimpleMenuProvider((id, inv, p) -> new TradeMenu(id, inv, session, true), Component.literal("Trade con " + p2.getScoreboardName())));
            p2.openMenu(
               new SimpleMenuProvider((id, inv, p) -> new TradeMenu(id, inv, session, false), Component.literal("Trade con " + p1.getScoreboardName()))
            );
            p1.sendSystemMessage(Component.literal("§a[Trade] ¡Intercambio iniciado con §e" + p2.getScoreboardName() + "§a!"));
            p2.sendSystemMessage(Component.literal("§a[Trade] ¡Intercambio iniciado con §e" + p1.getScoreboardName() + "§a!"));
            session.sync();
         } else {
            p1.sendSystemMessage(Component.literal("§c[Trade] No se pudo iniciar el trade: distancia mayor a 10 bloques."));
            p2.sendSystemMessage(Component.literal("§c[Trade] No se pudo iniciar el trade: distancia mayor a 10 bloques."));
         }
      }
   }

   public static void handleAction(ServerPlayer player, TradeActionPayload payload) {
      TradeSession session = getSession(player);
      if (session != null && !session.isFinished() && !session.isCancelled()) {
         if (player.containerMenu instanceof TradeMenu menu && menu.containerId == payload.containerId()) {
            switch (payload.action()) {
               case "confirm":
                  session.confirm(player);
                  break;
               case "unconfirm":
                  session.unconfirm(player);
                  break;
               case "set_chips":
                  session.setChips(player, payload.red(), payload.green(), payload.blue());
                  break;
               case "cancel":
                  session.cancel(Component.literal("§c[Trade] Intercambio cancelado por " + player.getScoreboardName() + "."));
            }
         }
      }
   }

   public static BigInteger getAvailableCajeroValue(ServerPlayer player) {
      PlayerState state = Hombrosafio.instance().getPlayerState(player);
      if (state == null) {
         return BigInteger.ZERO;
      }

      SafeFunds funds = SafeFunds.ofRaw(state.safeRed, state.safeGreen, state.safeBlue);
      long reserved = 0L;

      try {
         if (player.level().getServer() != null) {
            reserved = AdminAuctions.reserved(player.level().getServer(), player.getUUID());
         }
      } catch (Throwable var6) {
      }

      return funds.value().subtract(BigInteger.valueOf(reserved)).max(BigInteger.ZERO);
   }
}
