package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import com.alvaro842.remake.server.RiftEvent;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;

public final class RouletteManager {
   private static RoulettePayload state = RoulettePayload.NONE;
   private static long sequence;
   static long startedNanos;
   private static int lastSentElapsed;
   private static CommandSourceStack owner;
   private static RouletteDifficultyChange pendingChange;
   private static RouletteRevilMoment pendingMoment;
   private static Component pendingNotice;
   private static boolean pendingSkySuppressed;
   private static String pendingBiome = "minecraft:plains";
   private static int pendingBiomeTicks = 3600;
   private static int pendingExodusTicks = 3600;
   private static int pendingVoteDeaths = 1;
   private static int pendingVoteSeconds = 60;
   private static int pendingRefugeTicks = 6000;

   public static void register() {
      RouletteDifficultyChanges.register();
      RoulettePreview.register();
      RouletteRevilMoments.register();
      RouletteNotices.register();
      RedDisasters.register();
      RedDeathVote.register();
      RedRouletteAccess.register();
      MeteorShower.register();
      TornadoEvent.register();
      PayloadTypeRegistry.playS2C().register(RoulettePayload.TYPE, RoulettePayload.CODEC);
      PayloadTypeRegistry.playS2C().register(RevilMomentPayload.TYPE, RevilMomentPayload.CODEC);
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, access, environment) -> {
               LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("ruleta")
                  .requires(ar.hombrosafio.compat.P.hasPermission(Commands.LEVEL_GAMEMASTERS));

               for (RouletteColor color : RouletteColor.values()) {
                  LiteralArgumentBuilder<CommandSourceStack> branch = Commands.literal(color.command);
                  if (color == RouletteColor.YELLOW) {
                     for (RouletteDifficultyChange change : RouletteDifficultyChange.values()) {
                        LiteralArgumentBuilder<CommandSourceStack> option = Commands.literal(change.id);
                        if (change == RouletteDifficultyChange.TEXT) {
                           option.then(
                              Commands.argument("texto", StringArgumentType.greedyString())
                                 .executes(
                                    c -> start(
                                       (CommandSourceStack)c.getSource(), color, StringArgumentType.getString(c, "texto"), Optional.empty(), Optional.empty()
                                    )
                                 )
                           );
                        } else {
                           option.executes(c -> start((CommandSourceStack)c.getSource(), color, change.announcement, Optional.of(change), Optional.empty()));
                        }

                        branch.then(option);
                     }

                     branch.then(Commands.literal("quitar").then(Commands.argument("cambio", StringArgumentType.word()).suggests((c, b) -> {
                        for (RouletteDifficultyChange change : RouletteDifficultyChange.values()) {
                           if (change != RouletteDifficultyChange.TEXT && RouletteDifficultyChanges.isActive(change)) {
                              b.suggest(change.id);
                           }
                        }

                        return b.buildFuture();
                     }).executes(c -> removeYellow((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "cambio")))));
                  } else if (color != RouletteColor.RED) {
                     branch.then(
                        Commands.argument("texto", StringArgumentType.greedyString())
                           .executes(
                              c -> start((CommandSourceStack)c.getSource(), color, StringArgumentType.getString(c, "texto"), Optional.empty(), Optional.empty())
                           )
                     );
                  } else {
                     branch.then(finishBranch("finalizar"));

                     for (RouletteRevilMoment moment : RouletteRevilMoment.values()) {
                        branch.then(momentBranch(moment));
                     }

                     branch.then(
                        Commands.literal("texto")
                           .then(
                              Commands.argument("texto", StringArgumentType.greedyString())
                                 .executes(
                                    c -> start(
                                       (CommandSourceStack)c.getSource(), color, StringArgumentType.getString(c, "texto"), Optional.empty(), Optional.empty()
                                    )
                                 )
                           )
                     );
                     root.then(redBranch("roja"));
                  }

                  root.then(branch);
               }

               root.then(Commands.literal("romper").executes(c -> {
                  if (!active() && !RouletteBreak.active()) {
                     RouletteBreak.start(((CommandSourceStack)c.getSource()).getServer());
                     return reply((CommandSourceStack)c.getSource(), "Ruleta rota iniciada.");
                  } else {
                     return fail((CommandSourceStack)c.getSource(), "Ya hay una ruleta activa. Usá /ruleta cancelar antes de iniciar otra.");
                  }
               }));
               root.then(Commands.literal("cancelar").executes(c -> {
                  if (RouletteBreak.active()) {
                     RouletteBreak.cancel(((CommandSourceStack)c.getSource()).getServer());
                     return reply((CommandSourceStack)c.getSource(), "Ruleta rota cancelada.");
                  }

                  if (!active()) {
                     return fail((CommandSourceStack)c.getSource(), "No hay ninguna ruleta activa.");
                  }

                  boolean red = state.chosen() == RouletteColor.RED && pendingNotice == null;
                  clear();
                  if (red && !RouletteRevilMoments.anyActive()) {
                     RedRouletteAccess.finish(((CommandSourceStack)c.getSource()).getServer());
                  }

                  broadcast(((CommandSourceStack)c.getSource()).getServer());
                  broadcastRevil(((CommandSourceStack)c.getSource()).getServer(), false);
                  return 1;
               }));
               root.then(finishBranch("finalizar"));
               root.then(RoulettePreview.command());
               dispatcher.register(root);
            }
         );
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> sync(handler.player));
      ServerTickEvents.END_SERVER_TICK.register(RouletteManager::tick);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> clear());
   }

   public static boolean active() {
      return state.active();
   }

   public static boolean redSpinPending() {
      return active() && state.chosen() == RouletteColor.RED && pendingNotice == null;
   }

   static boolean pendingClosesDimensions() {
      return active() && (pendingMoment == RouletteRevilMoment.NUCLEAR_BOMBS || pendingMoment == RouletteRevilMoment.ACID_RAIN);
   }

   public static RoulettePayload snapshot() {
      if (!active()) {
         return state;
      }

      int elapsed = (int)Math.min(277L, Math.max(state.elapsed(), (System.nanoTime() - startedNanos) / 50000000L));
      return new RoulettePayload(state.sequence(), elapsed, state.color(), state.message());
   }

   public static int start(CommandSourceStack source, RouletteColor color, String text) {
      return start(source, color, text, Optional.empty());
   }

   private static int start(CommandSourceStack source, RouletteColor color, String text, Optional<RouletteDifficultyChange> change) {
      return start(source, color, text, change, Optional.empty());
   }

   private static int start(
      CommandSourceStack source, RouletteColor color, String text, Optional<RouletteDifficultyChange> change, Optional<RouletteRevilMoment> moment
   ) {
      if (moment.orElse(null) == RouletteRevilMoment.REFUGE && !RefugeEvent.ready()) {
         return fail(source, "Primero creá el refugio con /micosafio admin refugio crear y esperá a que termine la construcción.");
      }

      if (moment.orElse(null) != RouletteRevilMoment.REFUGE
         || RefugeEvent.remaining() <= 0 && !RefugeEvent.sealed() && !RouletteRevilMoments.isActive(RouletteRevilMoment.REFUGE)) {
         if (moment.isPresent()
            && (RedDisasters.owns((RouletteRevilMoment)moment.get()) || moment.get() == RouletteRevilMoment.DEATH_VOTE)
            && RouletteRevilMoments.isActive((RouletteRevilMoment)moment.get())) {
            return fail(source, "Ese cambio rojo ya está activo.");
         }

         if (active() || RouletteBreak.active()) {
            return fail(source, "Ya hay una ruleta activa. Usá /ruleta cancelar antes de iniciar otra.");
         }

         if (!text.isBlank() && text.length() <= 240 && !text.chars().anyMatch(Character::isISOControl)) {
            startedNanos = System.nanoTime();
            lastSentElapsed = 0;
            state = new RoulettePayload(++sequence, 0, color.ordinal(), text.strip());
            if (color == RouletteColor.RED) {
               RedRouletteAccess.beginQuiet(source.getServer());
            }

            owner = source;
            pendingChange = (RouletteDifficultyChange)change.orElse(null);
            pendingMoment = (RouletteRevilMoment)moment.orElse(null);
            pendingSkySuppressed = false;
            broadcast(source.getServer());
            return reply(source, "Ruleta " + color.command + " iniciada.");
         } else {
            return fail(source, "El anuncio debe tener entre 1 y 240 caracteres, sin saltos de línea.");
         }
      } else {
         return fail(source, "El evento del refugio ya está activo. Finalizalo con /ruleta rojo finalizar refugio antes de repetirlo.");
      }
   }

   public static String startNotice(MinecraftServer server, RouletteColor color, String title, String description) {
      if (!active() && !RouletteBreak.active()) {
         startedNanos = System.nanoTime();
         lastSentElapsed = 0;
         state = new RoulettePayload(++sequence, 0, color.ordinal(), title.strip());
         owner = null;
         pendingChange = null;
         pendingMoment = null;
         pendingSkySuppressed = false;
         pendingNotice = RouletteAnnouncement.notice(color, title, description);
         broadcast(server);
         return null;
      } else {
         return "Ya hay una ruleta girando. Esperá a que termine o usá /ruleta cancelar.";
      }
   }

   private static int removeYellow(CommandSourceStack source, String id) {
      RouletteDifficultyChange change = null;

      for (RouletteDifficultyChange c : RouletteDifficultyChange.values()) {
         if (c != RouletteDifficultyChange.TEXT && c.id.equals(id)) {
            change = c;
         }
      }

      if (change == null) {
         return fail(source, "No existe el cambio " + id + ".");
      }

      if (!RouletteDifficultyChanges.deactivate(source.getServer(), change)) {
         return fail(source, "El cambio " + id + " no está activo.");
      }

      source.getServer()
         .getPlayerList()
         .broadcastSystemMessage(
            RouletteAnnouncement.notice(
               RouletteColor.YELLOW, "Cambio de Dificultad Quitado", "Se quitó un cambio de la ruleta amarilla: " + change.announcement + "."
            ),
            false
         );
      return reply(source, "Cambio " + id + " desactivado.");
   }

   private static int fail(CommandSourceStack source, String text) {
      source.sendFailure(Component.literal(text));
      return 0;
   }

   static void tick(MinecraftServer server) {
      tick(server, System.nanoTime());
   }

   static void tick(MinecraftServer server, long nowNanos) {
      if (active()) {
         int elapsed = (int)Math.min(278L, Math.max(state.elapsed(), (nowNanos - startedNanos) / 50000000L));
         if (elapsed >= 278) {
            RoulettePayload finished = state;
            boolean red = finished.chosen() == RouletteColor.RED;
            CommandSourceStack source = owner;
            RouletteDifficultyChange change = pendingChange;
            RouletteRevilMoment moment = pendingMoment;
            boolean showSky = !pendingSkySuppressed;
            int refugeTicks = pendingRefugeTicks;
            String biome = pendingBiome;
            int biomeTicks = pendingBiomeTicks;
            int exodusTicks = pendingExodusTicks;
            int voteDeaths = pendingVoteDeaths;
            int voteSeconds = pendingVoteSeconds;
            Component notice = pendingNotice;
            clear();
            broadcast(server);
            if (notice != null) {
               server.getPlayerList().broadcastSystemMessage(notice, false);
            } else {
               if (moment == RouletteRevilMoment.TARGET_BIOME) {
                  RedDisasters.configureBiome(biome, biomeTicks);
               }

               if (moment != null && RedDisasters.exodus(moment)) {
                  RedDisasters.configureExodus(moment, exodusTicks);
               }

               if (moment == RouletteRevilMoment.DEATH_VOTE) {
                  RedDeathVote.configure(voteDeaths, voteSeconds);
               }

               String description = moment == RouletteRevilMoment.DEATH_VOTE
                  ? "El Momento Micosafío exige votar por otra persona en "
                     + voteSeconds
                     + " segundos. Los "
                     + voteDeaths
                     + " jugadores más votados morirán instantáneamente, incluso con tótem. Confirmá un único voto desde la lista; no podés votarte a vos mismo. Los empates en el último puesto se resuelven por sorteo. Si cerrás el menú sin votar, volverá a abrirse."
                  : (
                     moment == RouletteRevilMoment.TARGET_BIOME
                        ? RedDisasters.biomeDescription()
                        : (
                           change != null && change != RouletteDifficultyChange.TEXT
                              ? change.description
                              : (
                                 moment == RouletteRevilMoment.REFUGE
                                    ? (
                                       refugeTicks == 6000
                                          ? moment.description
                                          : "El Momento Micosafío desató una catástrofe en todo el mundo: ¡tenemos que ir al refugio en "
                                             + (refugeTicks % 1200 == 0 ? refugeTicks / 1200 + " minutos" : refugeTicks / 20 + " segundos")
                                             + " o morirán, incluso con tótem! Sigan las coordenadas de la barra."
                                    )
                                    : (
                                       moment != null && RedDisasters.exodus(moment)
                                          ? RedDisasters.exodusDescription(moment, exodusTicks)
                                          : (moment != null ? moment.description : finished.message())
                                    )
                              )
                        )
                  );
               MutableComponent announcement = RouletteAnnouncement.message(finished.chosen(), description);

               for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                  player.sendSystemMessage(announcement);
               }

               if (red) {
                  RedRouletteAccess.begin(server);
               }

               if (finished.chosen() == RouletteColor.YELLOW && change != null && change != RouletteDifficultyChange.TEXT) {
                  RouletteDifficultyChanges.activate(server, change);
               }

               if (red && moment != null) {
                  RouletteRevilMoments.activate(server, moment, refugeTicks);
               }

               if (red && showSky) {
                  RiftEvent.start(server, false);
               }

               if (red) {
                  broadcastRevil(server, true);
               }
            }
         } else {
            state = new RoulettePayload(state.sequence(), elapsed, state.color(), state.message());
            if (elapsed - lastSentElapsed >= 10 || lastSentElapsed < 218 && elapsed >= 218) {
               lastSentElapsed = elapsed;
               broadcast(server);
            }
         }
      }
   }

   private static LiteralArgumentBuilder<CommandSourceStack> finishBranch(String name) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(name)
               .executes(c -> finishChanges((CommandSourceStack)c.getSource())))
            .then(Commands.literal("cielo").executes(c -> {
               if (active() && state.chosen() == RouletteColor.RED) {
                  pendingSkySuppressed = true;
               }

               RiftEvent.stop(((CommandSourceStack)c.getSource()).getServer());
               return reply((CommandSourceStack)c.getSource(), "El cielo rojo se está cerrando. Los cambios activos continúan.");
            })))
         .then(
            Commands.argument("cambio", StringArgumentType.word())
               .suggests((c, b) -> {
                  for (RouletteRevilMoment moment : RouletteRevilMoment.values()) {
                     if (RouletteRevilMoments.isActive(moment)) {
                        b.suggest(moment.id);
                     }
                  }

                  return b.buildFuture();
               })
               .executes(
                  c -> !RouletteRevilMoments.finish(((CommandSourceStack)c.getSource()).getServer(), StringArgumentType.getString(c, "cambio"))
                     ? fail((CommandSourceStack)c.getSource(), "Ese Momento ReviiL no está activo.")
                     : reply((CommandSourceStack)c.getSource(), "Cambio desactivado. El cielo conserva su estado actual.")
               )
         );
   }

   private static int finishChanges(CommandSourceStack source) {
      if (active() && state.chosen() == RouletteColor.RED) {
         clear();
         broadcast(source.getServer());
      }

      broadcastRevil(source.getServer(), false);
      int count = RouletteRevilMoments.finishAll(source.getServer());
      RedRouletteAccess.finish(source.getServer());
      return reply(source, "Cambios rojos desactivados: " + count + ". Para cerrar el cielo usá /ruleta rojo finalizar cielo.");
   }

   private static int reply(CommandSourceStack source, String text) {
      if (source.getEntity() instanceof ServerPlayer player) {
         P.sendOverlayMessage(player, Component.literal(text));
      } else {
         source.sendSuccess(() -> Component.literal(text), false);
      }

      return 1;
   }

   private static void broadcast(MinecraftServer server) {
      server.getPlayerList().getPlayers().forEach(RouletteManager::sync);
   }

   private static void sync(ServerPlayer player) {
      if (ServerPlayNetworking.canSend(player, RoulettePayload.TYPE)) {
         ServerPlayNetworking.send(player, snapshot());
      }
   }

   private static void broadcastRevil(MinecraftServer server, boolean active) {
      RevilMomentPayload payload = new RevilMomentPayload(active);

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (ServerPlayNetworking.canSend(p, RevilMomentPayload.TYPE)) {
            ServerPlayNetworking.send(p, payload);
         }
      }
   }

   private static LiteralArgumentBuilder<CommandSourceStack> redBranch(String name) {
      LiteralArgumentBuilder<CommandSourceStack> branch = Commands.literal(name);
      branch.then(finishBranch("finalizar"));

      for (RouletteRevilMoment moment : RouletteRevilMoment.values()) {
         branch.then(momentBranch(moment));
      }

      branch.then(
         Commands.literal("texto")
            .then(
               Commands.argument("texto", StringArgumentType.greedyString())
                  .executes(
                     c -> start(
                        (CommandSourceStack)c.getSource(), RouletteColor.RED, StringArgumentType.getString(c, "texto"), Optional.empty(), Optional.empty()
                     )
                  )
            )
      );
      return branch;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> momentBranch(RouletteRevilMoment moment) {
      if (moment == RouletteRevilMoment.DEATH_VOTE) {
         return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(moment.id)
            .then(
               ((RequiredArgumentBuilder)Commands.argument("muertes", IntegerArgumentType.integer(1, 100))
                     .executes(c -> startVote((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "muertes"), 60)))
                  .then(
                     Commands.argument("segundos", IntegerArgumentType.integer(10, 7200))
                        .executes(
                           c -> startVote(
                              (CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "muertes"), IntegerArgumentType.getInteger(c, "segundos")
                           )
                        )
                  )
            );
      }

      if (moment == RouletteRevilMoment.TARGET_BIOME) {
         RequiredArgumentBuilder<CommandSourceStack, ResourceLocation> target = Commands.argument("bioma", ResourceLocationArgument.id()).suggests((c, b) -> {
            ((CommandSourceStack)c.getSource()).getServer().registryAccess().registryOrThrow(Registries.BIOME).keySet().forEach(id -> b.suggest(id.toString()));
            return b.buildFuture();
         });
         target.then(
            Commands.argument("segundos", IntegerArgumentType.integer(1, 7200))
               .executes(
                  c -> startBiome((CommandSourceStack)c.getSource(), ResourceLocationArgument.getId(c, "bioma"), IntegerArgumentType.getInteger(c, "segundos"))
               )
         );
         target.then(
            Commands.literal("minutos")
               .then(
                  Commands.argument("minutos", IntegerArgumentType.integer(1, 120))
                     .executes(
                        c -> startBiome(
                           (CommandSourceStack)c.getSource(), ResourceLocationArgument.getId(c, "bioma"), IntegerArgumentType.getInteger(c, "minutos") * 60
                        )
                     )
               )
         );
         return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal(moment.id)
               .executes(c -> fail((CommandSourceStack)c.getSource(), "Usá /ruleta rojo bioma <bioma> <segundos> o <bioma> minutos <minutos>.")))
            .then(target);
      }

      LiteralArgumentBuilder<CommandSourceStack> option = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(moment.id)
         .executes(
            c -> moment == RouletteRevilMoment.MOUNTAIN
               ? startExodus((CommandSourceStack)c.getSource(), moment, 5)
               : start((CommandSourceStack)c.getSource(), RouletteColor.RED, moment.announcement, Optional.empty(), Optional.of(moment))
         );
      if (RedDisasters.exodus(moment)) {
         option.then(
            Commands.argument("minutos", IntegerArgumentType.integer(1, 120))
               .executes(c -> startExodus((CommandSourceStack)c.getSource(), moment, IntegerArgumentType.getInteger(c, "minutos")))
         );
      }

      if (moment == RouletteRevilMoment.REFUGE) {
         option.then(
            Commands.argument("minutos", IntegerArgumentType.integer(1, 120))
               .executes(c -> startRefuge((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "minutos") * 60))
         );
         option.then(
            Commands.literal("segundos")
               .then(
                  Commands.argument("segundos", IntegerArgumentType.integer(1, 7200))
                     .executes(c -> startRefuge((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "segundos")))
               )
         );
      }

      return option;
   }

   private static int startVote(CommandSourceStack source, int deaths, int seconds) {
      long living = source.getServer().getPlayerList().getPlayers().stream().filter(RedDeathVote::eligible).count();
      if (living >= 2L && deaths < living) {
         int result = start(
            source,
            RouletteColor.RED,
            "Votación: morirán los " + deaths + " más votados · " + seconds + " segundos",
            Optional.empty(),
            Optional.of(RouletteRevilMoment.DEATH_VOTE)
         );
         if (result > 0) {
            pendingVoteDeaths = deaths;
            pendingVoteSeconds = seconds;
         }

         return result;
      } else {
         return fail(source, "La cantidad de muertes debe ser menor que la cantidad de participantes vivos (" + living + ").");
      }
   }

   private static int startExodus(CommandSourceStack source, RouletteRevilMoment moment, int minutes) {
      int result = start(source, RouletteColor.RED, RedDisasters.withMinutes(moment, moment.announcement, minutes), Optional.empty(), Optional.of(moment));
      if (result > 0) {
         pendingExodusTicks = minutes * 1200;
      }

      return result;
   }

   private static int startRefuge(CommandSourceStack source, int seconds) {
      int result = start(
         source, RouletteColor.RED, "¡Refugio: tenés " + seconds + " segundos para ponerte a salvo!", Optional.empty(), Optional.of(RouletteRevilMoment.REFUGE)
      );
      if (result > 0) {
         pendingRefugeTicks = seconds * 20;
      }

      return result;
   }

   private static int startBiome(CommandSourceStack source, ResourceLocation biome, int seconds) {
      Registry<Biome> registry = source.getServer().registryAccess().registryOrThrow(Registries.BIOME);
      if (!registry.containsKey(biome)) {
         return fail(source, "Ese bioma no existe: " + biome);
      }

      int result = start(
         source, RouletteColor.RED, "Llegá al bioma " + biome + " en " + seconds + " segundos", Optional.empty(), Optional.of(RouletteRevilMoment.TARGET_BIOME)
      );
      if (result > 0) {
         pendingBiome = biome.toString();
         pendingBiomeTicks = seconds * 20;
      }

      return result;
   }

   private static void clear() {
      state = RoulettePayload.NONE;
      owner = null;
      pendingNotice = null;
      pendingChange = null;
      pendingMoment = null;
      pendingSkySuppressed = false;
      pendingRefugeTicks = 6000;
      pendingBiome = "minecraft:plains";
      pendingBiomeTicks = 3600;
      pendingExodusTicks = 3600;
      pendingVoteDeaths = 1;
      pendingVoteSeconds = 60;
   }

   private RouletteManager() {
   }
}
