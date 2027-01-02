package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.gleba.GlebaResources;
import ar.hombrosafio.jurasico.JurassicTerrain;
import ar.hombrosafio.space.GlebaTerrain.Column;
import ar.hombrosafio.space.GlebaTerrain.Tree;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

public final class GlebaChunkGenerator extends ChunkGenerator {
   public static final MapCodec<GlebaChunkGenerator> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(GlebaChunkGenerator::new, g -> g.biomeSource);

   public GlebaChunkGenerator(BiomeSource source) {
      super(source);
   }

   private static BlockState state(long seed, int x, int y, int z, Column c) {
      if (y < 2) {
         return Blocks.BEDROCK.defaultBlockState();
      }

      if (y > c.floor()) {
         if (c.islandBottom() > 0 && y >= c.islandBottom() && y <= c.islandTop()) {
            return y >= c.islandTop() - 2
               ? (y == c.islandTop() && GlebaTerrain.patch(seed, x, z) ? GlebaContent.SKIN_PATCH : GlebaContent.CHALK).defaultBlockState()
               : GlebaContent.STONE.defaultBlockState();
         } else {
            return y <= 42 ? GlebaContent.WATER_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
         }
      } else {
         if (y >= c.floor() - 2 && c.plateau() && c.edge() > 0.8) {
            return (y == c.floor() && GlebaTerrain.patch(seed, x, z) ? GlebaContent.SKIN_PATCH : GlebaContent.CHALK).defaultBlockState();
         }

         if (y > 47 && y < c.floor() - 8) {
            double cave = JurassicTerrain.noise(seed + 1201L, x + y * 2, z - y, 31) * 0.6 + JurassicTerrain.noise(seed + 1202L, x - y, z + y * 2, 17) * 0.4;
            if (cave > 0.73) {
               return Blocks.AIR.defaultBlockState();
            }
         }

         return y > 5 && y < c.floor() - 5 && Math.floorMod(JurassicTerrain.hash(seed + y * 37, x, z), 173) == 0
            ? GlebaResources.DILITHIUM_ORE.defaultBlockState()
            : GlebaContent.STONE.defaultBlockState();
      }
   }

   public CompletableFuture<ChunkAccess> buildTerrain(
      ChunkAccess chunk,
      Blender blender,
      RandomState random,
      StructureManager structures,
      BiomeManager biomes,
      WorldGenRegion region,
      Set<Holder<Biome>> possible
   ) {
      long seed = random.seed();
      MutableBlockPos pos = new MutableBlockPos();
      int minX = chunk.getPos().getMinBlockX();
      int minZ = chunk.getPos().getMinBlockZ();

      for (int x = minX; x < minX + 16; x++) {
         for (int z = minZ; z < minZ + 16; z++) {
            Column c = GlebaTerrain.column(seed, x, z);

            for (int y = 0; y <= Math.max(42, c.surface()); y++) {
               P.setBlockState(chunk, pos.set(x, y, z), state(seed, x, y, z, c));
            }
         }
      }

      vegetation(chunk, seed);
      Heightmap.primeHeightmaps(chunk, Set.of(Types.OCEAN_FLOOR_WG, Types.WORLD_SURFACE_WG));
      return CompletableFuture.completedFuture(chunk);
   }

   private static boolean inside(ChunkAccess chunk, int x, int y, int z) {
      return y > 1
         && y < 320
         && x >= chunk.getPos().getMinBlockX()
         && x <= chunk.getPos().getMaxBlockX()
         && z >= chunk.getPos().getMinBlockZ()
         && z <= chunk.getPos().getMaxBlockZ();
   }

   private static void put(ChunkAccess c, int x, int y, int z, BlockState s, boolean wood) {
      if (inside(c, x, y, z)) {
         BlockPos p = new BlockPos(x, y, z);
         BlockState old = c.getBlockState(p);
         if (old.isAir() || old.is(GlebaContent.GRASS) || wood && (old.is(GlebaContent.CANOPY) || old.is(GlebaContent.BUD))) {
            P.setBlockState(c, p, s);
         }
      }
   }

   private static void line(ChunkAccess c, int x, int y, int z, int ex, int ey, int ez) {
      int steps = Math.max(Math.max(Math.abs(ex - x), Math.abs(ez - z)), Math.abs(ey - y));
      int py = y;
      int pz = z;
      BlockState stem = GlebaContent.STEM.defaultBlockState();

      for (int n = 0; n <= steps; n++) {
         double t = steps == 0 ? 0.0 : (double)n / steps;
         int nx = (int)Math.round(x + (ex - x) * t);
         int ny = (int)Math.round(y + (ey - y) * t);
         int nz = (int)Math.round(z + (ez - z) * t);
         put(c, nx, py, pz, stem, true);
         put(c, nx, ny, pz, stem, true);
         put(c, nx, ny, nz, stem, true);
         py = ny;
         pz = nz;
      }
   }

   private static void bud(ChunkAccess c, long key, int x, int y, int z, int r) {
      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            for (int dy = -r; dy <= r; dy++) {
               double q = (double)(dx * dx + dz * dz) / (r * r) + dy * dy / Math.pow(r == 1 ? 1.15 : r * 0.85, 2.0);
               if (q < 1.04 + JurassicTerrain.unit(JurassicTerrain.hash(key + dy, dx, dz)) * 0.18) {
                  put(c, x + dx, y + dy, z + dz, GlebaContent.BUD.defaultBlockState(), false);
               }
            }
         }
      }
   }

   private static void candelabra(ChunkAccess c, long h, int x, int y, int z) {
      int height = 17 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 11, 7)) * 15.0);
      int bend = (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 12, 7)) * 5.0) - 2;
      line(c, x, y + 1, z, x + bend, y + height, z);
      bud(c, h, x + bend, y + height + 1, z, 1);

      for (int n = 1; n < 7; n++) {
         if (height > 26) {
            put(c, x + 1, y + n, z, GlebaContent.STEM.defaultBlockState(), true);
            put(c, x, y + n, z + 1, GlebaContent.STEM.defaultBlockState(), true);
         }
      }

      int count = 4 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 13, 7)) * 4.0);

      for (int b = 0; b < count; b++) {
         long bh = JurassicTerrain.hash(h, b, 71);
         double angle = (Math.PI * 2) * (b + JurassicTerrain.unit(bh) * 0.4) / count;
         int sy = y + 5 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(bh, 1, 1)) * (height - 10));
         int reach = 5 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(bh, 2, 1)) * 9.0);
         int rise = 7 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(bh, 3, 1)) * 12.0);
         int ex = x + (int)Math.round(Math.cos(angle) * reach);
         int ez = z + (int)Math.round(Math.sin(angle) * reach);
         int px = x;
         int py = sy;
         int pz = z;

         for (int n = 1; n <= 6; n++) {
            double t = n / 6.0;
            double bendOut = Math.sin(t * Math.PI / 2.0);
            int nx = x + (int)Math.round((ex - x) * bendOut);
            int nz = z + (int)Math.round((ez - z) * bendOut);
            int ny = sy + (int)Math.round(rise * t);
            line(c, px, py, pz, nx, ny, nz);
            px = nx;
            py = ny;
            pz = nz;
         }

         bud(c, bh, ex, sy + rise + 1, ez, JurassicTerrain.unit(JurassicTerrain.hash(bh, 4, 1)) > 0.82 ? 2 : 1);
      }
   }

   private static void weeper(ChunkAccess c, long h, int x, int y, int z) {
      int height = 15 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 18, 1)) * 8.0);
      int rx = 6 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 18, 2)) * 3.0);
      int rz = 6 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 18, 3)) * 3.0);
      int cx = x + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 18, 4)) * 5.0) - 2;
      int cy = y + height;
      int cz = z + 2;
      line(c, x, y + 1, z, cx, cy, cz);

      for (int b = 0; b < 5; b++) {
         double a = b * Math.PI * 2.0 / 5.0;
         line(c, cx, cy - 4, cz, cx + (int)(Math.cos(a) * rx * 0.8), cy + 2, cz + (int)(Math.sin(a) * rz * 0.8));
      }

      BlockState leaf = GlebaContent.CANOPY.defaultBlockState();

      for (int dx = -rx; dx <= rx; dx++) {
         for (int dz = -rz; dz <= rz; dz++) {
            double q = (double)(dx * dx) / (rx * rx) + (double)(dz * dz) / (rz * rz);

            for (int dy = -2; dy <= 10; dy++) {
               double shell = q + dy * dy / 100.0;
               if (shell > 0.64 && shell < 1.08 && Math.floorMod(JurassicTerrain.hash(h + dy, dx, dz), 11) != 0) {
                  put(c, cx + dx, cy + dy, cz + dz, leaf, false);
               }
            }

            if (q > 0.62 && q < 1.03 && JurassicTerrain.unit(JurassicTerrain.hash(h + 99L, dx, dz)) > 0.25) {
               int drop = 5 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h + 100L, dx, dz)) * 9.0);

               for (int n = 2; n <= drop; n++) {
                  if (n < drop - 2 || JurassicTerrain.unit(JurassicTerrain.hash(h + n, dx, dz)) > 0.35) {
                     put(c, cx + dx, cy - n, cz + dz, leaf, false);
                  }
               }
            }
         }
      }
   }

   private static void vegetation(ChunkAccess c, long seed) {
      int minX = c.getPos().getMinBlockX();
      int minZ = c.getPos().getMinBlockZ();
      organs(c, seed, minX, minZ);

      for (int gx = Math.floorDiv(minX - 24, 24); gx <= Math.floorDiv(minX + 39, 24); gx++) {
         for (int gz = Math.floorDiv(minZ - 24, 24); gz <= Math.floorDiv(minZ + 39, 24); gz++) {
            Tree t = GlebaTerrain.tree(seed, gx, gz);
            if (t != null) {
               if (t.weeping()) {
                  weeper(c, t.key(), t.x(), t.y(), t.z());
               } else {
                  candelabra(c, t.key(), t.x(), t.y(), t.z());
               }
            }
         }
      }

      for (int x = minX; x < minX + 16; x++) {
         for (int z = minZ; z < minZ + 16; z++) {
            int y = GlebaTerrain.surface(seed, x, z) + 1;
            if (y > 46
               && JurassicTerrain.unit(JurassicTerrain.hash(seed + 301L, x, z)) < 0.14
               && JurassicTerrain.noise(seed + 302L, x, z, 14) > 0.42
               && c.getBlockState(new BlockPos(x, y - 1, z)).is(GlebaContent.CHALK)) {
               put(c, x, y, z, GlebaContent.GRASS.defaultBlockState(), false);
            }

            if (y > 44 && c.getBlockState(new BlockPos(x, y - 1, z)).is(GlebaContent.CHALK)) {
               long h = JurassicTerrain.hash(seed + 1301L, x, z);
               if (Math.floorMod(h, 151) == 0) {
                  put(c, x, y, z, GlebaResources.CLAWS.defaultBlockState(), false);
               } else if (Math.floorMod(h, 419) == 0) {
                  put(c, x, y, z, GlebaResources.EGG.defaultBlockState(), false);
               }
            }
         }
      }
   }

   private static void organs(ChunkAccess c, long seed, int minX, int minZ) {
      for (int gx = Math.floorDiv(minX - 12, 128); gx <= Math.floorDiv(minX + 27, 128); gx++) {
         for (int gz = Math.floorDiv(minZ - 12, 128); gz <= Math.floorDiv(minZ + 27, 128); gz++) {
            long h = JurassicTerrain.hash(seed + 1401L, gx, gz);
            if (!(JurassicTerrain.unit(h) > 0.4)) {
               int x = gx * 128 + 24 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 1, 1)) * 80.0);
               int z = gz * 128 + 24 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 2, 2)) * 80.0);
               int top = GlebaTerrain.surface(seed, x, z);
               if (top >= 70) {
                  int y = top - 16;

                  for (int dx = -7; dx <= 7; dx++) {
                     for (int dz = -7; dz <= 7; dz++) {
                        for (int dy = -5; dy <= 7; dy++) {
                           double q = dx * dx / 49.0 + dz * dz / 49.0 + dy * dy / 36.0;
                           if (q < 1.0 && inside(c, x + dx, y + dy, z + dz)) {
                              P.setBlockState(c, new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState());
                           }
                        }
                     }
                  }

                  for (int side : new int[]{-1, 1}) {
                     for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                           for (int dy = 0; dy < 6; dy++) {
                              if (dx * dx + dz * dz <= 5 && inside(c, x + side * 3 + dx, y + dy - 3, z + dz)) {
                                 P.setBlockState(c, new BlockPos(x + side * 3 + dx, y + dy - 3, z + dz), GlebaResources.LUNG_MEMBRANE.defaultBlockState());
                              }
                           }
                        }
                     }
                  }

                  for (int side : new int[]{-1, 1}) {
                     if (inside(c, x + side * 3, y, z)) {
                        P.setBlockState(c, new BlockPos(x + side * 3, y, z), GlebaResources.LUNG.defaultBlockState());
                     }
                  }
               }
            }
         }
      }
   }

   protected MapCodec<? extends ChunkGenerator> codec() {
      return CODEC;
   }

   public int getGenDepth() {
      return 320;
   }

   public int getMinY() {
      return 0;
   }

   public int getSeaLevel() {
      return 42;
   }

   public int getBaseHeight(int x, int z, Types t, LevelHeightAccessor a, RandomState r) {
      return (t != Types.OCEAN_FLOOR_WG && t != Types.OCEAN_FLOOR ? Math.max(42, GlebaTerrain.surface(r.seed(), x, z)) : GlebaTerrain.surface(r.seed(), x, z))
         + 1;
   }

   public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor a, RandomState r) {
      BlockState[] states = new BlockState[320];
      Column column = GlebaTerrain.column(r.seed(), x, z);

      for (int y = 0; y < states.length; y++) {
         states[y] = state(r.seed(), x, y, z, column);
      }

      return new NoiseColumn(0, states);
   }

   public void spawnOriginalMobs(WorldGenRegion region) {
   }

   public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos p, SamplerContext c) {
      out.add(
         "Gleba: meseta="
            + GlebaTerrain.column(r.seed(), p.getX(), p.getZ()).plateau()
            + ", suelo="
            + GlebaTerrain.floor(r.seed(), p.getX(), p.getZ())
            + ", mar blanco=42"
      );
   }
}
