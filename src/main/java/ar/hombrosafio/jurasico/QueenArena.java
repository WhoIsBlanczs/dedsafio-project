package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.jurasico.QueenArenaSnapshot.Contents;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

public final class QueenArena {
   public static final int SCAN_BUDGET = 6000;
   public static final int WRITE_BUDGET = 1200;
   private static final TicketType BUILD_TICKET = (TicketType)Registry.register(
      BuiltInRegistries.TICKET_TYPE, JurassicContent.id("queen_arena_build"), new TicketType(80L, 14)
   );
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static MinecraftServer server;
   private static QueenArena.Job job;
   private static boolean ready;
   private static boolean exists;
   private static boolean snapshotComplete;
   private static boolean lastReady;
   private static String error = "";
   private static String original = "";
   private static String lastArena = "";
   private static ResourceKey<Level> dimension = JurassicWorld.DIMENSION;
   private static BlockPos center;
   private static final Set<UUID> visitors = new LinkedHashSet();
   private static final Set<UUID> watchers = new LinkedHashSet();
   private static final ThreadLocal<Integer> EDITS = ThreadLocal.withInitial(() -> 0);
   private static volatile QueenArenaInfo clientInfo;

   private QueenArena() {
   }

   public static void register() {
      PayloadTypeRegistry.playS2C().register(QueenArenaInfo.TYPE, QueenArenaInfo.CODEC);
      ServerPlayConnectionEvents.JOIN.register((Join)(h, sender, s) -> sync(h.player));
      ServerLifecycleEvents.SERVER_STARTED.register(QueenArena::load);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         release();
         server = null;
         job = null;
         ready = false;
         exists = false;
         center = null;
         original = "";
         lastArena = "";
         error = "";
         visitors.clear();
         watchers.clear();
      });
      ServerTickEvents.END_SERVER_TICK.register(QueenArena::tick);
      QueenArenaProtection.register();
      QueenArenaCommands.register();
   }

   private static Path path() {
      return server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/queen-arena-v1.json");
   }

   private static void load(MinecraftServer s) {
      release();
      server = s;
      job = null;
      ready = false;
      exists = false;
      snapshotComplete = false;
      lastReady = false;
      center = null;
      dimension = JurassicWorld.DIMENSION;
      original = "";
      lastArena = "";
      error = "";
      visitors.clear();
      watchers.clear();
      if (Files.exists(path(), new LinkOption[0])) {
         try {
            JsonObject d = JsonParser.parseString(Files.readString(path())).getAsJsonObject();
            dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(string(d, "dimension", JurassicWorld.DIMENSION.location().toString())));
            ServerLevel level = s.getLevel(dimension);
            if (level == null) {
               throw new IllegalArgumentException("La dimensión de la arena no está disponible");
            }

            if (d.get("seed").getAsLong() != level.getSeed()) {
               throw new IllegalArgumentException("La arena guardada pertenece a otra semilla");
            }

            center = new BlockPos(d.get("x").getAsInt(), d.get("y").getAsInt(), d.get("z").getAsInt());
            String status = string(d, "status", "ready");
            ready = status.equals("ready");
            exists = bool(d, "exists", !status.equals("removed"));
            original = string(d, "original", "");
            lastArena = string(d, "last_arena", "");
            snapshotComplete = bool(d, "snapshot_complete", ready && !original.isEmpty());
            lastReady = bool(d, "last_ready", true);
            if (d.has("operation") && !d.get("operation").getAsString().isEmpty()) {
               QueenArena.Mode mode = QueenArena.Mode.valueOf(d.get("operation").getAsString());
               job = new QueenArena.Job(level, mode, string(d, "source", ""), string(d, "backup", original));
            } else if (status.equals("building")) {
               job = new QueenArena.Job(level, QueenArena.Mode.BUILD, "", UUID.randomUUID().toString());
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo cargar el estado de la arena", e);
         }
      }
   }

   private static String string(JsonObject d, String key, String fallback) {
      return d.has(key) ? d.get(key).getAsString() : fallback;
   }

   private static boolean bool(JsonObject d, String key, boolean fallback) {
      return d.has(key) ? d.get(key).getAsBoolean() : fallback;
   }

   public static boolean ready() {
      return ready;
   }

   public static boolean building() {
      return job != null;
   }

   public static boolean hasArena() {
      return exists;
   }

   public static BlockPos center(ServerLevel fallback) {
      return center == null ? JurassicChunkGenerator.arena(fallback.getSeed()) : center;
   }

   public static ServerLevel level(MinecraftServer s) {
      return s.getLevel(dimension);
   }

   public static int minY(BlockPos c) {
      return 48 + c.getY() - 83;
   }

   public static int maxY(BlockPos c) {
      return 185 + c.getY() - 83;
   }

   public static boolean internalEdit() {
      return (Integer)EDITS.get() > 0;
   }

   public static void edit(Runnable action) {
      int depth = (Integer)EDITS.get();
      EDITS.set(depth + 1);

      try {
         action.run();
      } finally {
         EDITS.set(depth);
      }
   }

   public static void clientInfo(QueenArenaInfo value) {
      clientInfo = value;
   }

   public static boolean protectedAt(Level level, BlockPos pos) {
      if (level.isClientSide()) {
         QueenArenaInfo info = clientInfo;
         return info != null && info.protectedArea() && info.dimension().equals(level.dimension().location()) && inside(info.center(), pos);
      } else {
         return exists && (ready || job != null || snapshotComplete) && center != null && dimension.equals(level.dimension()) && inside(center, pos);
      }
   }

   public static int progress() {
      return ready && job == null ? 100 : (job == null ? 0 : (int)((job.chunk * 256L * 138L + job.cell) * 100L / (job.width * job.depth * 256L * 138L)));
   }

   public static String status() {
      return job != null
         ? (job.mode == QueenArena.Mode.BUILD ? "Construyendo" : (job.mode == QueenArena.Mode.UNDO ? "Restaurando la arena" : "Quitando la arena"))
            + ": "
            + progress()
            + "%"
         : (!error.isEmpty() ? error : (ready ? "Cueva lista" : (exists ? "Arena parcial; se puede reconstruir o quitar" : "Sin arena construida")));
   }

   public static String prepare(ServerLevel level, boolean rebuild, UUID watcher) {
      if (job != null) {
         if (watcher != null) {
            watchers.add(watcher);
         }

         return status();
      } else {
         if (exists && !dimension.equals(level.dimension())) {
            throw new IllegalArgumentException("La arena actual está en " + dimension.location());
         }

         if (ready && !rebuild) {
            return status();
         }

         if (center == null) {
            dimension = level.dimension();
            center = JurassicChunkGenerator.arena(level.getSeed());
         }

         check(level, center);
         boolean legacy = exists && original.isEmpty();
         if (original.isEmpty() && !legacy) {
            original = UUID.randomUUID().toString();
         }

         ready = false;
         exists = true;
         error = "";
         job = new QueenArena.Job(level, QueenArena.Mode.BUILD, "", legacy ? UUID.randomUUID().toString() : original);
         if (watcher != null) {
            watchers.add(watcher);
         }

         save("building");
         syncAll();
         return "Construyendo la cueva por tandas, con copia del terreno previo. Consultá estado_arena.";
      }
   }

   public static String prepareAt(ServerPlayer player) {
      if (job != null) {
         throw new IllegalArgumentException("Terminá o cancelá la operación actual.");
      }

      if (exists) {
         throw new IllegalArgumentException("Primero quitá la arena actual con /reina arena quitar.");
      }

      BlockPos target = player.blockPosition();
      check(player.level(), target);
      dimension = player.level().dimension();
      center = target.immutable();
      original = "";
      lastArena = "";
      snapshotComplete = false;
      return prepare(player.level(), true, player.getUUID());
   }

   private static void check(ServerLevel level, BlockPos location) {
      if (JurassicBossManager.hasActive()
         || level.getEntitiesOfClass(CarnivorousQueen.class, new AABB(location).inflate(110.0)).stream().anyMatch(q -> q.isAlive())) {
         throw new IllegalArgumentException("Cancelá el encuentro de la Reina antes de editar su arena.");
      }

      if (minY(location) >= P.getMinY(level) && maxY(location) <= P.getMaxY(level)) {
         if (Math.abs(location.getX()) + 90L <= 29999984L && Math.abs(location.getZ()) + 90L <= 29999984L) {
            for (ServerPlayer p : level.players()) {
               if (!p.isSpectator()
                  && !p.isCreative()
                  && (!ModeratorAccess.isAdmin(p) || !p.getAbilities().invulnerable || !p.getAbilities().mayfly)
                  && inside(location, p.blockPosition())) {
                  throw new IllegalArgumentException("Salgan de la zona mientras se edita. Dentro: " + p.getName().getString());
               }
            }
         } else {
            throw new IllegalArgumentException("La arena excede el límite del mundo.");
         }
      } else {
         throw new IllegalArgumentException("No cabe a esa altura. Elegí una Y entre " + (P.getMinY(level) + 35) + " y " + (P.getMaxY(level) - 102) + ".");
      }
   }

   private static boolean inside(BlockPos c, BlockPos p) {
      return p.getY() >= minY(c) && p.getY() <= maxY(c) && Math.hypot(p.getX() - c.getX(), p.getZ() - c.getZ()) <= 90.0;
   }

   public static String remove(UUID watcher) {
      if (job != null) {
         throw new IllegalArgumentException("Terminá o cancelá la operación antes de quitarla.");
      }

      if (!exists) {
         throw new IllegalArgumentException("No hay una arena para quitar.");
      }

      ServerLevel level = level(server);
      check(level, center);
      lastReady = ready;
      lastArena = UUID.randomUUID().toString();
      QueenArena.Mode mode = original.isEmpty() ? QueenArena.Mode.NATURAL : QueenArena.Mode.RESTORE;
      if (mode != QueenArena.Mode.NATURAL || dimension.equals(JurassicWorld.DIMENSION) && center.equals(JurassicChunkGenerator.arena(level.getSeed()))) {
         ready = false;
         error = "";
         job = new QueenArena.Job(level, mode, original, lastArena);
         if (watcher != null) {
            watchers.add(watcher);
         }

         save("removing");
         syncAll();
         return mode == QueenArena.Mode.NATURAL
            ? "Quitando la arena antigua y regenerando únicamente su terreno natural. Se guarda una copia de la arena antes de borrar cada chunk."
            : "Quitando la arena y restaurando el terreno que había antes de colocarla.";
      } else {
         throw new IllegalArgumentException("Esta arena no tiene copia previa ni corresponde a la ubicación original.");
      }
   }

   public static String undoRemoval(UUID watcher) {
      if (job != null || exists) {
         throw new IllegalArgumentException("Solo se puede deshacer el borrado cuando no hay otra arena ni una operación en curso.");
      }

      if (lastArena.isEmpty()) {
         throw new IllegalArgumentException("No hay un borrado para deshacer.");
      }

      ServerLevel level = level(server);
      check(level, center);
      exists = true;
      ready = false;
      error = "";
      job = new QueenArena.Job(level, QueenArena.Mode.UNDO, lastArena, UUID.randomUUID().toString());
      if (watcher != null) {
         watchers.add(watcher);
      }

      save("restoring");
      syncAll();
      return "Restaurando la arena desde la copia anterior al borrado.";
   }

   public static String visit(ServerPlayer player, ServerLevel fallback) {
      ServerLevel level = level(server);
      if (level == null) {
         level = fallback;
      }

      if (ready) {
         teleport(player, level);
         return "Arena de la Reina.";
      }

      if (!exists && center != null) {
         throw new IllegalArgumentException("No hay una arena construida. Usá /reina arena construir en la ubicación elegida.");
      }

      String result = prepare(level, false, player.getUUID());
      visitors.add(player.getUUID());
      return result + " Te llevaré al terminar.";
   }

   private static void teleport(ServerPlayer p, ServerLevel level) {
      BlockPos c = center(level);
      P.teleportTo(p, level, c.getX() + 27.5, c.getY(), c.getZ() + 0.5, Set.of(), 90.0F, 0.0F, true);
      p.fallDistance = (float)(0.0);
   }

   public static void cancel() {
      if (job == null) {
         throw new IllegalArgumentException("No hay una operación en curso.");
      }

      release();
      job = null;
      ready = false;
      error = "Operación cancelada. Las copias previas se conservan.";
      visitors.clear();
      save("cancelled");
      syncAll();
      notifyAdmins(error);
      watchers.clear();
   }

   private static void release() {
      if (job != null && job.loaded) {
         P.removeTicketWithRadius(job.level.getChunkSource(), BUILD_TICKET, job.position(), 1);
      }
   }

   private static void abort(String reason) {
      release();
      job = null;
      ready = false;
      error = reason;
      visitors.clear();
      save("blocked");
      syncAll();
      notifyAdmins(reason);
      watchers.clear();
   }

   public static void tick(MinecraftServer s) {
      if (s == server && job != null) {
         try {
            edit(QueenArena::buildTick);
         } catch (RuntimeException e) {
            abort("Operación detenida: " + e.getMessage());
         }
      }
   }

   private static void buildTick() {
      QueenArena.Job current = job;
      ServerLevel level = current.level;
      check(level, current.center);
      ChunkPos chunk = current.position();
      if (!current.loaded) {
         P.addTicketWithRadius(level.getChunkSource(), BUILD_TICKET, chunk, 1);
         current.loaded = true;
         LevelChunk loaded = level.getChunk(chunk.x, chunk.z);

         for (BlockEntity tile : loaded.getBlockEntities().values()) {
            if (inside(center, tile.getBlockPos())) {
               throw new IllegalArgumentException(
                  "Retirá el contenedor o bloque con datos de " + tile.getBlockPos().toShortString() + ". No se borró su contenido."
               );
            }
         }

         QueenArenaSnapshot.capture(level, center, current.backup, chunk);
         if (current.mode == QueenArena.Mode.NATURAL) {
            current.natural = JurassicChunkGenerator.originalTerrain(level, chunk);
         } else if (current.mode != QueenArena.Mode.BUILD) {
            if (!QueenArenaSnapshot.exists(level, current.source, chunk)) {
               if (current.mode == QueenArena.Mode.RESTORE && !snapshotComplete) {
                  advance(current);
                  return;
               }

               throw new IllegalStateException("Falta una copia original del chunk " + chunk);
            }

            current.restored = QueenArenaSnapshot.read(level, center, current.source, chunk);
         }
      } else {
         if (current.ticks++ % 20 == 0) {
            P.addTicketWithRadius(level.getChunkSource(), BUILD_TICKET, chunk, 1);
         }

         int scanned = 0;
         int written = 0;
         int total = 35328;
         MutableBlockPos p = new MutableBlockPos();

         while (current.cell < total && scanned < 6000 && written < 1200) {
            int cell = current.cell;
            int column = cell / 138;
            int x = chunk.getMinBlockX() + column % 16;
            int z = chunk.getMinBlockZ() + column / 16;
            if (Math.hypot(x - center.getX(), z - center.getZ()) > 90.0) {
               current.cell = (column + 1) * 138;
            } else {
               int dy = cell % 138;
               p.set(x, minY(center) + dy, z);
               current.cell++;
               scanned++;
               BlockState target = current.mode == QueenArena.Mode.BUILD
                  ? current.layout.state(x - center.getX(), 48 + dy, z - center.getZ())
                  : (current.mode == QueenArena.Mode.NATURAL ? current.natural.getBlockState(p) : current.restored.state(cell));
               BlockState old = level.getBlockState(p);
               if (!old.equals(target)) {
                  if (old.hasBlockEntity()) {
                     throw new IllegalArgumentException("Se conservó el bloque con datos en " + p.toShortString());
                  }

                  if (!level.setBlock(p, target, 2)) {
                     throw new IllegalArgumentException("Otro sistema protege el bloque de " + p.toShortString());
                  }

                  written++;
               }
            }
         }

         if (current.cell == total) {
            advance(current);
            if (job == null) {
               return;
            }
         }

         int percent = progress() / 20 * 20;
         if (percent != current.lastPercent) {
            current.lastPercent = percent;
            notifyAdmins(status());
         }
      }
   }

   private static void advance(QueenArena.Job current) {
      release();
      current.loaded = false;
      current.restored = null;
      current.natural = null;
      current.chunk++;
      current.cell = 0;
      if (current.chunk >= current.width * current.depth) {
         current.level.getChunkSource().save(true);
         job = null;
         error = "";
         if (current.mode == QueenArena.Mode.BUILD) {
            ready = true;
            exists = true;
            snapshotComplete = !original.isEmpty();
            save("ready");
         } else if (current.mode == QueenArena.Mode.UNDO) {
            ready = lastReady;
            exists = true;
            save(ready ? "ready" : "cancelled");
         } else {
            ready = false;
            exists = false;
            save("removed");
         }

         syncAll();
         notifyAdmins(
            current.mode == QueenArena.Mode.BUILD
               ? "Cueva terminada y protegida. Su terreno anterior quedó guardado."
               : (current.mode == QueenArena.Mode.UNDO ? "Arena restaurada." : "Arena quitada. El resto del mundo y los inventarios no se modificaron.")
         );
         if (ready) {
            for (UUID id : visitors) {
               ServerPlayer p = server.getPlayerList().getPlayer(id);
               if (p != null) {
                  teleport(p, current.level);
               }
            }
         }

         visitors.clear();
         watchers.clear();
      }
   }

   private static void sync(ServerPlayer player) {
      if (server != null && ServerPlayNetworking.canSend(player, QueenArenaInfo.TYPE)) {
         ServerLevel level = level(server);
         if (level != null) {
            ServerPlayNetworking.send(
               player, new QueenArenaInfo(center(level), ready, dimension.location(), exists && (ready || job != null || snapshotComplete))
            );
         }
      }
   }

   private static void syncAll() {
      if (server != null) {
         server.getPlayerList().getPlayers().forEach(QueenArena::sync);
      }
   }

   private static void notifyAdmins(String message) {
      MutableComponent text = Component.literal("[Arena] " + message);
      server.sendSystemMessage(text);

      for (UUID id : watchers) {
         ServerPlayer p = server.getPlayerList().getPlayer(id);
         if (p != null) {
            p.sendSystemMessage(text);
         }
      }
   }

   private static void save(String status) {
      if (server != null) {
         try {
            ServerLevel level = level(server);
            JsonObject d = new JsonObject();
            d.addProperty("revision", 1);
            d.addProperty("seed", level.getSeed());
            d.addProperty("status", status);
            d.addProperty("dimension", dimension.location().toString());
            d.addProperty("x", center.getX());
            d.addProperty("y", center.getY());
            d.addProperty("z", center.getZ());
            d.addProperty("exists", exists);
            d.addProperty("original", original);
            d.addProperty("last_arena", lastArena);
            d.addProperty("snapshot_complete", snapshotComplete);
            d.addProperty("last_ready", lastReady);
            if (job != null) {
               d.addProperty("operation", job.mode.name());
               d.addProperty("source", job.source);
               d.addProperty("backup", job.backup);
            }

            Files.createDirectories(path().getParent(), new FileAttribute[0]);
            Path tmp = path().resolveSibling("queen-arena-v1.json.tmp");
            Files.writeString(tmp, JSON.toJson(d), new OpenOption[0]);

            try {
               Files.move(tmp, path(), new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(tmp, path(), new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar la arena", e);
         }
      }
   }

   private static final class Job {
      final ServerLevel level;
      final QueenArenaLayout layout;
      final BlockPos center;
      final int minChunkX;
      final int minChunkZ;
      final int width;
      final int depth;
      final QueenArena.Mode mode;
      final String source;
      final String backup;
      int chunk;
      int cell;
      int ticks;
      int lastPercent = -1;
      boolean loaded;
      Contents restored;
      ChunkAccess natural;

      Job(ServerLevel level, QueenArena.Mode mode, String source, String backup) {
         this.level = level;
         this.mode = mode;
         this.source = source;
         this.backup = backup;
         this.center = QueenArena.center(level);
         this.layout = mode == QueenArena.Mode.BUILD ? new QueenArenaLayout(level.getSeed(), this.center) : null;
         this.minChunkX = this.center.getX() - 90 >> 4;
         this.minChunkZ = this.center.getZ() - 90 >> 4;
         this.width = (this.center.getX() + 90 >> 4) - this.minChunkX + 1;
         this.depth = (this.center.getZ() + 90 >> 4) - this.minChunkZ + 1;
      }

      ChunkPos position() {
         return new ChunkPos(this.minChunkX + this.chunk % this.width, this.minChunkZ + this.chunk / this.width);
      }
   }

   private enum Mode {
      BUILD,
      RESTORE,
      NATURAL,
      UNDO;
   }
}
