package ar.hombrosafio.simon;

import ar.hombrosafio.compat.P;
import net.minecraft.client.player.Input;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ChatMessage;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class SimonDice {
   public static final int LOSER_GLOW_TICKS = 2400;
   public static final int RED = 16722474;
   private static MinecraftServer server;
   private static boolean running;
   private static boolean paused;
   private static final Set<UUID> players = new LinkedHashSet();
   private static SimonDice.Order order;
   private static boolean simon;
   private static int ticks;
   private static int window;
   private static int round;
   private static final Set<UUID> did = new HashSet();
   private static final Map<UUID, Integer> dropsAtStart = new HashMap();
   private static final Map<UUID, Long> glowing = new HashMap();

   private SimonDice() {
   }

   public static void register() {
      PayloadTypeRegistry.playS2C().register(SimonGlowPayload.TYPE, SimonGlowPayload.CODEC);
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "simondice"
                                             )
                                             .requires(ar.hombrosafio.compat.P.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                                          .then(
                                             ((LiteralArgumentBuilder)Commands.literal("iniciar").executes(c -> start((CommandSourceStack)c.getSource(), -1)))
                                                .then(
                                                   Commands.argument("radio", IntegerArgumentType.integer(1, 10000))
                                                      .executes(c -> start((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "radio")))
                                                )
                                          ))
                                       .then(Commands.literal("pausar").executes(c -> pause((CommandSourceStack)c.getSource(), true))))
                                    .then(Commands.literal("reanudar").executes(c -> pause((CommandSourceStack)c.getSource(), false))))
                                 .then(Commands.literal("terminar").executes(c -> stop((CommandSourceStack)c.getSource()))))
                              .then(Commands.literal("estado").executes(c -> status((CommandSourceStack)c.getSource()))))
                           .then(
                              Commands.literal("agregar")
                                 .then(
                                    Commands.argument("jugador", EntityArgument.player())
                                       .executes(c -> add((CommandSourceStack)c.getSource(), EntityArgument.getPlayer(c, "jugador")))
                                 )
                           ))
                        .then(
                           Commands.literal("quitar")
                              .then(
                                 Commands.argument("jugador", EntityArgument.player())
                                    .executes(c -> remove((CommandSourceStack)c.getSource(), EntityArgument.getPlayer(c, "jugador")))
                              )
                        ))
                     .then(launch("orden", true)))
                  .then(launch("trampa", false))
            )
         );
      ServerTickEvents.END_SERVER_TICK.register(SimonDice::tick);
      PlayerBlockBreakEvents.AFTER.register((After)(level, player, pos, state, be) -> mark(player, SimonDice.Order.ROMPE));
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hit) -> {
         if (!level.isClientSide() && entity instanceof LivingEntity && !(entity instanceof Player)) {
            mark(player, SimonDice.Order.PEGA);
         }

         return InteractionResult.PASS;
      });
      ServerMessageEvents.CHAT_MESSAGE.register((ChatMessage)(message, sender, params) -> {
         if (message.signedContent().toLowerCase(Locale.ROOT).contains("hombro")) {
            mark(sender, SimonDice.Order.ESCRIBI);
         }
      });
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, s) -> sync(handler.player));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, s) -> players.remove(handler.player.getUUID()));
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> server = s);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         server = null;
         running = false;
         players.clear();
         glowing.clear();
         order = null;
      });
   }

   private static LiteralArgumentBuilder<CommandSourceStack> launch(String name, boolean says) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(name)
         .then(
            ((RequiredArgumentBuilder)Commands.argument("orden", StringArgumentType.word()).suggests((c, b) -> {
                  for (SimonDice.Order o : SimonDice.Order.values()) {
                     if (says || o.trapable) {
                        b.suggest(o.id());
                     }
                  }

                  return b.buildFuture();
               }).executes(c -> order((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "orden"), says, -1)))
               .then(
                  Commands.argument("segundos", IntegerArgumentType.integer(1, 120))
                     .executes(
                        c -> order(
                           (CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "orden"), says, IntegerArgumentType.getInteger(c, "segundos")
                        )
                     )
               )
         );
   }

   private static int start(CommandSourceStack source, int radius) {
      if (running) {
         source.sendFailure(Component.literal("Simón dice ya está en curso."));
         return 0;
      } else {
         ServerPlayer simonPlayer = source.getPlayer();
         List<ServerPlayer> candidates = source.getServer()
            .getPlayerList()
            .getPlayers()
            .stream()
            .filter(p -> p != simonPlayer && !p.isSpectator() && p.isAlive() && AuthManager.getInstance().isAuthenticated(p))
            .filter(p -> radius < 0 || simonPlayer == null || p.level() == simonPlayer.level() && p.distanceTo(simonPlayer) <= radius)
            .toList();
         if (candidates.size() < 2) {
            source.sendFailure(Component.literal("Hacen falta al menos 2 participantes."));
            return 0;
         } else {
            startWith(source.getServer(), candidates);
            source.sendSuccess(() -> Component.literal("Simón dice empieza con " + candidates.size() + " jugadores."), true);
            return 1;
         }
      }
   }

   public static void startWith(MinecraftServer s, List<ServerPlayer> participants) {
      server = s;
      running = true;
      paused = false;
      round = 0;
      order = null;
      players.clear();
      participants.forEach(px -> players.add(px.getUUID()));
      ticks = 0;
      broadcast(
         Component.literal("¡Empieza Simón dice! Hacé solo lo que diga «Simón dice». Quedan " + players.size() + ".")
            .withStyle(st -> st.withColor(15249482).withBold(true))
      );

      for (ServerPlayer p : participants()) {
         title(
            p,
            Component.literal("¡Simón dice!").withStyle(st -> st.withColor(15249482).withBold(true)),
            Component.literal("Hacé solo lo que diga Simón"),
            10,
            50,
            10
         );
      }
   }

   private static int pause(CommandSourceStack source, boolean value) {
      if (!running) {
         source.sendFailure(Component.literal("No hay Simón dice en curso."));
         return 0;
      } else {
         paused = value;
         source.sendSuccess(() -> Component.literal(value ? "Simón dice en pausa." : "Simón dice sigue."), true);
         return 1;
      }
   }

   private static int stop(CommandSourceStack source) {
      if (!running) {
         source.sendFailure(Component.literal("No hay Simón dice en curso."));
         return 0;
      } else {
         running = false;
         players.clear();
         order = null;
         broadcast(Component.literal("Simón dice terminó.").withStyle(st -> st.withColor(15249482)));
         return 1;
      }
   }

   private static int status(CommandSourceStack source) {
      if (!running) {
         source.sendSuccess(() -> Component.literal("No hay Simón dice en curso."), false);
         return 1;
      } else {
         List<String> names = participants().stream().map(p -> p.getName().getString()).toList();
         source.sendSuccess(
            () -> Component.literal("Ronda " + round + (paused ? " (en pausa)" : "") + " · quedan " + names.size() + ": " + String.join(", ", names)), false
         );
         return 1;
      }
   }

   private static int add(CommandSourceStack source, ServerPlayer player) {
      if (!running) {
         source.sendFailure(Component.literal("No hay Simón dice en curso."));
         return 0;
      } else {
         players.add(player.getUUID());
         source.sendSuccess(() -> Component.literal(player.getName().getString() + " entra a Simón dice."), true);
         return 1;
      }
   }

   private static int remove(CommandSourceStack source, ServerPlayer player) {
      if (!players.remove(player.getUUID())) {
         source.sendFailure(Component.literal("No está jugando."));
         return 0;
      } else {
         source.sendSuccess(() -> Component.literal(player.getName().getString() + " sale de Simón dice."), true);
         checkWinner();
         return 1;
      }
   }

   private static int order(CommandSourceStack source, String id, boolean says, int seconds) {
      if (!running) {
         source.sendFailure(Component.literal("Primero empezá Simón dice con /simondice iniciar."));
         return 0;
      }

      if (paused) {
         source.sendFailure(Component.literal("Simón dice está en pausa."));
         return 0;
      }

      if (order != null) {
         source.sendFailure(Component.literal("Esperá a que termine la orden actual."));
         return 0;
      }

      for (SimonDice.Order o : SimonDice.Order.values()) {
         if (o.id().equals(id)) {
            if (!says && !o.trapable) {
               source.sendFailure(Component.literal("Esa orden no se puede usar como trampa."));
               return 0;
            }

            beginRound(o, says, seconds < 0 ? o.seconds : seconds);
            source.sendSuccess(() -> Component.literal((says ? "Simón dice: " : "Trampa: ") + o.text), false);
            return 1;
         }
      }

      source.sendFailure(Component.literal("No existe esa orden."));
      return 0;
   }

   public static boolean running() {
      return running;
   }

   public static Set<UUID> playing() {
      return Set.copyOf(players);
   }

   public static SimonDice.Order order() {
      return order;
   }

   public static boolean simonSays() {
      return simon;
   }

   private static void tick(MinecraftServer s) {
      server = s;
      expireGlow();
      if (running && !paused) {
         players.removeIf(id -> s.getPlayerList().getPlayer(id) == null);
         if (order != null) {
            for (ServerPlayer p : participants()) {
               watch(p);
            }

            int left = window - ticks++;
            if (left % 20 == 0 && left > 0) {
               for (ServerPlayer p : participants()) {
                  P.sendOverlayMessage(p, Component.literal(orderLine() + "  ⏳ " + left / 20).withStyle(st -> st.withColor(16777215)));
               }
            }

            if (ticks >= window) {
               endRound();
            }
         }
      }
   }

   public static void beginRound(SimonDice.Order o, boolean says, int seconds) {
      round++;
      order = o;
      simon = says;
      window = seconds * 20;
      ticks = 0;
      did.clear();
      dropsAtStart.clear();

      for (ServerPlayer p : participants()) {
         dropsAtStart.put(p.getUUID(), p.getStats().getValue(Stats.CUSTOM.get(Stats.DROP)));
         p.sendSystemMessage(Component.literal("▶ " + orderLine()).withStyle(st -> st.withColor(16777215)));
         P.sendOverlayMessage(p, Component.literal(orderLine() + "  ⏳ " + window / 20).withStyle(st -> st.withColor(16777215)));
         p.level().playSound(null, p.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0F, 1.2F);
      }
   }

   private static void watch(ServerPlayer p) {
      Input input = p.getLastClientInput();

      boolean action = switch (order) {
         case AGACHATE -> input.shift() || p.isShiftKeyDown();
         case SALTA -> input.jump() && !p.isInWater();
         case CORRE -> input.sprint() && input.forward() || p.isSprinting();
         case TIRA -> p.getStats().getValue(Stats.CUSTOM.get(Stats.DROP)) > dropsAtStart.getOrDefault(p.getUUID(), 0);
         default -> false;
         case QUIETO -> input.forward() || input.backward() || input.left() || input.right() || input.jump();
      };
      if (action) {
         did.add(p.getUUID());
      }
   }

   private static void mark(Player player, SimonDice.Order which) {
      if (running && !paused && order == which && players.contains(player.getUUID())) {
         did.add(player.getUUID());
      }
   }

   static boolean inState(ServerPlayer p, SimonDice.Order o) {
      BlockState below = p.level().getBlockState(p.getOnPos());

      return switch (o) {
         case ARRIBA -> p.getXRot() <= -50.0F;
         case ABAJO -> p.getXRot() >= 50.0F;
         case NORTE -> Direction.fromYRot(p.getYRot()) == Direction.NORTH;
         case MANO_VACIA -> p.getMainHandItem().isEmpty();
         case TIERRA -> below.is(BlockTags.DIRT) || below.is(BlockTags.GRASS_BLOCKS) || below.is(Blocks.DIRT_PATH) || below.is(Blocks.FARMLAND);
         case PIEDRA -> below.is(BlockTags.BASE_STONE_OVERWORLD) || below.is(BlockTags.STONE_BRICKS);
         case MADERA -> below.is(BlockTags.PLANKS) || below.is(BlockTags.LOGS) || below.is(BlockTags.WOODEN_SLABS) || below.is(BlockTags.WOODEN_STAIRS);
         case ARENA -> below.is(BlockTags.SAND);
         case AGUA -> p.isInWater() || p.level().getFluidState(p.blockPosition()).is(FluidTags.WATER);
         case CIELO -> p.level().canSeeSky(p.blockPosition().above((int)Math.ceil(p.getBbHeight())));
         case TECHO -> !p.level().canSeeSky(p.blockPosition().above((int)Math.ceil(p.getBbHeight())));
         default -> false;
      };
   }

   private static boolean failed(ServerPlayer p) {
      boolean done = order.kind == SimonDice.Kind.STATE ? inState(p, order) : did.contains(p.getUUID());
      return order.kind == SimonDice.Kind.STILL ? did.contains(p.getUUID()) : simon != done;
   }

   public static void endRound() {
      List<ServerPlayer> all = participants();
      List<ServerPlayer> losers = all.stream().filter(SimonDice::failed).toList();
      String reason = simon ? (order.kind == SimonDice.Kind.STILL ? "se movió" : "no hizo: " + order.text) : "cayó en la trampa: " + order.text;
      order = null;
      ticks = 0;
      if (!losers.isEmpty() && losers.size() == all.size()) {
         broadcast(Component.literal("¡Nadie cumplió! Esta ronda no pierde nadie.").withStyle(st -> st.withColor(15249482)));
      } else {
         for (ServerPlayer p : losers) {
            lose(p, reason);
         }

         if (losers.isEmpty()) {
            for (ServerPlayer p : all) {
               P.sendOverlayMessage(p, Component.literal("✔ Bien").withStyle(st -> st.withColor(5824323).withBold(true)));
            }
         }

         checkWinner();
      }
   }

   private static void lose(ServerPlayer p, String reason) {
      players.remove(p.getUUID());
      p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 2400, 0, false, false, true));
      glowing.put(p.getUUID(), server.overworld().getGameTime() + 2400L);
      syncAll();
      title(p, Component.literal("¡Perdiste!").withStyle(st -> st.withColor(16722474).withBold(true)), Component.literal(capitalize(reason)), 5, 50, 15);
      p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.5F, 0.8F);
      broadcast(
         Component.literal("✘ " + p.getName().getString() + " perdió (" + reason + "). Quedan " + players.size() + ".").withStyle(st -> st.withColor(16722474))
      );
   }

   private static void checkWinner() {
      if (running && players.size() <= 1) {
         running = false;
         order = null;
         ServerPlayer winner = (ServerPlayer)participants().stream().findFirst().orElse(null);
         players.clear();
         if (winner == null) {
            broadcast(Component.literal("Simón dice terminó sin ganador."));
         } else {
            String name = winner.getName().getString();
            broadcast(Component.literal("★ ¡" + name + " ganó Simón dice! ★").withStyle(st -> st.withColor(15249482).withBold(true)));

            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               title(p, Component.literal(name).withStyle(st -> st.withColor(15249482).withBold(true)), Component.literal("¡ganó Simón dice!"), 10, 70, 20);
            }

            winner.level().playSound(null, winner.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 2.0F, 1.0F);
         }
      }
   }

   public static boolean glowingRed(UUID id) {
      return glowing.containsKey(id);
   }

   private static void expireGlow() {
      if (server != null && !glowing.isEmpty()) {
         long now = server.overworld().getGameTime();
         if (glowing.values().removeIf(end -> end <= now)) {
            syncAll();
         }
      }
   }

   private static void syncAll() {
      if (server != null) {
         server.getPlayerList().getPlayers().forEach(SimonDice::sync);
      }
   }

   private static void sync(ServerPlayer p) {
      if (ServerPlayNetworking.canSend(p, SimonGlowPayload.TYPE)) {
         ServerPlayNetworking.send(p, new SimonGlowPayload(new ArrayList(glowing.keySet())));
      }
   }

   private static List<ServerPlayer> participants() {
      if (server == null) {
         return List.of();
      }

      ArrayList<ServerPlayer> out = new ArrayList();

      for (UUID id : players) {
         ServerPlayer p = server.getPlayerList().getPlayer(id);
         if (p != null) {
            out.add(p);
         }
      }

      return out;
   }

   private static void title(ServerPlayer p, Component big, Component small, int in, int stay, int out) {
      p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
      p.connection.send(new ClientboundSetSubtitleTextPacket(small));
      p.connection.send(new ClientboundSetTitleTextPacket(big));
   }

   private static void broadcast(Component message) {
      if (server != null) {
         server.getPlayerList().broadcastSystemMessage(message, false);
      }
   }

   private static String orderLine() {
      return order == null ? "" : (simon ? "Simón dice: " + order.text : capitalize(order.text));
   }

   private static String capitalize(String s) {
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }

   public enum Kind {
      ACTION,
      STATE,
      STILL;
   }

   public enum Order {
      AGACHATE("agachate", SimonDice.Kind.ACTION, 6, true),
      SALTA("saltá", SimonDice.Kind.ACTION, 6, true),
      CORRE("corré", SimonDice.Kind.ACTION, 6, true),
      TIRA("tirá un ítem", SimonDice.Kind.ACTION, 7, true),
      ROMPE("rompé un bloque", SimonDice.Kind.ACTION, 9, true),
      PEGA("pegale a un mob", SimonDice.Kind.ACTION, 15, false),
      ESCRIBI("escribí «hombro» en el chat", SimonDice.Kind.ACTION, 8, true),
      QUIETO("quedate quieto", SimonDice.Kind.STILL, 6, false),
      ARRIBA("mirá para arriba", SimonDice.Kind.STATE, 4, true),
      ABAJO("mirá para abajo", SimonDice.Kind.STATE, 4, true),
      NORTE("mirá al norte", SimonDice.Kind.STATE, 6, true),
      MANO_VACIA("dejá la mano vacía", SimonDice.Kind.STATE, 6, true),
      TIERRA("parate sobre tierra o pasto", SimonDice.Kind.STATE, 15, false),
      PIEDRA("parate sobre piedra", SimonDice.Kind.STATE, 15, false),
      MADERA("parate sobre madera", SimonDice.Kind.STATE, 15, false),
      ARENA("parate sobre arena", SimonDice.Kind.STATE, 20, false),
      AGUA("metete al agua", SimonDice.Kind.STATE, 20, false),
      CIELO("ponete a cielo abierto", SimonDice.Kind.STATE, 12, false),
      TECHO("ponete bajo techo", SimonDice.Kind.STATE, 12, false);

      public final String text;
      public final SimonDice.Kind kind;
      public final int seconds;
      public final boolean trapable;

      Order(String text, SimonDice.Kind kind, int seconds, boolean trapable) {
         this.text = text;
         this.kind = kind;
         this.seconds = seconds;
         this.trapable = trapable;
      }

      public String id() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
