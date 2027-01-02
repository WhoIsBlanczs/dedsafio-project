package ar.hombrosafio.dungeon;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.entity.projectile.AbstractArrow;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.ModerationAudit;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.dungeon.CryptLayout.Room;
import ar.hombrosafio.dungeon.CryptLayout.Spawn;
import ar.hombrosafio.dungeon.DungeonData.Instance;
import ar.hombrosafio.dungeon.DungeonData.Stage;
import ar.hombrosafio.gulag.Gulag;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Difficulty;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;

public final class Dungeons {
   public static final int MAX_SCANS = 6000;
   public static final int MAX_WRITES = 800;
   private static final long NANOS = 7000000L;
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static final TicketType BUILD_TICKET = (TicketType)Registry.register(
      BuiltInRegistries.TICKET_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "dungeon_build"), new TicketType(80L, 14)
   );
   private static MinecraftServer server;
   private static Path file;
   private static DungeonData data = new DungeonData();
   private static final Map<UUID, Dungeons.MobRef> mobs = new HashMap();
   private static final Map<Dungeons.ChestKey, Dungeons.ChestRef> chests = new HashMap();
   private static final Map<String, ServerBossEvent> bars = new HashMap();
   private static int clock;

   private Dungeons() {
   }

   public static boolean admin(CommandSourceStack source) {
      return AuthManager.isConsoleSource(source)
         || source.getEntity() instanceof ServerPlayer p
            && AuthManager.getInstance().isAuthenticated(p)
            && P.permissions(source).hasPermission(Permissions.COMMANDS_GAMEMASTER);
   }

   public static DungeonData data() {
      return data;
   }

   public static void register() {
      DungeonCreatures.register();
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(d, r, e) -> DungeonCommands.register(d));
      ServerLifecycleEvents.SERVER_STARTED.register(Dungeons::load);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> {
         if (s == server) {
            save();

            for (Instance i : data.instances.values()) {
               release(i);
            }
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         server = null;
         file = null;
         data = new DungeonData();
         mobs.clear();
         chests.clear();
         bars.values().forEach(ServerBossEvent::removeAllPlayers);
         bars.clear();
         DungeonMobs.clear();
      });
      ServerTickEvents.END_SERVER_TICK.register(Dungeons::tick);
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (P.entityTags(entity).contains("hs_crypt_member")) {
            for (String tag : P.entityTags(entity)) {
               if (tag.startsWith("hs_crypt_instance_")) {
                  Instance owner = (Instance)data.instances.get(tag.substring("hs_crypt_instance_".length()));
                  if (owner != null && (owner.stage == Stage.CANCELLED || owner.stage == Stage.RETIRED || owner.dead.contains(entity.getUUID().toString()))) {
                     entity.discard();
                     return;
                  }
               }
            }
         }

         if (entity instanceof AbstractArrow arrow && arrow.getOwner() != null && P.entityTags(arrow.getOwner()).contains("hs_crypt_role_archer")) {
            arrow.setBaseDamage(DungeonMobs.beforeDifficulty(level, 22.0F) / Math.max(0.1, arrow.getDeltaMovement().length()));
            arrow.setCritArrow(false);
            arrow.pickup = Pickup.DISALLOWED;
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         Dungeons.MobRef ref = (Dungeons.MobRef)mobs.get(entity.getUUID());
         if (ref != null && ref.instance.stage != Stage.CANCELLED && ref.instance.stage != Stage.RETIRED) {
            ref.instance.dead.add(entity.getUUID().toString());
            save();
         }
      });
   }

   private static void load(MinecraftServer s) {
      server = s;
      clock = 0;
      data = new DungeonData();
      file = s.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/dungeons.json");

      try {
         if (Files.exists(file, new LinkOption[0])) {
            data = (DungeonData)JSON.fromJson(Files.readString(file), DungeonData.class);
         }

         if (data == null || data.instances == null) {
            throw new IllegalStateException("Registro de dungeons inválido");
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo abrir el registro de dungeons; se preservó el archivo", e);
      }

      rebuildIndex();
   }

   private static void rebuildIndex() {
      mobs.clear();
      chests.clear();

      for (Instance i : data.instances.values()) {
         if (i.stage == Stage.SPAWN) {
            i.spawnCursor = 0;
         }

         if (i.dead == null) {
            i.dead = new HashSet();
         }

         if (i.loot == null) {
            i.loot = new HashSet();
         }

         if (i.stage != Stage.RETIRED && i.stage != Stage.CANCELLED) {
            for (Spawn spawn : i.layout().spawns) {
               mobs.put(i.mobId(spawn), new Dungeons.MobRef(i, spawn));
            }

            for (Room room : i.layout().rooms) {
               if (!room.stairs() && !room.entrance()) {
                  chests.put(new Dungeons.ChestKey(i.dimension, i.origin().offset(room.chest()).asLong()), new Dungeons.ChestRef(i, room.id()));
               }
            }
         }
      }
   }

   public static void save() {
      if (file != null) {
         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path temp = file.resolveSibling("dungeons.json.tmp");
            FileChannel out = FileChannel.open(
               temp, new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE}
            );

            try {
               ByteBuffer b = ByteBuffer.wrap(JSON.toJson(data).getBytes(StandardCharsets.UTF_8));

               while (b.hasRemaining()) {
                  out.write(b);
               }

               out.force(true);
            } catch (Throwable var6) {
               if (out != null) {
                  try {
                     out.close();
                  } catch (Throwable var4) {
                     var6.addSuppressed(var4);
                  }
               }

               throw var6;
            }

            if (out != null) {
               out.close();
            }

            try {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar la dungeon", e);
         }
      }
   }

   public static String generate(CommandSourceStack source, BlockPos origin, long seed) {
      if (!admin(source)) {
         throw new IllegalArgumentException("Necesitás OP y una sesión iniciada.");
      }

      if (server != source.getServer()) {
         throw new IllegalStateException("El servidor todavía no está listo.");
      }

      ServerLevel level = source.getLevel();
      if (level.getDifficulty() == Difficulty.PEACEFUL) {
         throw new IllegalArgumentException("Elegí dificultad fácil, normal o difícil antes de generar enemigos de dungeon.");
      }

      if (!Level.END.equals(level.dimension()) && !Gulag.inMap(level)) {
         if (data.instances.values().stream().anyMatch(Instance::generating)) {
            throw new IllegalArgumentException("Ya hay una dungeon en construcción. Usá /dungeon estado.");
         }

         BlockPos max = origin.offset(160, 60, 160);
         if (!level.isOutsideBuildHeight(origin)
            && !level.isOutsideBuildHeight(max)
            && level.getWorldBorder().isWithinBounds(origin)
            && level.getWorldBorder().isWithinBounds(max)) {
            for (Instance previous : data.instances.values()) {
               if (previous.dimension.equals(level.dimension().location().toString())
                  && previous.stage != Stage.RETIRED
                  && previous.stage != Stage.CANCELLED
                  && origin.getX() < previous.x + 161
                  && max.getX() >= previous.x
                  && origin.getZ() < previous.z + 161
                  && max.getZ() >= previous.z
                  && origin.getY() < previous.y + 61
                  && max.getY() >= previous.y) {
                  throw new IllegalArgumentException("El volumen se superpone con la dungeon " + previous.id + ". Elegí otra posición o retirala antes.");
               }
            }

            Instance i = new Instance();

            do {
               i.id = UUID.randomUUID().toString().substring(0, 8);
            } while (data.instances.containsKey(i.id));

            i.x = origin.getX();
            i.y = origin.getY();
            i.z = origin.getZ();
            i.seed = seed;
            i.layoutVersion = 2;
            i.dimension = level.dimension().location().toString();
            i.creator = source.getTextName();
            if (!i.layout().connected()) {
               throw new IllegalStateException("El plano no está conectado");
            }

            data.instances.put(i.id, i);
            rebuildIndex();
            save();
            ModerationAudit.action(source, "dungeon generar cripta " + seed + " " + origin.toShortString() + " id=" + i.id);
            return "Cripta "
               + i.id
               + ": reemplazando TODOS los bloques de "
               + origin.toShortString()
               + " hasta "
               + max.toShortString()
               + ". Consultá /dungeon estado. Semilla: "
               + seed;
         } else {
            throw new IllegalArgumentException("El volumen de 161 × 61 × 161 debe quedar dentro de la altura y los bordes del mundo.");
         }
      } else {
         throw new IllegalArgumentException("No generes dungeons en el End ni sobre el mapa del gulag.");
      }
   }

   public static boolean lockedChest(Level level, BlockPos pos) {
      return false;
   }

   public static boolean guardian(Entity entity) {
      return entity != null && P.entityTags(entity).contains("hs_crypt_guardian");
   }

   public static boolean building(Level level, BlockPos pos) {
      return data.instances.values().stream().anyMatch(i -> i.generating() && i.dimension.equals(level.dimension().location().toString()) && i.contains(pos));
   }

   public static Instance instance(String id) {
      Instance i = (Instance)data.instances.get(id);
      if (i == null) {
         throw new IllegalArgumentException("Dungeon desconocida. Usá /dungeon lista.");
      } else {
         return i;
      }
   }

   public static String status() {
      return data.instances.isEmpty()
         ? "No hay dungeons. /dungeon generar cripta <semilla> [x y z]"
         : String.join(
            "\n",
            data.instances
               .values()
               .stream()
               .map(
                  i -> i.id
                     + " · "
                     + i.stage
                     + " · "
                     + progress(i)
                     + "% · "
                     + i.dimension
                     + " · "
                     + i.x
                     + " "
                     + i.y
                     + " "
                     + i.z
                     + " · "
                     + i.dead.size()
                     + "/"
                     + i.layout().spawns.size()
                     + " enemigos vencidos"
               )
               .toList()
         );
   }

   private static String stageName(Instance i) {
      return switch (i.stage) {
         case SHELL -> "Sellando perímetro";
         case CLEAR -> "Vaciando volumen";
         case BUILD -> "Construyendo salas";
         case DECORATE -> "Colocando cofres";
         case SPAWN -> i.spawnCursor < i.layout().spawns.size()
            ? "Creando enemigos"
            : "Guardando " + i.commitCursor + "/" + i.chunksWide() * i.chunksDeep() + " chunks";
         case READY -> "Lista";
         case CANCELLED -> "Cancelada";
         case RETIRED -> "Retirada";
         default -> throw new MatchException(null, null);
      };
   }

   private static int progress(Instance i) {
      int total = 1581181;

      return switch (i.stage) {
         case SHELL -> 1;
         case CLEAR -> 5 + i.cursor * 40 / total;
         case BUILD -> 45 + i.cursor * 45 / total;
         case DECORATE -> 91;
         case SPAWN -> 92 + i.spawnCursor * 7 / Math.max(1, i.layout().spawns.size());
         default -> 100;
      };
   }

   public static String retire(CommandSourceStack source, String id) {
      if (!admin(source)) {
         throw new IllegalArgumentException("Sin permiso");
      }

      Instance i = instance(id);
      i.stage = i.generating() ? Stage.CANCELLED : Stage.RETIRED;
      save();
      ServerLevel level = i.level(server);
      if (level != null) {
         for (Spawn spawn : i.layout().spawns) {
            Entity e = level.getEntity(i.mobId(spawn));
            if (e != null) {
               e.discard();
            }
         }
      }

      release(i);
      ServerBossEvent bar = (ServerBossEvent)bars.remove(id);
      if (bar != null) {
         bar.removeAllPlayers();
      }

      rebuildIndex();
      ModerationAudit.action(source, "dungeon retirar " + id);
      return "Dungeon retirada. Se detuvo la construcción y se quitaron sus enemigos cargados; la estructura queda en el mundo y no se entregó loot pendiente.";
   }

   private static void tick(MinecraftServer s) {
      if (s == server) {
         clock++;

         for (Instance i : List.copyOf(data.instances.values())) {
            ServerLevel level = i.level(s);
            if (level != null) {
               if (i.generating()) {
                  try {
                     evacuate(level, i);
                     buildTick(level, i);
                  } catch (RuntimeException e) {
                     System.err.println("[Dungeon " + i.id + "] construcción pausada: " + e.getMessage());
                  }
               } else if (i.stage == Stage.READY && clock % 10 == 0) {
                  for (Spawn spawn : i.layout().spawns) {
                     Entity e = level.getEntity(i.mobId(spawn));
                     if (e instanceof Mob mob) {
                        if (!i.dead.contains(e.getUUID().toString())) {
                           DungeonMobs.tick(level, i, spawn, DungeonMobs.upgradeAppearance(level, i, spawn, mob));
                        } else if (mob.isAlive()) {
                           mob.discard();
                        }
                     }
                  }

                  updateBar(level, i);
                  if (clock % 100 == 0) {
                     for (Room room : i.layout().rooms) {
                        if (!room.stairs() && !room.entrance() && !i.loot.contains(room.id())) {
                           fillLoot(i, room.id());
                        }
                     }
                  }
               } else if ((i.stage == Stage.RETIRED || i.stage == Stage.CANCELLED) && clock % 100 == 0) {
                  for (Spawn spawn : i.layout().spawns) {
                     Entity e = level.getEntity(i.mobId(spawn));
                     if (e != null) {
                        e.discard();
                     }
                  }
               }
            }
         }

         if (clock % 100 == 0 && data.instances.values().stream().anyMatch(Instance::generating)) {
            save();
         }
      }
   }

   private static void evacuate(ServerLevel level, Instance i) {
      for (ServerPlayer p : level.players()) {
         if (i.contains(p.blockPosition())) {
            p.closeContainer();
            int x = i.x + 80;
            int z = i.z - 5;
            level.getChunk(x >> 4, z >> 4);
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            y = Math.clamp(y + 1, P.getMinY(level) + 2, P.getMaxY(level) - 3);
            P.teleportTo(p, level, x + 0.5, y, z + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
            P.sendOverlayMessage(p, Component.literal("§6Zona en obras: esperá a que termine la cripta."));
         }
      }
   }

   private static boolean loadChunks(ServerLevel level, Instance i) {
      int wide = i.chunksWide();
      int total = wide * i.chunksDeep();
      if (clock % 20 == 0) {
         for (int n = 0; n < i.chunkCursor; n++) {
            P.addTicketWithRadius(level.getChunkSource(), BUILD_TICKET, new ChunkPos((i.x >> 4) + n % wide, (i.z >> 4) + n / wide), 1);
         }
      }

      if (i.chunkCursor < total) {
         ChunkPos pos = new ChunkPos((i.x >> 4) + i.chunkCursor % wide, (i.z >> 4) + i.chunkCursor / wide);
         P.addTicketWithRadius(level.getChunkSource(), BUILD_TICKET, pos, 1);
         level.getChunk(pos.x, pos.z);
         i.chunkCursor++;
         return false;
      } else {
         return ++i.warmup >= 4;
      }
   }

   public static void buildTick(ServerLevel level, Instance i) {
      if (i.generating()) {
         if (loadChunks(level, i)) {
            int volume = 1581181;
            if (i.stage == Stage.DECORATE) {
               if (i.decorCursor < i.layout().rooms.size()) {
                  Room room = (Room)i.layout().rooms.get(i.decorCursor++);
                  if (!room.stairs() && !room.entrance()) {
                     BlockPos pos = i.origin().offset(room.chest());
                     set(level, i, pos, Blocks.CHEST.defaultBlockState());
                     fillLoot(i, room.id());
                  }
               } else {
                  i.stage = Stage.SPAWN;
                  save();
               }
            } else if (i.stage == Stage.SPAWN) {
               if (i.spawnCursor < i.layout().spawns.size()) {
                  Spawn spawn = (Spawn)i.layout().spawns.get(i.spawnCursor);
                  UUID uuid = i.mobId(spawn);
                  if (!i.dead.contains(uuid.toString()) && level.getEntity(uuid) == null) {
                     Mob mob = DungeonMobs.create(level, i, spawn);
                     if (!level.addFreshEntity(mob)) {
                        throw new IllegalStateException("No se pudo añadir " + spawn.role());
                     }
                  }

                  i.spawnCursor++;
               } else {
                  if (!DungeonCommit.tick(level, i)) {
                     return;
                  }

                  i.stage = Stage.READY;
                  save();
                  release(i);

                  for (ServerPlayer p : level.players()) {
                     if (p.distanceToSqr(i.x + 80, i.y + 20, i.z + 80) < 57600.0) {
                        p.sendSystemMessage(
                           Component.literal(
                              "§6Cripta del Coloso "
                                 + i.id
                                 + " lista: tres niveles, "
                                 + i.layout().spawns.size()
                                 + " enemigos y tesoros. Entrada: "
                                 + (i.x + 80)
                                 + " "
                                 + (i.y + 1)
                                 + " "
                                 + i.z
                           )
                        );
                     }
                  }
               }
            } else {
               int scans = 0;
               int writes = 0;
               long start = System.nanoTime();

               while (i.cursor < volume && scans++ < 6000 && writes < 800 && System.nanoTime() - start < 7000000L) {
                  int n = i.cursor;
                  int x = n % 161;
                  int z = n / 161 % 161;
                  int y = n / 25921;
                  boolean boundary = x == 0 || x == 160 || z == 0 || z == 160 || y == 0 || y == 60;
                  if ((i.stage != Stage.SHELL || boundary) && (i.stage != Stage.CLEAR || !boundary)) {
                     BlockState target = i.stage == Stage.CLEAR ? Blocks.AIR.defaultBlockState() : i.layout().block(x, y, z);
                     if (set(level, i, i.origin().offset(x, y, z), target)) {
                        writes++;
                     }

                     i.cursor++;
                  } else {
                     i.cursor++;
                  }
               }

               if (i.cursor == volume) {
                  i.cursor = 0;

                  i.stage = switch (i.stage) {
                     case SHELL -> Stage.CLEAR;
                     case CLEAR -> Stage.BUILD;
                     default -> Stage.DECORATE;
                  };
                  save();
               }
            }
         }
      }
   }

   private static boolean set(ServerLevel level, Instance i, BlockPos pos, BlockState target) {
      return level.getBlockState(pos).equals(target) ? false : (Boolean)DungeonEdits.run(level, i, () -> {
         if (level.getBlockEntity(pos) != null) {
            level.removeBlockEntity(pos);
         }

         if (!level.setBlock(pos, target, 818)) {
            throw new IllegalStateException("No se pudo reemplazar " + pos.toShortString());
         } else {
            return true;
         }
      });
   }

   private static void release(Instance i) {
      ServerLevel level = server == null ? null : i.level(server);
      if (level != null) {
         int width = i.chunksWide();

         for (int n = 0; n < i.chunkCursor; n++) {
            P.removeTicketWithRadius(level.getChunkSource(), BUILD_TICKET, new ChunkPos((i.x >> 4) + n % width, (i.z >> 4) + n / width), 1);
         }

         i.chunkCursor = 0;
      }
   }

   private static void fillLoot(Instance i, int roomId) {
      if (!i.loot.contains(roomId)) {
         ServerLevel level = i.level(server);
         if (level != null) {
            Room room = (Room)i.layout().rooms.get(roomId);
            BlockPos pos = i.origin().offset(room.chest());
            if (level.hasChunkAt(pos)) {
               i.loot.add(roomId);
               save();
               if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                  chest.clearContent();
                  name(chest, room.boss() ? "Tesoro del Custodio" : "Tesoro de la cripta");
                  List<ItemStack> rewards = DungeonLoot.scatter(
                     DungeonLoot.roll(level, i.seed + roomId * 91271L, room.floor(), room.boss()), i.seed + roomId * 91271L, room.boss()
                  );
                  ArrayList<Integer> slots = new ArrayList();

                  for (int n = 0; n < 27; n++) {
                     slots.add(n);
                  }

                  Collections.shuffle(slots, new Random(i.seed ^ roomId));

                  for (int n = 0; n < Math.min(rewards.size(), 27); n++) {
                     chest.setItem((Integer)slots.get(n), (ItemStack)rewards.get(n));
                  }

                  chest.setChanged();
               }
            }
         }
      }
   }

   private static void name(ChestBlockEntity chest, String name) {
      ItemStack stack = new ItemStack(Items.CHEST);
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
      chest.applyComponentsFromItemStack(stack);
   }

   private static void updateBar(ServerLevel level, Instance i) {
      Spawn spawn = (Spawn)i.layout().spawns.stream().filter(s -> s.role().equals("guardian")).findFirst().orElseThrow();
      Entity entity = level.getEntity(i.mobId(spawn));
      ServerBossEvent bar = (ServerBossEvent)bars.computeIfAbsent(
         i.id, key -> new ServerBossEvent(Component.literal("Custodio del Coloso"), BossBarColor.YELLOW, BossBarOverlay.PROGRESS)
      );
      if (entity instanceof Mob mob && mob.isAlive() && !i.dead.contains(mob.getUUID().toString())) {
         List<ServerPlayer> viewers = level.players()
            .stream()
            .filter(px -> px.distanceToSqr(mob) < 2025.0 && AuthManager.getInstance().isAuthenticated(px))
            .toList();

         for (ServerPlayer previous : List.copyOf(bar.getPlayers())) {
            if (!viewers.contains(previous)) {
               bar.removePlayer(previous);
            }
         }

         bar.setProgress(mob.getHealth() / mob.getMaxHealth());

         for (ServerPlayer p : viewers) {
            bar.addPlayer(p);
         }
      } else {
         bar.removeAllPlayers();
      }
   }

   private record ChestKey(String dimension, long pos) {
   }

   private record ChestRef(Instance instance, int room) {
   }

   private record MobRef(Instance instance, Spawn spawn) {
   }
}
