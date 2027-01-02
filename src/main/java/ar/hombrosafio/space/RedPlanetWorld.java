package ar.hombrosafio.space;

import ar.hombrosafio.space.GlebaTerrain.Column;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

public final class RedPlanetWorld {
   public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Spaceflight.id("red_planet"));
   private static final Map<ServerLevel, BlockPos> LANDING_SECTORS = new WeakHashMap();
   private static final int[][] DIRECTIONS = new int[][]{{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
   private static final int MAX_PROBES = 64;
   private static final int MAX_SECTOR_PROBES = 8;

   public static boolean is(Level level) {
      return level.dimension().equals(KEY);
   }

   public static BlockPos landing(MinecraftServer server, UUID owner) {
      return landing(server, owner, UUID.randomUUID());
   }

   public static BlockPos landing(MinecraftServer server, UUID owner, UUID ship) {
      ServerLevel level = server.getLevel(KEY);
      if (level == null) {
         return null;
      }

      boolean gleba = level.getChunkSource().getGenerator() instanceof GlebaChunkGenerator;
      if (gleba) {
         return GlebaLandingPlatform.get(level).reserve(level, ship);
      }

      int hash = owner == null ? 0 : owner.hashCode();
      long seed = level.getChunkSource().randomState().seed();
      BlockPos origin = (BlockPos)LANDING_SECTORS.getOrDefault(level, BlockPos.ZERO);
      int[] budget = new int[]{64};
      BlockPos site = search(level, origin, hash, seed, gleba, budget);
      if (site != null) {
         return site;
      }

      for (int radius = 512; radius <= 32768 && budget[0] > 0; radius *= 2) {
         for (int n = 0; n < 8 && budget[0] > 0; n++) {
            int[] direction = DIRECTIONS[Math.floorMod(hash + n, 8)];
            BlockPos center = origin.offset(direction[0] * radius, 0, direction[1] * radius);
            site = search(level, center, hash, seed, gleba, budget);
            if (site != null) {
               LANDING_SECTORS.put(level, center);
               return site;
            }
         }
      }

      return null;
   }

   private static BlockPos search(ServerLevel level, BlockPos center, int hash, long seed, boolean gleba, int[] budget) {
      int side = gleba ? 9 : 3;
      int count = side * side;
      int start = Math.floorMod(hash, count);
      int sectorProbes = 0;

      for (int attempt = 0; attempt < count && budget[0] > 0 && sectorProbes < 8; attempt++) {
         int index = (start + attempt) % count;
         int x = center.getX() + (index % side - side / 2) * 32;
         int z = center.getZ() + (index / side - side / 2) * 32;
         if (level.getWorldBorder().isWithinBounds(new BlockPos(x - 4, 64, z - 4)) && level.getWorldBorder().isWithinBounds(new BlockPos(x + 4, 64, z + 4))) {
            if (gleba) {
               Column plan = GlebaTerrain.column(seed, x, z);
               if (plan.floor() < 105 || plan.edge() < 0.96) {
                  continue;
               }

               int low = plan.floor();
               int high = low;

               for (int dx : new int[]{-3, 3}) {
                  for (int dz : new int[]{-3, 3}) {
                     int y = GlebaTerrain.floor(seed, x + dx, z + dz);
                     low = Math.min(low, y);
                     high = Math.max(high, y);
                  }
               }

               if (high - low > 4) {
                  continue;
               }
            }

            budget[0]--;
            sectorProbes++;
            int height = 0;
            int lowest = 512;
            boolean safe = true;

            for (int dx = -3; dx <= 3; dx++) {
               for (int dz = -3; dz <= 3; dz++) {
                  level.getChunkAt(new BlockPos(x + dx, 64, z + dz));
                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                  if (gleba) {
                     while (y > 43) {
                        BlockState s = level.getBlockState(new BlockPos(x + dx, y - 1, z + dz));
                        if (s.is((Block)ar.hombrosafio.compat.P.DYED_TERRACOTTA.red())) {
                           return null;
                        }

                        if (s.is(GlebaContent.CHALK) || s.is(GlebaContent.SKIN_PATCH) || s.is(GlebaContent.STONE)) {
                           break;
                        }

                        y--;
                     }

                     if (y < 66) {
                        safe = false;
                     }
                  }

                  if (y < 8 || y > 180) {
                     safe = false;
                  }

                  height = Math.max(height, y);
                  lowest = Math.min(lowest, y);
               }
            }

            if (height - lowest > 5) {
               safe = false;
            }

            if (safe && level.getEntitiesOfClass(Spaceship.class, new AABB(x - 7, height - 2, z - 7, x + 8, height + 12, z + 8)).isEmpty()) {
               int depth = Math.max(3, height - lowest + 1);

               for (int dx = -3; dx <= 3; dx++) {
                  for (int dz = -3; dz <= 3; dz++) {
                     for (int y = height; y < height + 7; y++) {
                        BlockState s = level.getBlockState(new BlockPos(x + dx, y, z + dz));
                        if (!s.isAir() && !s.is(GlebaContent.GRASS)) {
                           safe = false;
                        }
                     }

                     for (int d = 1; d <= depth; d++) {
                        BlockPos p = new BlockPos(x + dx, height - d, z + dz);
                        BlockState s = level.getBlockState(p);
                        if (level.getBlockEntity(p) != null || !natural(s, gleba)) {
                           safe = false;
                        }
                     }
                  }
               }

               if (safe) {
                  for (int dx = -3; dx <= 3; dx++) {
                     for (int dz = -3; dz <= 3; dz++) {
                        for (int y = height; y < height + 7; y++) {
                           BlockPos p = new BlockPos(x + dx, y, z + dz);
                           if (level.getBlockState(p).is(GlebaContent.GRASS)) {
                              level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                           }
                        }

                        Block ground = gleba ? GlebaContent.CHALK : (Block)ar.hombrosafio.compat.P.DYED_TERRACOTTA.red();

                        for (int d = 1; d <= depth; d++) {
                           level.setBlock(new BlockPos(x + dx, height - d, z + dz), ground.defaultBlockState(), 3);
                        }
                     }
                  }

                  return new BlockPos(x, height, z);
               }
            }
         }
      }

      return null;
   }

   private static boolean natural(BlockState state, boolean gleba) {
      return state.isAir()
         || (
            gleba
               ? state.is(GlebaContent.CHALK) || state.is(GlebaContent.SKIN_PATCH) || state.is(GlebaContent.STONE)
               : state.is((Block)ar.hombrosafio.compat.P.DYED_TERRACOTTA.red())
         );
   }

   private RedPlanetWorld() {
   }
}
