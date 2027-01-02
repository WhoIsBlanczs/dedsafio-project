package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.ColiseoGulag;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.storage.LevelResource;

public final class RouletteRevilMoments {
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Set<RouletteRevilMoment> ACTIVE = EnumSet.noneOf(RouletteRevilMoment.class);
   private static final Map<RouletteRevilMoment, Integer> TICKS_TO_EVENT = new EnumMap(RouletteRevilMoment.class);
   private static final Map<RouletteRevilMoment, Integer> GAS_WARMUPS = new EnumMap(RouletteRevilMoment.class);
   private static final Map<RouletteRevilMoment, ServerBossEvent> GAS_COUNTDOWNS = new EnumMap(RouletteRevilMoment.class);
   private static Path savePath;
   private static int gasPulseTicks;
   public static final int POSITION_SWAP_INTERVAL = 1200;
   public static final int GAS_WARMUP_TICKS = 3600;
   public static final ResourceKey<DamageType> TOXIC_GAS_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "revil_toxic_gas")
   );

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register(RouletteRevilMoments::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> save());
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> clearGasCountdowns());
      ServerTickEvents.END_SERVER_TICK.register(RouletteRevilMoments::tick);
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> GAS_COUNTDOWNS.values().forEach(bar -> bar.addPlayer(handler.player)));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> GAS_COUNTDOWNS.values().forEach(bar -> bar.removePlayer(handler.player)));
   }

   static void activate(MinecraftServer server, RouletteRevilMoment moment) {
      activate(server, moment, 6000);
   }

   static void activate(MinecraftServer server, RouletteRevilMoment moment, int refugeTicks) {
      if (ACTIVE.add(moment)) {
         if (RedDisasters.owns(moment) && !RedDisasters.activate(server, moment)) {
            ACTIVE.remove(moment);
            if (ACTIVE.isEmpty()) {
               RedRouletteAccess.finish(server);
            }

            save();
         } else if (moment == RouletteRevilMoment.DEATH_VOTE && !RedDeathVote.begin(server)) {
            ACTIVE.remove(moment);
            if (ACTIVE.isEmpty()) {
               RedRouletteAccess.finish(server);
            }

            save();
         } else {
            RedRouletteAccess.begin(server);
            if (moment == RouletteRevilMoment.REFUGE) {
               RefugeEvent.activate(server, refugeTicks);
            }

            initializeTimer(server, moment);
            if (isGas(moment)) {
               GAS_WARMUPS.put(moment, 3600);
               updateGasCountdown(server, moment);
            }

            save();
         }
      }
   }

   static boolean finish(MinecraftServer server, String id) {
      RouletteRevilMoment moment = RouletteRevilMoment.byId(id);
      if (moment != null && ACTIVE.remove(moment)) {
         if (moment == RouletteRevilMoment.REFUGE) {
            RefugeEvent.finish(server);
         }

         if (RedDisasters.owns(moment)) {
            RedDisasters.finish(server, moment);
         }

         if (moment == RouletteRevilMoment.DEATH_VOTE) {
            RedDeathVote.finish(server);
         }

         if (moment == RouletteRevilMoment.METEOR_SHOWER) {
            MeteorShower.clear(server);
         }

         if (moment == RouletteRevilMoment.GIANT_TORNADO) {
            TornadoEvent.clear(server);
         }

         TICKS_TO_EVENT.remove(moment);
         GAS_WARMUPS.remove(moment);
         removeGasCountdown(moment);
         save();
         if (ACTIVE.isEmpty() && !RouletteManager.redSpinPending()) {
            RedRouletteAccess.finish(server);
         }

         server.sendSystemMessage(Component.literal("Momento ReviiL finalizado: " + moment.announcement));
         return true;
      } else {
         return false;
      }
   }

   static int finishAll(MinecraftServer server) {
      if (ACTIVE.contains(RouletteRevilMoment.REFUGE) || RefugeEvent.remaining() > 0 || RefugeEvent.sealed()) {
         RefugeEvent.finish(server);
      }

      int count = ACTIVE.size();
      EnumSet<RouletteRevilMoment> previous = EnumSet.copyOf(ACTIVE);
      ACTIVE.clear();

      for (RouletteRevilMoment moment : previous) {
         if (RedDisasters.owns(moment)) {
            RedDisasters.finish(server, moment);
         }

         if (moment == RouletteRevilMoment.DEATH_VOTE) {
            RedDeathVote.finish(server);
         }

         if (moment == RouletteRevilMoment.METEOR_SHOWER) {
            MeteorShower.clear(server);
         }

         if (moment == RouletteRevilMoment.GIANT_TORNADO) {
            TornadoEvent.clear(server);
         }
      }

      TICKS_TO_EVENT.clear();
      clearGasCountdowns();
      gasPulseTicks = 0;
      save();
      RedRouletteAccess.finish(server);
      return count;
   }

   static boolean anyActive() {
      return !ACTIVE.isEmpty();
   }

   public static boolean isActive(RouletteRevilMoment moment) {
      return ACTIVE.contains(moment);
   }

   static Set<RouletteRevilMoment> snapshotForGameTest() {
      return EnumSet.copyOf(ACTIVE);
   }

   static void restoreForGameTest(MinecraftServer server, Set<RouletteRevilMoment> snapshot) {
      ACTIVE.clear();
      ACTIVE.addAll(snapshot);
      TICKS_TO_EVENT.clear();
      clearGasCountdowns();
      gasPulseTicks = 0;
      if (!ACTIVE.contains(RouletteRevilMoment.METEOR_SHOWER)) {
         MeteorShower.clear(server);
      }

      if (!ACTIVE.contains(RouletteRevilMoment.GIANT_TORNADO)) {
         TornadoEvent.clear(server);
      }

      for (RouletteRevilMoment moment : ACTIVE) {
         initializeTimer(server, moment);
      }

      if (ACTIVE.isEmpty()) {
         RedRouletteAccess.finish(server);
      } else {
         RedRouletteAccess.begin(server);
      }

      save();
   }

   private static void load(MinecraftServer server) {
      ACTIVE.clear();
      TICKS_TO_EVENT.clear();
      clearGasCountdowns();
      gasPulseTicks = 0;
      savePath = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/revil-moments.json");
      if (Files.exists(savePath, new LinkOption[0])) {
         try {
            JsonElement document = JsonParser.parseString(Files.readString(savePath));
            RouletteRevilMoments.SavedState stored = document.isJsonArray()
               ? null
               : (RouletteRevilMoments.SavedState)JSON.fromJson(document, RouletteRevilMoments.SavedState.class);
            String[] ids = document.isJsonArray() ? (String[])JSON.fromJson(document, String[].class) : stored.active;
            if (ids != null) {
               for (String id : ids) {
                  RouletteRevilMoment moment = RouletteRevilMoment.byId(id);
                  if (moment != null) {
                     ACTIVE.add(moment);
                  }
               }
            }

            if (stored != null && stored.gasWarmups != null) {
               stored.gasWarmups.forEach((idx, ticks) -> {
                  RouletteRevilMoment momentx = RouletteRevilMoment.byId(idx);
                  if (momentx != null && ACTIVE.contains(momentx) && isGas(momentx) && ticks != null && ticks > 0) {
                     GAS_WARMUPS.put(momentx, Math.min(ticks, 3600));
                  }
               });
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudieron cargar los Momentos ReviiL", e);
         }
      }

      if (RefugeEvent.remaining() > 0 || RefugeEvent.sealed()) {
         ACTIVE.add(RouletteRevilMoment.REFUGE);
      }

      for (RouletteRevilMoment moment : ACTIVE) {
         initializeTimer(server, moment);
      }

      for (RouletteRevilMoment moment : GAS_WARMUPS.keySet()) {
         updateGasCountdown(server, moment);
      }
   }

   private static void save() {
      if (savePath != null) {
         try {
            Files.createDirectories(savePath.getParent(), new FileAttribute[0]);
            RouletteRevilMoments.SavedState stored = new RouletteRevilMoments.SavedState();
            stored.active = (String[])ACTIVE.stream().map(moment -> moment.id).toArray(String[]::new);
            GAS_WARMUPS.forEach((moment, ticks) -> stored.gasWarmups.put(moment.id, ticks));
            Path temporary = savePath.resolveSibling(savePath.getFileName() + ".tmp");
            Files.writeString(temporary, JSON.toJson(stored), new OpenOption[0]);

            try {
               Files.move(temporary, savePath, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temporary, savePath, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (IOException e) {
            throw new IllegalStateException("No se pudieron guardar los Momentos ReviiL", e);
         }
      }
   }

   private static boolean isGas(RouletteRevilMoment moment) {
      return moment == RouletteRevilMoment.TOXIC_GAS_BELOW_250 || moment == RouletteRevilMoment.TOXIC_GAS_ABOVE_MINUS_10;
   }

   static int gasWarmupTicks(RouletteRevilMoment moment) {
      return (Integer)GAS_WARMUPS.getOrDefault(moment, 0);
   }

   private static boolean gasDamagesNow(RouletteRevilMoment moment) {
      return ACTIVE.contains(moment) && gasWarmupTicks(moment) == 0;
   }

   private static void removeGasCountdown(RouletteRevilMoment moment) {
      ServerBossEvent bar = (ServerBossEvent)GAS_COUNTDOWNS.remove(moment);
      if (bar != null) {
         bar.removeAllPlayers();
      }
   }

   private static void clearGasCountdowns() {
      GAS_COUNTDOWNS.values().forEach(ServerBossEvent::removeAllPlayers);
      GAS_COUNTDOWNS.clear();
      GAS_WARMUPS.clear();
   }

   private static void updateGasCountdown(MinecraftServer server, RouletteRevilMoment moment) {
      int remaining = gasWarmupTicks(moment);
      if (remaining <= 0) {
         removeGasCountdown(moment);
      } else {
         int seconds = (remaining + 19) / 20;
         String zone = moment == RouletteRevilMoment.TOXIC_GAS_BELOW_250 ? "bajo Y=250" : "sobre Y=-10";
         MutableComponent title = Component.literal(
            "Gas tóxico " + zone + " · " + String.format(Locale.ROOT, "%02d:%02d", new Object[]{seconds / 60, seconds % 60})
         );
         ServerBossEvent bar = (ServerBossEvent)GAS_COUNTDOWNS.computeIfAbsent(
            moment, key -> new ServerBossEvent(title, BossBarColor.PURPLE, BossBarOverlay.PROGRESS)
         );
         bar.setName(title);
         bar.setProgress(remaining / 3600.0F);
         server.getPlayerList().getPlayers().forEach(bar::addPlayer);
      }
   }

   private static void tickGasWarmups(MinecraftServer server) {
      boolean saveProgress = false;

      for (RouletteRevilMoment moment : RouletteRevilMoment.values()) {
         if (GAS_WARMUPS.containsKey(moment)) {
            int remaining = gasWarmupTicks(moment) - 1;
            if (remaining > 0) {
               GAS_WARMUPS.put(moment, remaining);
            } else {
               GAS_WARMUPS.remove(moment);
            }

            if (remaining % 20 == 0) {
               updateGasCountdown(server, moment);
               saveProgress = true;
            }

            if (remaining == 0) {
               String zone = moment == RouletteRevilMoment.TOXIC_GAS_BELOW_250 ? "por debajo de Y=250" : "por encima de Y=-10";
               MutableComponent notice = Component.literal("¡El gas tóxico ya causa daño " + zone + "!").withStyle(ChatFormatting.RED);
               server.getPlayerList().getPlayers().forEach(player -> P.sendOverlayMessage(player, notice));
            }
         }
      }

      if (saveProgress) {
         save();
      }
   }

   private static void initializeTimer(MinecraftServer server, RouletteRevilMoment moment) {
      if (moment == RouletteRevilMoment.POSITION_SWAP) {
         TICKS_TO_EVENT.put(moment, 1200);
      }

      if (moment == RouletteRevilMoment.ELECTRIC_CREEPERS) {
         TICKS_TO_EVENT.put(moment, randomTicks(server, 45, 120));
      }
   }

   private static int randomTicks(MinecraftServer server, int minSeconds, int maxSeconds) {
      return server.overworld().getRandom().nextIntBetweenInclusive(minSeconds * 20, maxSeconds * 20);
   }

   static void tick(MinecraftServer server) {
      if (!ColiseoGulag.enJuego()) {
         if (!ACTIVE.isEmpty()) {
            tickTimer(server, RouletteRevilMoment.POSITION_SWAP, () -> swapAllPlayers(server));
            tickTimer(server, RouletteRevilMoment.ELECTRIC_CREEPERS, () -> spawnChargedCreepers(server));
            boolean wasDamaging = gasDamagesNow(RouletteRevilMoment.TOXIC_GAS_BELOW_250) || gasDamagesNow(RouletteRevilMoment.TOXIC_GAS_ABOVE_MINUS_10);
            tickGasWarmups(server);
            boolean gasActive = gasDamagesNow(RouletteRevilMoment.TOXIC_GAS_BELOW_250) || gasDamagesNow(RouletteRevilMoment.TOXIC_GAS_ABOVE_MINUS_10);
            if (!gasActive) {
               gasPulseTicks = 0;
            } else if (!wasDamaging || ++gasPulseTicks >= 20) {
               gasPulseTicks = 0;
               applyToxicGas(server);
            }
         }
      }
   }

   private static void tickTimer(MinecraftServer server, RouletteRevilMoment moment, Runnable action) {
      if (ACTIVE.contains(moment)) {
         Integer current = (Integer)TICKS_TO_EVENT.get(moment);
         int remaining = (current != null ? current : (moment == RouletteRevilMoment.POSITION_SWAP ? 1200 : randomTicks(server, 45, 120))) - 1;
         if (remaining <= 0) {
            action.run();
            remaining = moment == RouletteRevilMoment.POSITION_SWAP ? 1200 : randomTicks(server, 45, 120);
         }

         TICKS_TO_EVENT.put(moment, remaining);
      }
   }

   static void swapAllPlayers(MinecraftServer server) {
      List<ServerPlayer> players = server.getPlayerList()
         .getPlayers()
         .stream()
         .filter(RouletteRevilMoments::participates)
         .filter(p -> !RefugeEvent.isInside(p))
         .toList();
      if (players.size() >= 2) {
         ArrayList<RouletteRevilMoments.Destination> destinations = new ArrayList();

         for (ServerPlayer player : players) {
            destinations.add(
               new RouletteRevilMoments.Destination((ServerLevel)player.level(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot())
            );
         }

         RandomSource random = server.overworld().getRandom();

         for (int i = destinations.size() - 1; i > 0; i--) {
            int j = random.nextInt(i);
            RouletteRevilMoments.Destination temp = (RouletteRevilMoments.Destination)destinations.get(i);
            destinations.set(i, (RouletteRevilMoments.Destination)destinations.get(j));
            destinations.set(j, temp);
         }

         for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = (ServerPlayer)players.get(i);
            RouletteRevilMoments.Destination target = (RouletteRevilMoments.Destination)destinations.get(i);
            player.stopRiding();
            P.teleportTo(player, target.level(), target.x(), target.y(), target.z(), Set.of(), target.yaw(), target.pitch(), true);
            player.fallDistance = (float)(0.0);
         }
      }
   }

   private static boolean participates(ServerPlayer player) {
      return player.isAlive() && !player.isSpectator() && !player.hasDisconnected() && AuthManager.getInstance().isAuthenticated(player);
   }

   static void swapPositions(ServerPlayer first, ServerPlayer second) {
      if (first != second && first.level() == second.level()) {
         double ax = first.getX();
         double ay = first.getY();
         double az = first.getZ();
         float ayaw = first.getYRot();
         float apitch = first.getXRot();
         double bx = second.getX();
         double by = second.getY();
         double bz = second.getZ();
         float byaw = second.getYRot();
         float bpitch = second.getXRot();
         ServerLevel level = ((net.minecraft.server.level.ServerLevel)first.level());
         P.teleportTo(first, level, bx, by, bz, Set.of(), byaw, bpitch, true);
         P.teleportTo(second, level, ax, ay, az, Set.of(), ayaw, apitch, true);
         first.fallDistance = (float)(0.0);
         second.fallDistance = (float)(0.0);
      }
   }

   static void applyToxicGas(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         double y = player.getY();
         boolean inGas = gasDamagesNow(RouletteRevilMoment.TOXIC_GAS_BELOW_250) && y < 250.0
            || gasDamagesNow(RouletteRevilMoment.TOXIC_GAS_ABOVE_MINUS_10) && y > -10.0;
         if (inGas && participates(player)) {
            DamageSource damage = new DamageSource(player.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(TOXIC_GAS_DAMAGE));
            P.hurtServer(player, player.level(), damage, 2.0F);
         }
      }
   }

   static void spawnChargedCreepers(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         if (player.isAlive() && !player.isSpectator()) {
            spawnChargedCreeperAt(player);
         }
      }
   }

   static Creeper spawnChargedCreeperAt(ServerPlayer player) {
      if (player.level() instanceof ServerLevel level) {
         Creeper creeper = (Creeper)ar.hombrosafio.compat.P.create(EntityType.CREEPER, level, EntitySpawnReason.EVENT);
         if (creeper == null) {
            return null;
         } else {
            creeper.setPos(player.getX(), player.getY(), player.getZ());
            creeper.setYRot(player.getYRot());
            if (!level.addFreshEntity(creeper)) {
               return null;
            } else {
               LightningBolt lightning = (LightningBolt)ar.hombrosafio.compat.P.create(EntityType.LIGHTNING_BOLT, level, EntitySpawnReason.EVENT);
               if (lightning == null) {
                  creeper.discard();
                  return null;
               } else {
                  lightning.setPos(player.getX(), player.getY(), player.getZ());
                  creeper.thunderHit(level, lightning);
                  creeper.setHealth(1.0F);
                  return creeper.isPowered() ? creeper : null;
               }
            }
         }
      } else {
         return null;
      }
   }

   private RouletteRevilMoments() {
   }

   private record Destination(ServerLevel level, double x, double y, double z, float yaw, float pitch) {
   }

   private static final class SavedState {
      String[] active = new String[0];
      Map<String, Integer> gasWarmups = new LinkedHashMap();
   }
}
