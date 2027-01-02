package ar.hombrosafio.coliseo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.Sanctuary.Data;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

public final class ColiseoBuilder {
   public static final int SCAN_BUDGET = 4000;
   public static final int WRITE_BUDGET = 600;
   private static final TicketType TICKET = (TicketType)Registry.register(
      BuiltInRegistries.TICKET_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "coliseo_build"), new TicketType(80L, 14)
   );
   private static MinecraftServer server;
   private static ColiseoBuilder.Job job;
   private static String status = "none";
   private static String backup = "";
   private static String error = "";
   private static ColiseoPlan plan;
   private static boolean hatchOpen;
   private static boolean gateOpen;
   private static final Set<UUID> watchers = new LinkedHashSet();

   private ColiseoBuilder() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "coliseo"
                                       )
                                       .requires(ModeratorAccess::admin))
                                    .then(
                                       Commands.literal("construir")
                                          .executes(c -> quiet((CommandSourceStack)c.getSource(), () -> build((CommandSourceStack)c.getSource())))
                                    ))
                                 .then(
                                    Commands.literal("quitar")
                                       .executes(c -> quiet((CommandSourceStack)c.getSource(), () -> remove((CommandSourceStack)c.getSource())))
                                 ))
                              .then(Commands.literal("estado").executes(c -> run((CommandSourceStack)c.getSource(), ColiseoBuilder::status))))
                           .then(Commands.literal("cancelar").executes(c -> quiet((CommandSourceStack)c.getSource(), ColiseoBuilder::cancel))))
                        .then(
                           Commands.literal("ir")
                              .executes(c -> quiet((CommandSourceStack)c.getSource(), () -> visit(((CommandSourceStack)c.getSource()).getPlayerOrException())))
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("entrada")
                              .then(Commands.literal("abrir").executes(c -> quiet((CommandSourceStack)c.getSource(), () -> hatch(true)))))
                           .then(Commands.literal("cerrar").executes(c -> quiet((CommandSourceStack)c.getSource(), () -> hatch(false))))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("porton")
                           .then(Commands.literal("abrir").executes(c -> quiet((CommandSourceStack)c.getSource(), () -> gate(true)))))
                        .then(Commands.literal("cerrar").executes(c -> quiet((CommandSourceStack)c.getSource(), () -> gate(false))))
                  )
            )
         );
      ServerLifecycleEvents.SERVER_STARTED.register(ColiseoBuilder::load);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         release();
         server = null;
         job = null;
         plan = null;
         status = "none";
         backup = "";
         error = "";
         watchers.clear();
      });
      ServerTickEvents.END_SERVER_TICK.register(ColiseoBuilder::tick);
   }

   private static int quiet(CommandSourceStack source, ColiseoBuilder.Action action) {
      try {
         String message = action.run();
         if (server != null) {
            server.sendSystemMessage(Component.literal("[Coliseo] " + message));
         }

         return 1;
      } catch (Exception e) {
         source.sendFailure(Component.literal(e.getMessage() == null ? "No se pudo." : e.getMessage()));
         return 0;
      }
   }

   private static int run(CommandSourceStack source, ColiseoBuilder.Action action) {
      try {
         if (source.getEntity() != null) {
            watchers.add(source.getEntity().getUUID());
         }

         String message = action.run();
         source.sendSuccess(() -> Component.literal(message), false);
         return 1;
      } catch (Exception e) {
         source.sendFailure(Component.literal(e.getMessage() == null ? "No se pudo." : e.getMessage()));
         return 0;
      }
   }

   public static boolean ready() {
      return status.equals("ready") && job == null;
   }

   public static boolean building() {
      return job != null;
   }

   public static boolean hatchOpen() {
      return hatchOpen;
   }

   public static boolean gateOpen() {
      return gateOpen;
   }

   public static ColiseoPlan plan() {
      return plan;
   }

   static ColiseoPlan serverPlan() {
      Data d = Hombrosafio.instance().sanctuaryData();
      if (d.ready && d.phase.isEmpty() && d.revision == 8) {
         return new ColiseoPlan(new BlockPos(d.x, -40, d.z), d.y + 80);
      } else {
         throw new IllegalArgumentException("El coliseo va debajo de la montaña importada, y tiene que estar terminada.");
      }
   }

   public static String build(CommandSourceStack source) {
      return start(source.getServer(), serverPlan());
   }

   public static String start(MinecraftServer s, ColiseoPlan target) {
      if (job != null) {
         throw new IllegalArgumentException("Ya hay una obra en curso: " + status());
      }

      if (ready()) {
         throw new IllegalArgumentException("El coliseo ya está construido. Para rehacerlo, quitalo primero.");
      }

      if (!status.equals("none") && plan != null && !backup.isEmpty()) {
         throw new IllegalArgumentException("Quedó una obra a medias: usá /coliseo quitar para devolver el terreno.");
      }

      server = s;
      plan = target;
      backup = UUID.randomUUID().toString();
      hatchOpen = false;
      gateOpen = false;
      error = "";
      job = new ColiseoBuilder.Job(ColiseoBuilder.Mode.BUILD, s.overworld(), 0);
      status = ColiseoBuilder.Mode.BUILD.name();
      save();
      return "Construyendo el coliseo por tandas (" + job.chunks.size() + " chunks). Se guarda una copia del terreno antes de tocar cada uno.";
   }

   public static String remove(CommandSourceStack source) {
      if (job != null) {
         throw new IllegalArgumentException("Cancelá la obra en curso primero.");
      }

      if (plan == null || backup.isEmpty()) {
         throw new IllegalArgumentException("No hay un coliseo para quitar.");
      }

      if (MapacheBoss.active()) {
         throw new IllegalArgumentException("Hay un mapache transformado; terminá la pelea primero.");
      }

      server = source.getServer();
      job = new ColiseoBuilder.Job(ColiseoBuilder.Mode.RESTORE, server.overworld(), 0);
      status = ColiseoBuilder.Mode.RESTORE.name();
      error = "";
      save();
      return "Quitando el coliseo y devolviendo el terreno de antes.";
   }

   public static String cancel() {
      if (job == null) {
         throw new IllegalArgumentException("No hay una obra en curso.");
      }

      release();
      job = null;
      status = "cancelled";
      error = "Obra cancelada. La copia del terreno se conserva: /coliseo quitar lo devuelve.";
      save();
      return error;
   }

   public static String status() {
      if (job != null) {
         return (job.mode == ColiseoBuilder.Mode.BUILD ? "Construyendo" : "Quitando")
            + " el coliseo: "
            + progress()
            + "% ("
            + job.chunk
            + "/"
            + job.chunks.size()
            + " chunks)";
      } else if (!error.isEmpty()) {
         return error;
      } else {
         return ready()
            ? "Coliseo construido. Entrada " + (hatchOpen ? "abierta" : "cerrada") + ", portón " + (gateOpen ? "abierto" : "cerrado") + "."
            : "No hay un coliseo construido.";
      }
   }

   public static int progress() {
      return job == null ? (ready() ? 100 : 0) : job.chunk * 100 / Math.max(1, job.chunks.size());
   }

   private static String visit(ServerPlayer player) {
      if (plan == null) {
         throw new IllegalArgumentException("No hay un coliseo construido.");
      }

      BlockPos f = plan.floor;
      P.teleportTo(player, server == null ? player.level() : server.overworld(), f.getX() + 0.5, f.getY() + 1, f.getZ() + 30.5, Set.of(), 180.0F, 0.0F, true);
      player.fallDistance = (float)(0.0);
      return "Coliseo.";
   }

   public static String hatch(boolean open) {
      if (!ready()) {
         throw new IllegalArgumentException("El coliseo no está construido.");
      }

      if (hatchOpen == open) {
         return open ? "La entrada ya está abierta." : "La entrada ya está cerrada.";
      }

      ServerLevel level = server.overworld();
      ArrayList<BlockPos> cells = new ArrayList();

      for (int x = plan.shaftX - 1; x <= plan.shaftX; x++) {
         for (int z = plan.shaftZ - 7; z <= plan.shaftZ - 6; z++) {
            for (int y = plan.roomFloor - 1; y <= plan.roomFloor; y++) {
               if (plan.hatch(x, y, z)) {
                  cells.add(new BlockPos(x, y, z));
               }
            }
         }
      }

      ArrayList<BlockState> states = new ArrayList();

      for (BlockPos pos : cells) {
         states.add(open ? plan.state(pos.getX(), pos.getY(), pos.getZ(), true, gateOpen) : ColiseoBuilder.Snapshot.at(level, plan, backup, pos));
      }

      if (!open) {
         for (ServerPlayer player : level.players()) {
            BlockPos b = player.blockPosition();
            if (b.getY() >= plan.roomFloor - 2
               && b.getY() <= plan.roomFloor + 1
               && b.getX() >= plan.shaftX - 1
               && b.getX() <= plan.shaftX
               && b.getZ() >= plan.shaftZ - 7
               && b.getZ() <= plan.shaftZ - 6) {
               P.teleportTo(player, level, player.getX(), plan.roomFloor + 1, player.getZ(), Set.of(), player.getYRot(), player.getXRot(), true);
            }
         }
      }

      for (int i = 0; i < cells.size(); i++) {
         level.setBlock((BlockPos)cells.get(i), (BlockState)states.get(i), 3);
      }

      hatchOpen = open;
      save();
      double cx = plan.shaftX;
      double cy = plan.roomFloor + 1;
      double cz = plan.shaftZ - 6;
      level.playSound(null, cx, cy, cz, open ? SoundEvents.PISTON_CONTRACT : SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.5F, 0.6F);
      level.playSound(null, cx, cy, cz, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.5F);
      level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, cy, cz, 8, 0.6, 0.1, 0.6, 0.01);
      return open ? "Entrada secreta abierta." : "Entrada secreta cerrada.";
   }

   public static String gate(boolean open) {
      if (!ready()) {
         throw new IllegalArgumentException("El coliseo no está construido.");
      }

      if (gateOpen == open) {
         return open ? "El portón ya está abierto." : "El portón ya está cerrado.";
      }

      setGate(server.overworld(), open);
      gateOpen = open;
      save();
      BlockPos f = plan.floor;
      server.overworld()
         .playSound(
            null, f.getX(), f.getY() + 3, f.getZ() - 42, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 2.0F, 0.5F
         );
      return open ? "Portón abierto." : "Portón cerrado.";
   }

   private static void setGate(ServerLevel level, boolean open) {
      BlockPos f = plan.floor;
      MutableBlockPos p = new MutableBlockPos();
      ArrayList<BlockPos> bars = new ArrayList();

      for (int x = f.getX() - 5; x <= f.getX() + 5; x++) {
         for (int z = f.getZ() - 44; z <= f.getZ() + 44; z++) {
            for (int y = f.getY() + 1; y <= f.getY() + 11; y++) {
               if (plan.gate(x, y, z)) {
                  level.setBlock(p.set(x, y, z), open ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState(), 3);
                  bars.add(p.immutable());
               }
            }
         }
      }

      if (!open) {
         for (BlockPos pos : bars) {
            level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), 3);
         }
      }
   }

   static List<ChunkPos> chunks(ColiseoPlan plan) {
      ArrayList<ChunkPos> list = new ArrayList();

      for (int cz = plan.minZ() >> 4; cz <= plan.maxZ() >> 4; cz++) {
         for (int cx = plan.minX() >> 4; cx <= plan.maxX() >> 4; cx++) {
            boolean any = false;

            for (int i = 0; i < 256 && !any; i++) {
               any = plan.columnRange((cx << 4) + (i & 15), (cz << 4) + (i >> 4)) != null;
            }

            if (any) {
               list.add(new ChunkPos(cx, cz));
            }
         }
      }

      return list;
   }

   private static void tick(MinecraftServer s) {
      if (s == server && job != null) {
         try {
            step();
         } catch (RuntimeException e) {
            release();
            job = null;
            status = "blocked";
            error = "Obra detenida: " + e.getMessage();
            save();
            notifyAdmins(error);
         }
      }
   }

   private static void step() {
      ColiseoBuilder.Job current = job;
      ServerLevel level = current.level;
      ChunkPos chunk = current.position();
      if (!current.loaded) {
         P.addTicketWithRadius(level.getChunkSource(), TICKET, chunk, 1);
         current.loaded = true;
         level.getChunk(chunk.x, chunk.z);
         ColiseoBuilder.Snapshot.capture(level, plan, backup, chunk);
         if (current.mode == ColiseoBuilder.Mode.RESTORE) {
            current.restored = ColiseoBuilder.Snapshot.read(level, plan, backup, chunk);
         } else {
            ColiseoBuilder.Snapshot.emptyContainers(level, plan, chunk);
         }

         current.column = 0;
         current.y = Integer.MIN_VALUE;
      } else {
         int scanned = 0;
         int written = 0;
         MutableBlockPos p = new MutableBlockPos();
         int index = 0;

         for (int column = 0; column < 256; column++) {
            int x = chunk.getMinBlockX() + (column & 15);
            int z = chunk.getMinBlockZ() + (column >> 4);
            int[] range = plan.columnRange(x, z);
            if (range != null) {
               if (column < current.column) {
                  index += range[1] - range[0] + 1;
               } else {
                  int start = column == current.column && current.y != Integer.MIN_VALUE ? current.y : range[0];
                  index += start - range[0];

                  for (int y = start; y <= range[1]; index++) {
                     if (scanned >= 4000 || written >= 600) {
                        current.column = column;
                        current.y = y;
                        report(current);
                        return;
                     }

                     scanned++;
                     if (plan.contains(x, y, z)) {
                        p.set(x, y, z);
                        BlockState target = current.mode == ColiseoBuilder.Mode.BUILD ? plan.state(x, y, z, false, false) : current.restored.state(index);
                        if (target != null) {
                           BlockState old = level.getBlockState(p);
                           if (!old.equals(target)) {
                              level.setBlock(p, target, 2);
                              written++;
                              if (current.mode == ColiseoBuilder.Mode.RESTORE) {
                                 CompoundTag data = (CompoundTag)current.restored.entities.get(p.asLong());
                                 if (data != null) {
                                    BlockEntity restored = BlockEntity.loadStatic(p.immutable(), target, data, level.registryAccess());
                                    if (restored != null) {
                                       level.setBlockEntity(restored);
                                       restored.setChanged();
                                    }
                                 }
                              }
                           }
                        }
                     }

                     y++;
                  }
               }
            }
         }

         release();
         current.loaded = false;
         current.restored = null;
         current.chunk++;
         current.column = 0;
         current.y = Integer.MIN_VALUE;
         if (current.chunk < current.chunks.size()) {
            save();
            report(current);
         } else {
            finish(current);
         }
      }
   }

   private static void finish(ColiseoBuilder.Job current) {
      ServerLevel level = current.level;
      job = null;
      error = "";
      if (current.mode == ColiseoBuilder.Mode.BUILD) {
         BlockPos f = plan.floor;
         MutableBlockPos p = new MutableBlockPos();

         for (int x = plan.shaftX - 5; x <= plan.shaftX + 5; x++) {
            for (int z = plan.shaftZ - 5; z <= plan.shaftZ + 5; z++) {
               for (int y = f.getY() - 2; y <= f.getY(); y++) {
                  if (plan.pool(x, y, z)) {
                     level.setBlock(p.set(x, y, z), Blocks.WATER.defaultBlockState(), 3);
                  }
               }
            }
         }

         setGate(level, false);
         hatchOpen = false;
         gateOpen = false;
         status = "ready";
         notifyAdmins("Coliseo terminado. La entrada y el portón están cerrados: /coliseo entrada abrir, /coliseo porton abrir.");
      } else {
         status = "none";
         plan = null;
         backup = "";
         hatchOpen = false;
         gateOpen = false;
         notifyAdmins("Coliseo quitado: el terreno volvió a como estaba.");
      }

      level.getChunkSource().save(false);
      save();
      watchers.clear();
   }

   private static void report(ColiseoBuilder.Job current) {
      int percent = progress() / 10 * 10;
      if (percent != current.lastPercent) {
         current.lastPercent = percent;
         if (percent > 0) {
            notifyAdmins(status());
         }
      }
   }

   private static void release() {
      if (job != null && job.loaded) {
         P.removeTicketWithRadius(job.level.getChunkSource(), TICKET, job.position(), 1);
      }
   }

   private static void notifyAdmins(String message) {
      if (server != null) {
         server.sendSystemMessage(Component.literal("[Coliseo] " + message));
      }
   }

   private static Path path() {
      return server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/coliseo-v1.json");
   }

   private static void load(MinecraftServer s) {
      server = s;
      job = null;
      plan = null;
      status = "none";
      backup = "";
      error = "";
      hatchOpen = false;
      gateOpen = false;
      watchers.clear();
      if (Files.exists(path(), new LinkOption[0])) {
         try {
            JsonObject d = JsonParser.parseString(Files.readString(path())).getAsJsonObject();
            status = d.get("status").getAsString();
            backup = d.get("backup").getAsString();
            hatchOpen = d.get("hatch").getAsBoolean();
            gateOpen = d.get("gate").getAsBoolean();
            error = d.has("error") ? d.get("error").getAsString() : "";
            if (d.has("x")) {
               plan = new ColiseoPlan(new BlockPos(d.get("x").getAsInt(), d.get("y").getAsInt(), d.get("z").getAsInt()), d.get("room").getAsInt());
            }

            if (plan != null && (status.equals("BUILD") || status.equals("RESTORE"))) {
               job = new ColiseoBuilder.Job(ColiseoBuilder.Mode.valueOf(status), s.overworld(), d.get("chunk").getAsInt());
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo cargar el estado del coliseo", e);
         }
      }
   }

   private static void save() {
      if (server != null) {
         try {
            JsonObject d = new JsonObject();
            d.addProperty("status", status);
            d.addProperty("backup", backup);
            d.addProperty("hatch", hatchOpen);
            d.addProperty("gate", gateOpen);
            d.addProperty("error", error);
            d.addProperty("chunk", job == null ? 0 : job.chunk);
            if (plan != null) {
               d.addProperty("x", plan.floor.getX());
               d.addProperty("y", plan.floor.getY());
               d.addProperty("z", plan.floor.getZ());
               d.addProperty("room", plan.roomFloor);
            }

            Files.createDirectories(path().getParent(), new FileAttribute[0]);
            Path tmp = path().resolveSibling("coliseo-v1.json.tmp");
            Files.writeString(tmp, new GsonBuilder().setPrettyPrinting().create().toJson(d), new OpenOption[0]);

            try {
               Files.move(tmp, path(), new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(tmp, path(), new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar el estado del coliseo", e);
         }
      }
   }

   private interface Action {
      String run() throws Exception;
   }

   private static final class Job {
      final ColiseoBuilder.Mode mode;
      final ServerLevel level;
      final List<ChunkPos> chunks;
      int chunk;
      int column;
      int y = Integer.MIN_VALUE;
      int lastPercent = -1;
      boolean loaded;
      ColiseoBuilder.Snapshot restored;

      Job(ColiseoBuilder.Mode mode, ServerLevel level, int chunk) {
         this.mode = mode;
         this.level = level;
         this.chunk = chunk;
         this.chunks = ColiseoBuilder.chunks(ColiseoBuilder.plan);
      }

      ChunkPos position() {
         return (ChunkPos)this.chunks.get(this.chunk);
      }
   }

   private enum Mode {
      BUILD,
      RESTORE;
   }

   static final class Snapshot {
      final BlockState[] palette;
      final int[] indices;
      final Map<Long, CompoundTag> entities;

      Snapshot(BlockState[] palette, int[] indices, Map<Long, CompoundTag> entities) {
         this.palette = palette;
         this.indices = indices;
         this.entities = entities;
      }

      BlockState state(int index) {
         return this.palette[this.indices[index]];
      }

      private static Path path(ServerLevel level, String id, ChunkPos chunk) {
         UUID.fromString(id);
         return level.getServer()
            .getWorldPath(LevelResource.ROOT)
            .resolve("hombrosafio/coliseo-snapshots")
            .resolve(id)
            .resolve("c_" + chunk.x + "_" + chunk.z + ".nbt");
      }

      static void capture(ServerLevel level, ColiseoPlan plan, String id, ChunkPos chunk) {
         Path file = path(level, id, chunk);
         if (!Files.exists(file, new LinkOption[0])) {
            LinkedHashMap<BlockState, Integer> palette = new LinkedHashMap();
            palette.put(Blocks.AIR.defaultBlockState(), 0);
            ArrayList<Integer> states = new ArrayList();
            ListTag entities = new ListTag();
            MutableBlockPos p = new MutableBlockPos();

            for (int column = 0; column < 256; column++) {
               int x = chunk.getMinBlockX() + (column & 15);
               int z = chunk.getMinBlockZ() + (column >> 4);
               int[] range = plan.columnRange(x, z);
               if (range != null) {
                  for (int y = range[0]; y <= range[1]; y++) {
                     if (!plan.contains(x, y, z)) {
                        states.add(0);
                     } else {
                        BlockState state = level.getBlockState(p.set(x, y, z));
                        states.add((Integer)palette.computeIfAbsent(state, s -> palette.size()));
                        BlockEntity entity = level.getBlockEntity(p);
                        if (entity != null) {
                           CompoundTag tag = new CompoundTag();
                           tag.putLong("Pos", p.asLong());
                           tag.put("Data", entity.saveWithFullMetadata(level.registryAccess()));
                           entities.add(tag);
                        }
                     }
                  }
               }
            }

            CompoundTag tag = new CompoundTag();
            tag.putInt("Version", 1);
            tag.putLong("Seed", level.getSeed());
            tag.putIntArray("Plan", new int[]{plan.floor.getX(), plan.floor.getY(), plan.floor.getZ(), plan.roomFloor});
            tag.putIntArray("Chunk", new int[]{chunk.x, chunk.z});
            ListTag list = new ListTag();
            palette.keySet().forEach(s -> list.add(NbtUtils.writeBlockState(s)));
            tag.put("Palette", list);
            tag.putIntArray("States", states.stream().mapToInt(Integer::intValue).toArray());
            tag.put("Entities", entities);
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");

            try {
               Files.createDirectories(file.getParent(), new FileAttribute[0]);
               NbtIo.writeCompressed(tag, temp);

               try {
                  Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE});
               } catch (AtomicMoveNotSupportedException e) {
                  Files.move(temp, file, new CopyOption[0]);
               }
            } catch (Exception e) {
               throw new IllegalStateException("No se pudo guardar la copia del chunk " + chunk, e);
            }
         }
      }

      static ColiseoBuilder.Snapshot read(ServerLevel level, ColiseoPlan plan, String id, ChunkPos chunk) {
         try {
            CompoundTag d = NbtIo.readCompressed(path(level, id, chunk), NbtAccounter.create(67108864L));
            if (P.getIntOr(d, "Version", 0) == 1
               && P.getLongOr(d, "Seed", 0L) == level.getSeed()
               && Arrays.equals((int[])d.getIntArray("Plan").orElseThrow(), new int[]{plan.floor.getX(), plan.floor.getY(), plan.floor.getZ(), plan.roomFloor})
               && Arrays.equals((int[])d.getIntArray("Chunk").orElseThrow(), new int[]{chunk.x, chunk.z})) {
               ListTag entries = P.getListOrEmpty(d, "Palette");
               BlockState[] palette = new BlockState[entries.size()];
               int n = 0;

               for (Tag entry : entries) {
                  if (!(entry instanceof CompoundTag t)) {
                     throw new IllegalStateException("paleta inválida");
                  }

                  palette[n++] = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK), t);
               }

               int[] indices = (int[])d.getIntArray("States").orElseThrow();

               for (int i : indices) {
                  if (i < 0 || i >= palette.length) {
                     throw new IllegalStateException("índice inválido");
                  }
               }

               HashMap<Long, CompoundTag> entities = new HashMap();

               for (Tag entry : P.getListOrEmpty(d, "Entities")) {
                  if (entry instanceof CompoundTag t) {
                     entities.put(P.getLongOr(t, "Pos", 0L), P.getCompoundOrEmpty(t, "Data"));
                  }
               }

               return new ColiseoBuilder.Snapshot(palette, indices, entities);
            } else {
               throw new IllegalStateException("la copia es de otra obra");
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer la copia del chunk " + chunk + ": " + e.getMessage(), e);
         }
      }

      static BlockState at(ServerLevel level, ColiseoPlan plan, String id, BlockPos pos) {
         ChunkPos chunk = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
         ColiseoBuilder.Snapshot copy = read(level, plan, id, chunk);
         int index = 0;

         for (int column = 0; column < 256; column++) {
            int x = chunk.getMinBlockX() + (column & 15);
            int z = chunk.getMinBlockZ() + (column >> 4);
            int[] range = plan.columnRange(x, z);
            if (range != null) {
               if (x == pos.getX() && z == pos.getZ()) {
                  return copy.state(index + pos.getY() - range[0]);
               }

               index += range[1] - range[0] + 1;
            }
         }

         throw new IllegalStateException("La posición " + pos.toShortString() + " no está en la copia");
      }

      static void emptyContainers(ServerLevel level, ColiseoPlan plan, ChunkPos chunk) {
         for (BlockEntity entity : List.copyOf(level.getChunk(chunk.x, chunk.z).getBlockEntities().values())) {
            BlockPos pos = entity.getBlockPos();
            if (entity instanceof Container container && plan.contains(pos.getX(), pos.getY(), pos.getZ())) {
               container.clearContent();
            }
         }
      }
   }
}
