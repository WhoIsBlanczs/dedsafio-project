package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.RedDisasters;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import ar.hombrosafio.jurasico.JurassicExcavation.Build;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

public final class JurassicTravel {
   private static final List<JurassicTravel.Link> LINKS = new ArrayList();
   private static final Map<UUID, Long> COOLDOWN = new HashMap();
   private static final Map<UUID, JurassicTravel.Link> WAITING = new HashMap();
   private static final Map<UUID, MobEffectInstance> ACCESS_BLINDNESS = new HashMap();
   private static final Map<JurassicTravel.Link, JurassicTravel.Preparation> JOBS = new LinkedHashMap();
   private static final Map<JurassicTravel.Link, JurassicTravel.Deepening> DEEPENINGS = new LinkedHashMap();
   private static final Map<JurassicTravel.Link, JurassicTravel.Decoration> DECORATIONS = new LinkedHashMap();
   private static final Queue<JurassicTravel.EntranceNotice> NOTICES = new ConcurrentLinkedQueue();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static MinecraftServer server;

   public static void noteEntrance(ServerLevel level, BlockPos bottom, int top) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         NOTICES.add(new JurassicTravel.EntranceNotice(level.getServer(), bottom.immutable(), top));
      }
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> {
         server = s;
         LINKS.clear();
         COOLDOWN.clear();
         WAITING.clear();
         ACCESS_BLINDNESS.clear();
         JOBS.clear();
         DEEPENINGS.clear();
         DECORATIONS.clear();
         Path p = path();
         if (Files.exists(p, new LinkOption[0])) {
            try {
               JurassicTravel.Link[] links = (JurassicTravel.Link[])GSON.fromJson(Files.readString(p), JurassicTravel.Link[].class);
               if (links != null) {
                  for (JurassicTravel.Link link : links) {
                     if (link.top == 0) {
                        link.top = link.oy + 64;
                     }

                     LINKS.add(link);
                  }
               }
            } catch (Exception e) {
               throw new IllegalStateException("Cannot load Jurassic entrance links: " + p, e);
            }
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         server = null;
         LINKS.clear();
         COOLDOWN.clear();
         WAITING.clear();
         ACCESS_BLINDNESS.clear();
         JOBS.clear();
         DEEPENINGS.clear();
         DECORATIONS.clear();
         NOTICES.clear();
      });
      ServerChunkEvents.CHUNK_LOAD.register((Load)(level, chunk, generated) -> {
         if (level.dimension().equals(Level.OVERWORLD)) {
            chunk.findBlocks(state -> state.is(JurassicContent.block("rope_anchor")) && state.getValue(RotatedPillarBlock.AXIS) == Axis.Y, (pos, state) -> {
               if (chunk.getBlockState(pos.above()).is(JurassicContent.block("transition_mist"))) {
                  noteEntrance(level, pos.above(), 0);
               }
            });
         }
      });
      ServerTickEvents.END_SERVER_TICK.register(JurassicTravel::tick);
   }

   private static Path path() {
      return server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/jurasico.json");
   }

   private static void save() {
      try {
         Files.createDirectories(path().getParent(), new FileAttribute[0]);
         Path temp = path().resolveSibling("jurasico.json.tmp");
         Files.writeString(temp, GSON.toJson(LINKS), new OpenOption[0]);
         Files.move(temp, path(), new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
      } catch (Exception e) {
         throw new IllegalStateException("Cannot save Jurassic entrance links", e);
      }
   }

   public static void touch(ServerPlayer p, BlockPos pos) {
      if (server != null && !p.isSpectator() && (Long)COOLDOWN.getOrDefault(p.getUUID(), 0L) <= server.getTickCount()) {
         if (p.level().dimension().equals(JurassicWorld.DIMENSION)) {
            for (JurassicTravel.Link link : LINKS) {
               if (Math.hypot(pos.getX() - link.jx, pos.getZ() - link.jz) < 18.0 && pos.getY() > 290) {
                  ServerLevel l = server.overworld();
                  l.getChunk(link.ox >> 4, link.oz >> 4);
                  l.getChunk(link.ox + 20 >> 4, link.oz >> 4);
                  int landingY = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, link.ox + 20, link.oz + 1);
                  transfer(p, l, link.ox + 20.5, landingY, link.oz + 1.5);
                  return;
               }
            }
         } else if (p.level().dimension().equals(Level.OVERWORLD) && !WAITING.containsKey(p.getUUID())) {
            if (!RedDisasters.blocksTravel(p, JurassicWorld.DIMENSION)) {
               if (!SeasonGates.open(Feature.SELVA_ANCESTRAL, p)) {
                  SeasonGates.tellClosed(p, Feature.SELVA_ANCESTRAL);
               } else {
                  JurassicTravel.Link link = (JurassicTravel.Link)LINKS.stream()
                     .filter(qx -> Math.hypot(qx.ox - pos.getX(), qx.oz - pos.getZ()) < 18.0)
                     .findFirst()
                     .orElse(null);
                  if (link == null) {
                     BlockPos center = null;
                     ServerLevel l = server.overworld();

                     label82:
                     for (int dy = 1; dy <= 2; dy++) {
                        for (int x = -17; x <= 17; x++) {
                           for (int z = -17; z <= 17; z++) {
                              BlockPos q = pos.offset(x, -dy, z);
                              if (l.getBlockState(q).is(JurassicContent.block("rope_anchor"))) {
                                 center = q.above();
                                 break label82;
                              }
                           }
                        }
                     }

                     if (center == null) {
                        return;
                     }

                     link = new JurassicTravel.Link(center);
                     link.top = findTop(l, center);
                     LINKS.add(link);
                     save();
                  }

                  startDeepening(server.overworld(), link);
                  if (DEEPENINGS.containsKey(link)) {
                     p.fallDistance = (float)(0.0);
                     p.setDeltaMovement(Vec3.ZERO);
                  } else if (Math.abs(link.oy - pos.getY()) < 3) {
                     ServerLevel destination = server.getLevel(JurassicWorld.DIMENSION);
                     if (destination == null) {
                        P.sendOverlayMessage(p, Component.literal("No se cargó la dimensión Selva Ancestral."));
                     } else if (link.prepared) {
                        transfer(p, destination, link.jx + 0.5, 288.0, link.jz + 0.5);
                     } else {
                        p.fallDistance = (float)(0.0);
                        p.setDeltaMovement(Vec3.ZERO);
                        WAITING.put(p.getUUID(), link);
                        JOBS.computeIfAbsent(link, qx -> new JurassicTravel.Preparation(destination, qx));
                        P.sendOverlayMessage(p, Component.literal("La entrada a la Selva Ancestral se está abriendo…"));
                     }
                  }
               }
            }
         }
      }
   }

   private static void transfer(ServerPlayer p, ServerLevel destination, double x, double y, double z) {
      if (RedDisasters.blocksTravel(p, destination.dimension())) {
         WAITING.remove(p.getUUID());
      } else {
         destination.getChunk((int)Math.floor(x) >> 4, (int)Math.floor(z) >> 4);
         if (destination.dimension().equals(JurassicWorld.DIMENSION)) {
            clearAccessBlindness(p);
         }

         COOLDOWN.put(p.getUUID(), server.getTickCount() + 100L);
         p.fallDistance = (float)(0.0);
         p.setDeltaMovement(Vec3.ZERO);
         P.teleportTo(p, destination, x, y, z, Set.of(), p.getYRot(), p.getXRot(), true);
         p.fallDistance = (float)(0.0);
      }
   }

   private static void tick(MinecraftServer s) {
      if (server == s) {
         boolean changed = false;

         JurassicTravel.EntranceNotice notice;
         while ((notice = (JurassicTravel.EntranceNotice)NOTICES.poll()) != null) {
            if (notice.server() == s) {
               JurassicTravel.EntranceNotice n = notice;
               JurassicTravel.Link link = (JurassicTravel.Link)LINKS.stream()
                  .filter(q -> q.ox == n.bottom().getX() && q.oz == n.bottom().getZ())
                  .findFirst()
                  .orElse(null);
               if (link == null) {
                  link = new JurassicTravel.Link(n.bottom());
                  link.top = n.top() > 0 ? n.top() : findTop(s.overworld(), n.bottom());
                  LINKS.add(link);
                  changed = true;
               } else if (n.top() > 0 && link.top != n.top()) {
                  link.top = n.top();
                  changed = true;
               }
            }
         }

         if (changed) {
            save();
         }

         for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.level().dimension().equals(JurassicWorld.DIMENSION)) {
               clearAccessBlindness(p);
            }
         }

         if (s.getTickCount() % 10 == 0) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
               MobEffectInstance effect = p.getEffect(MobEffects.BLINDNESS);
               if (!ownsBlindness(p, effect)) {
                  ACCESS_BLINDNESS.remove(p.getUUID());
               }

               if (!p.isSpectator() && nearAccess(p) && (effect == null || ownsBlindness(p, effect) && effect.getDuration() < 30)) {
                  p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false, true));
                  ACCESS_BLINDNESS.put(p.getUUID(), p.getEffect(MobEffects.BLINDNESS));
               }
            }

            prepareDecorations(s);

            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
               if (p.level().dimension().equals(Level.OVERWORLD)) {
                  for (JurassicTravel.Link link : LINKS) {
                     if (Math.hypot(p.getX() - link.ox, p.getZ() - link.oz) < 96.0) {
                        startDeepening(s.overworld(), link);
                     }
                  }
               }
            }
         }

         if (!DEEPENINGS.isEmpty()) {
            Iterator<Entry<JurassicTravel.Link, JurassicTravel.Deepening>> it = DEEPENINGS.entrySet().iterator();
            Entry<JurassicTravel.Link, JurassicTravel.Deepening> job = (Entry<JurassicTravel.Link, JurassicTravel.Deepening>)it.next();
            if (((JurassicTravel.Deepening)job.getValue()).step()) {
               ((JurassicTravel.Link)job.getKey()).oy = ((JurassicTravel.Deepening)job.getValue()).bottom;
               save();
               it.remove();
            }
         }

         if (!DECORATIONS.isEmpty()) {
            Iterator<Entry<JurassicTravel.Link, JurassicTravel.Decoration>> it = DECORATIONS.entrySet().iterator();
            Entry<JurassicTravel.Link, JurassicTravel.Decoration> job = (Entry<JurassicTravel.Link, JurassicTravel.Decoration>)it.next();
            if (((JurassicTravel.Decoration)job.getValue()).build().step()) {
               if (((JurassicTravel.Decoration)job.getValue()).exit()) {
                  ((JurassicTravel.Link)job.getKey()).exitVersion = 1;
               } else {
                  ((JurassicTravel.Link)job.getKey()).surfaceVersion = 1;
               }

               save();
               it.remove();
            }
         }

         for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.level().dimension().equals(JurassicWorld.DIMENSION) && p.getY() >= 309.0) {
               for (JurassicTravel.Link link : LINKS) {
                  if (Math.abs(Math.abs(p.getX() - link.jx) - 14.0) < 1.5 && Math.abs(p.getZ() - link.jz) < 1.5) {
                     touch(p, p.blockPosition());
                     break;
                  }
               }
            }
         }

         if (!JOBS.isEmpty()) {
            Iterator<Entry<JurassicTravel.Link, JurassicTravel.Preparation>> it = JOBS.entrySet().iterator();
            Entry<JurassicTravel.Link, JurassicTravel.Preparation> job = (Entry<JurassicTravel.Link, JurassicTravel.Preparation>)it.next();
            if (((JurassicTravel.Preparation)job.getValue()).step()) {
               ((JurassicTravel.Link)job.getKey()).prepared = true;
               save();
               it.remove();
            }
         }

         Iterator<Entry<UUID, JurassicTravel.Link>> it = WAITING.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, JurassicTravel.Link> e = (Entry<UUID, JurassicTravel.Link>)it.next();
            ServerPlayer p = s.getPlayerList().getPlayer((UUID)e.getKey());
            JurassicTravel.Link link = (JurassicTravel.Link)e.getValue();
            if (p == null || !p.level().dimension().equals(Level.OVERWORLD) || p.position().distanceToSqr(Vec3.atCenterOf(link.overworld())) > 900.0) {
               it.remove();
            } else if (link.prepared) {
               transfer(p, s.getLevel(JurassicWorld.DIMENSION), link.jx + 0.5, 288.0, link.jz + 0.5);
               it.remove();
            }
         }

         if (s.getTickCount() % 1200 == 0) {
            COOLDOWN.entrySet().removeIf(ex -> (Long)ex.getValue() < s.getTickCount());
            ACCESS_BLINDNESS.keySet().removeIf(id -> s.getPlayerList().getPlayer(id) == null);
         }
      }
   }

   private static boolean ownsBlindness(ServerPlayer p, MobEffectInstance effect) {
      return effect != null
         && ACCESS_BLINDNESS.get(p.getUUID()) == effect
         && !effect.isInfiniteDuration()
         && effect.getDuration() <= 40
         && effect.getAmplifier() == 0
         && effect.isAmbient()
         && !effect.isVisible();
   }

   private static void clearAccessBlindness(ServerPlayer p) {
      if (ownsBlindness(p, p.getEffect(MobEffects.BLINDNESS))) {
         p.removeEffect(MobEffects.BLINDNESS);
      }

      ACCESS_BLINDNESS.remove(p.getUUID());
   }

   private static boolean nearAccess(ServerPlayer p) {
      if (!p.level().dimension().equals(Level.OVERWORLD)) {
         return false;
      }

      for (JurassicTravel.Link link : LINKS) {
         double dx = p.getX() - link.ox - 0.5;
         double dz = p.getZ() - link.oz - 0.5;
         if (dx * dx + dz * dz < 256.0 && p.getY() >= link.oy && p.getY() <= link.top - (link.top - link.oy) * 0.25) {
            return true;
         }
      }

      return false;
   }

   private static void prepareDecorations(MinecraftServer s) {
      for (JurassicTravel.Link link : LINKS) {
         if (!DECORATIONS.containsKey(link)) {
            boolean surface = link.surfaceVersion < 1;
            boolean exit = link.prepared && link.exitVersion < 1;
            if (surface || exit) {
               for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                  if (surface && p.level().dimension().equals(Level.OVERWORLD) && Math.hypot(p.getX() - link.ox, p.getZ() - link.oz) < 96.0) {
                     preload(s.overworld(), link.ox, link.oz);
                     DECORATIONS.put(link, new JurassicTravel.Decoration(JurassicExcavation.surface(s.overworld(), link.overworld(), link.top), false));
                     break;
                  }

                  if (exit && p.level().dimension().equals(JurassicWorld.DIMENSION) && Math.hypot(p.getX() - link.jx, p.getZ() - link.jz) < 96.0) {
                     ServerLevel l = s.getLevel(JurassicWorld.DIMENSION);
                     if (l != null) {
                        preload(l, link.jx, link.jz);
                        DECORATIONS.put(link, new JurassicTravel.Decoration(JurassicExcavation.exit(l, link.jx, link.jz), true));
                     }
                     break;
                  }
               }
            }
         }
      }
   }

   private static void preload(ServerLevel level, int x, int z) {
      for (int cx = -2; cx <= 2; cx++) {
         for (int cz = -2; cz <= 2; cz++) {
            level.getChunk((x >> 4) + cx, (z >> 4) + cz);
         }
      }
   }

   private static int findTop(ServerLevel level, BlockPos bottom) {
      level.getChunk(bottom.getX() - 14 >> 4, bottom.getZ() >> 4);
      level.getChunk(bottom.getX() + 14 >> 4, bottom.getZ() >> 4);

      for (int y = P.getMaxY(level); y > bottom.getY() + 5; y--) {
         for (int sign : new int[]{-1, 1}) {
            BlockPos p = new BlockPos(bottom.getX() + sign * 14, y, bottom.getZ());
            BlockState state = level.getBlockState(p);
            if (state.is(JurassicContent.block("rope_anchor"))
               && state.getValue(RotatedPillarBlock.AXIS) == Axis.X
               && level.getBlockState(p.below()).is(JurassicContent.block("rope"))) {
               return y - 3;
            }
         }
      }

      if (bottom.getY() > JurassicEntrance.bottomY(level)) {
         return bottom.getY() + 64;
      }

      preload(level, bottom.getX(), bottom.getZ());
      int[][] offsets = new int[][]{{-19, -19}, {-19, 19}, {19, -19}, {19, 19}, {-21, 0}, {21, 0}, {0, -21}, {0, 21}};
      int[] heights = new int[offsets.length];

      for (int i = 0; i < offsets.length; i++) {
         heights[i] = JurassicEntrance.surfaceY(level, bottom.getX() + offsets[i][0], bottom.getZ() + offsets[i][1]);
      }

      Arrays.sort(heights);
      return heights[heights.length / 2];
   }

   private static void startDeepening(ServerLevel level, JurassicTravel.Link link) {
      if (link.oy > JurassicEntrance.bottomY(level) && !DEEPENINGS.containsKey(link)) {
         preload(level, link.ox, link.oz);
         DEEPENINGS.put(link, new JurassicTravel.Deepening(level, link));
      }
   }

   private record Decoration(Build build, boolean exit) {
   }

   private static final class Deepening {
      final ServerLevel level;
      final JurassicTravel.Link link;
      final int bottom;
      final int minY;
      final int height;
      final int count;
      int cursor;

      Deepening(ServerLevel level, JurassicTravel.Link link) {
         this.level = level;
         this.link = link;
         this.bottom = JurassicEntrance.bottomY(level);
         this.minY = P.getMinY(level);
         this.height = link.oy - this.minY + 2;
         this.count = 1369 * this.height;
      }

      boolean step() {
         int end = Math.min(this.count, this.cursor + 2048);

         while (this.cursor < end) {
            int i = this.cursor++;
            int y = this.minY + i % this.height;
            int col = i / this.height;
            int dx = col % 37 - 18;
            int dz = col / 37 - 18;
            double r = Math.hypot(dx, dz);
            if (!(r > 18.0)) {
               BlockPos p = new BlockPos(this.link.ox + dx, y, this.link.oz + dz);
               BlockState desired;
               if (y < this.bottom) {
                  desired = Blocks.BEDROCK.defaultBlockState();
               } else if (r >= 16.0) {
                  desired = JurassicContent.block("ancestral_rock").defaultBlockState();
               } else if (y <= this.bottom + 1) {
                  desired = JurassicContent.block("transition_mist").defaultBlockState();
               } else if (Math.abs(dx) == 14 && dz == 0) {
                  desired = JurassicContent.block("rope").defaultBlockState();
               } else {
                  desired = Blocks.AIR.defaultBlockState();
               }

               if (dx == 0 && dz == 0 && y == this.bottom - 1) {
                  desired = JurassicContent.block("rope_anchor").defaultBlockState();
               }

               if (!this.level.getBlockState(p).equals(desired)) {
                  this.level.setBlock(p, desired, 2);
               }
            }
         }

         return this.cursor >= this.count;
      }
   }

   private record EntranceNotice(MinecraftServer server, BlockPos bottom, int top) {
   }

   public static class Link {
      public int ox;
      public int oy;
      public int oz;
      public int jx;
      public int jz;
      public int top;
      public int surfaceVersion;
      public int exitVersion;
      public boolean prepared;

      Link() {
      }

      Link(BlockPos o) {
         this.ox = o.getX();
         this.oy = o.getY();
         this.oz = o.getZ();
         this.jx = this.ox;
         this.jz = this.oz;
         this.top = this.oy + 64;
      }

      BlockPos overworld() {
         return new BlockPos(this.ox, this.oy, this.oz);
      }
   }

   private static class Preparation {
      final ServerLevel l;
      final JurassicTravel.Link link;
      int cursor;
      Build excavation;
      static final int WIDTH = 39;
      static final int COUNT = 410670;

      Preparation(ServerLevel l, JurassicTravel.Link link) {
         this.l = l;
         this.link = link;

         for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
               l.getChunk((link.jx >> 4) + cx, (link.jz >> 4) + cz);
            }
         }
      }

      boolean step() {
         int end = Math.min(410670, this.cursor + 10000);

         while (this.cursor < end) {
            int i = this.cursor++;
            int y = 50 + i % 270;
            int col = i / 270;
            int dx = col % 39 - 19;
            int dz = col / 39 - 19;
            double r = Math.hypot(dx, dz);
            if (!(r > 18.0)) {
               BlockPos p = new BlockPos(this.link.jx + dx, y, this.link.jz + dz);
               BlockState desired = this.l.getBlockState(p);
               if (r < 16.0) {
                  if (y < 54) {
                     desired = JurassicContent.block("ancestral_rock").defaultBlockState();
                  } else if (y <= 66) {
                     desired = Blocks.WATER.defaultBlockState();
                  } else if (y >= 310 && y <= 314) {
                     desired = JurassicContent.block("transition_mist").defaultBlockState();
                  } else if (y < 317) {
                     desired = Blocks.AIR.defaultBlockState();
                  }
               } else if (y <= 66) {
                  desired = JurassicContent.block("mossy_ancestral_rock").defaultBlockState();
               }

               if (Math.abs(dx) == 14 && dz == 0 && y >= 67 && y <= 312) {
                  desired = JurassicContent.block("rope").defaultBlockState();
               }

               if (y == 313 && dz == 0 && Math.abs(dx) >= 14) {
                  desired = JurassicContent.block("rope_anchor").defaultBlockState();
               }

               if (!this.l.getBlockState(p).equals(desired)) {
                  this.l.setBlock(p, desired, 2);
               }
            }
         }

         if (this.cursor < 410670) {
            return false;
         }

         if (this.excavation == null) {
            this.excavation = JurassicExcavation.exit(this.l, this.link.jx, this.link.jz);
         }

         if (!this.excavation.step()) {
            return false;
         }

         this.link.exitVersion = 1;
         return true;
      }
   }
}
