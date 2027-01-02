package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.NameAndId;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;

public final class RedRouletteAccess {
   public static final long GRACE_MILLIS = 35000L;
   public static final int GRACE_SECONDS = 35;
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<UUID, RedRouletteAccess.Pending> pending = new ConcurrentHashMap();
   private static final Set<UUID> maintenanceReturns = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> participants = new LinkedHashSet();
   private static volatile boolean active;
   private static volatile boolean stopping;
   private static volatile boolean quiet;
   private static boolean migrateRoster;
   private static Path file;

   private RedRouletteAccess() {
   }

   private static long now() {
      return System.nanoTime() / 1000000L;
   }

   public static boolean active() {
      return active && !stopping;
   }

   static boolean warned() {
      return active() && !quiet;
   }

   public static void register() {
      PayloadTypeRegistry.playS2C().register(RedRouletteLockPayload.TYPE, RedRouletteLockPayload.CODEC);
      ServerLifecycleEvents.SERVER_STARTED.register(RedRouletteAccess::load);
      ServerLifecycleEvents.SERVER_STOPPING.register(RedRouletteAccess::stop);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         pending.clear();
         maintenanceReturns.clear();
         participants.clear();
         active = false;
         stopping = true;
         file = null;
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> tick(s, now()));
      ServerPlayConnectionEvents.JOIN.register((Join)(h, sender, s) -> {
         sync(h.player);
         if (AuthManager.getInstance().isAuthenticated(h.player)) {
            authenticated(h.player);
         }
      });
   }

   static void begin(MinecraftServer server) {
      if (!stopping) {
         if (active) {
            if (quiet) {
               announce(server);
            }
         } else {
            lock(server, false);
            announce(server);
         }
      }
   }

   static void beginQuiet(MinecraftServer server) {
      if (!stopping && !active) {
         lock(server, true);
      }
   }

   private static void lock(MinecraftServer server, boolean silent) {
      active = true;
      quiet = silent;
      participants.clear();
      maintenanceReturns.clear();
      pending.clear();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         participants.add(p.getUUID());
      }

      save();
   }

   static void announce(MinecraftServer server) {
      if (active()) {
         quiet = false;
         syncAll(server);
         MutableComponent warning = RouletteAnnouncement.notice(
            RouletteColor.RED, "Ruleta Roja Activa", "Si te desconectás y no volvés a entrar e iniciar sesión en 35 segundos, morís."
         );
         server.getPlayerList().broadcastSystemMessage(warning, false);

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            P.sendOverlayMessage(p, Component.literal("⚠ RULETA ROJA: no te desconectes").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}));
         }
      }
   }

   static void finish(MinecraftServer server) {
      active = false;
      quiet = false;
      pending.clear();
      maintenanceReturns.clear();
      participants.clear();
      save();
      syncAll(server);
   }

   public static Component entryDenied(UUID id) {
      return entryDenied(id, now());
   }

   public static Component entryDenied(MinecraftServer server, NameAndId profile) {
      return !P.isOp(server.getPlayerList(), profile) && !ModeratorAccess.hasAdminRank(profile.id()) ? entryDenied(profile.id()) : null;
   }

   static Component entryDenied(UUID id, long time) {
      if (!active()) {
         return null;
      } else {
         RedRouletteAccess.Pending p = (RedRouletteAccess.Pending)pending.get(id);
         if (!maintenanceReturns.contains(id) && (p == null || time >= p.deadline())) {
            PlayerState data = Hombrosafio.instance().findPlayerState(id);
            return data != null && data.eliminated && !data.redDisconnectDeath
               ? null
               : Component.literal("Hay una ruleta roja activa. No podés ingresar hasta que termine.").withStyle(ChatFormatting.RED);
         } else {
            return null;
         }
      }
   }

   public static void disconnected(ServerPlayer player) {
      disconnected(player, now());
   }

   static void disconnected(ServerPlayer player, long time) {
      if (active() && AuthManager.getInstance().isAuthenticated(player) && eligible(player)) {
         pending.putIfAbsent(player.getUUID(), new RedRouletteAccess.Pending(player.getName().getString(), time + 35000L));
      }
   }

   private static boolean eligible(ServerPlayer p) {
      PlayerState data = Hombrosafio.instance().getPlayerState(p);
      return p.isAlive() && !p.isCreative() && !p.isSpectator() && data != null && !data.eliminated;
   }

   public static void authenticated(ServerPlayer player) {
      authenticated(player, now());
   }

   static void authenticated(ServerPlayer player, long time) {
      if (AuthManager.getInstance().isAuthenticated(player)) {
         RedRouletteAccess.Pending p = (RedRouletteAccess.Pending)pending.get(player.getUUID());
         if (p != null) {
            if (time >= p.deadline()) {
               expire(player.level().getServer(), player.getUUID(), p);
            } else {
               pending.remove(player.getUUID(), p);
            }
         }

         maintenanceReturns.remove(player.getUUID());
         applyVerdict(player);
         sync(player);
      }
   }

   static void tick(MinecraftServer server, long time) {
      if (migrateRoster) {
         participants.addAll(Hombrosafio.instance().savedPlayerNames(false).keySet());
         maintenanceReturns.addAll(participants);
         migrateRoster = false;
         save();
      }

      if (active()) {
         for (Entry<UUID, RedRouletteAccess.Pending> entry : pending.entrySet()) {
            if (time >= ((RedRouletteAccess.Pending)entry.getValue()).deadline()) {
               expire(server, (UUID)entry.getKey(), (RedRouletteAccess.Pending)entry.getValue());
            }
         }
      }

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (AuthManager.getInstance().isAuthenticated(p)) {
            applyVerdict(p);
         }
      }
   }

   private static void expire(MinecraftServer server, UUID id, RedRouletteAccess.Pending entry) {
      if (pending.remove(id, entry)) {
         if (Hombrosafio.instance().recordRedDisconnectDeath(id)) {
            server.getPlayerList()
               .broadcastSystemMessage(
                  Component.literal(entry.name() + " murió por no regresar a la ruleta roja en 35 segundos.").withStyle(ChatFormatting.RED), false
               );
         }
      }
   }

   private static void applyVerdict(ServerPlayer player) {
      Hombrosafio main = Hombrosafio.instance();
      PlayerState data = main.findPlayerState(player.getUUID());
      if (data != null && data.redDisconnectDeath) {
         if (player.isAlive()) {
            player.setGameMode(GameType.SURVIVAL);
            player.getCombatTracker().recordDamage(player.damageSources().genericKill(), player.getHealth());
            player.setHealth(0.0F);
            player.die(player.damageSources().genericKill());
         }

         if (!player.isAlive()) {
            player.level().getServer().getPlayerList().saveAll();
            data.redDisconnectDeath = false;
            main.persist();
         }
      }
   }

   static void stop(MinecraftServer server) {
      stopping = true;
      pending.clear();
      save();
   }

   private static void load(MinecraftServer server) {
      stopping = false;
      active = false;
      quiet = false;
      pending.clear();
      maintenanceReturns.clear();
      participants.clear();
      migrateRoster = false;
      file = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/red-roulette-access.json");

      try {
         if (Files.exists(file, new LinkOption[0])) {
            RedRouletteAccess.Saved stored = (RedRouletteAccess.Saved)JSON.fromJson(Files.readString(file), RedRouletteAccess.Saved.class);
            if (stored == null || stored.participants == null) {
               throw new IOException("Estado incompleto");
            }

            active = stored.active;
            participants.addAll(stored.participants);
            if (active) {
               maintenanceReturns.addAll(participants);
            }
         } else if (RouletteRevilMoments.anyActive()) {
            active = true;
            migrateRoster = true;
         }
      } catch (IOException | RuntimeException e) {
         throw new IllegalStateException("No se pudo cargar el acceso de ruleta roja", e);
      }
   }

   private static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            RedRouletteAccess.Saved stored = new RedRouletteAccess.Saved();
            stored.active = active;
            stored.participants.addAll(participants);
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, JSON.toJson(stored), new OpenOption[0]);

            try {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el acceso de ruleta roja", e);
         }
      }
   }

   private static void syncAll(MinecraftServer s) {
      for (ServerPlayer p : s.getPlayerList().getPlayers()) {
         sync(p);
      }
   }

   private static void sync(ServerPlayer p) {
      if (ServerPlayNetworking.canSend(p, RedRouletteLockPayload.TYPE)) {
         ServerPlayNetworking.send(p, new RedRouletteLockPayload(active() && !quiet && AuthManager.getInstance().isAuthenticated(p) && eligible(p)));
      }
   }

   private record Pending(String name, long deadline) {
   }

   private static final class Saved {
      boolean active;
      Set<UUID> participants = new LinkedHashSet();
   }
}
