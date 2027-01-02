package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.jurasico.JurassicTerrain;
import ar.hombrosafio.space.ThalassaTerrain.Column;
import ar.hombrosafio.space.ThalassaTerrain.Palm;
import ar.hombrosafio.space.ThalassaTerrain.Ruin;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

public final class ThalassaChunkGenerator extends ChunkGenerator {
   public static final MapCodec<ThalassaChunkGenerator> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(ThalassaChunkGenerator::new, g -> g.biomeSource);

   public ThalassaChunkGenerator(BiomeSource source) {
      super(source);
   }

   private static BlockState state(long seed, int x, int y, int z, Column c) {
      if (y < 2) {
         return Blocks.BEDROCK.defaultBlockState();
      }

      int top = c.floor();
      if (y > top) {
         return y <= 96 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
      }

      int below = top - y;
      if (below == 0) {
         double scar = JurassicTerrain.noise(seed + 7302L, x, z, 13);
         if (c.island()) {
            return scar > 0.78
               ? Blocks.COBBLESTONE.defaultBlockState()
               : (scar < 0.18 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState());
         }

         if (top < 56 && scar > 0.62) {
            return Blocks.GRAVEL.defaultBlockState();
         }
      }

      if (ThalassaTerrain.aquamarine(seed, x, y, z, c)) {
         return ThalassaContent.AQUAMARINE_ORE.defaultBlockState();
      } else if (y < 30) {
         return Blocks.DEEPSLATE.defaultBlockState();
      } else {
         return Math.floorMod(JurassicTerrain.hash(seed + y * 41, x, z), 97) == 0
            ? (y < 60 ? Blocks.IRON_ORE : Blocks.COAL_ORE).defaultBlockState()
            : Blocks.STONE.defaultBlockState();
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
            Column c = ThalassaTerrain.column(seed, x, z);

            for (int y = 0; y <= Math.max(96, c.floor()); y++) {
               P.setBlockState(chunk, pos.set(x, y, z), state(seed, x, y, z, c));
            }
         }
      }

      Heightmap.primeHeightmaps(chunk, Set.of(Types.OCEAN_FLOOR_WG, Types.WORLD_SURFACE_WG));
      return CompletableFuture.completedFuture(chunk);
   }

   private static boolean inside(ChunkAccess chunk, int x, int y, int z) {
      return y > 1
         && y < 200
         && x >= chunk.getPos().getMinBlockX()
         && x <= chunk.getPos().getMaxBlockX()
         && z >= chunk.getPos().getMinBlockZ()
         && z <= chunk.getPos().getMaxBlockZ();
   }

   private static void put(ChunkAccess c, int x, int y, int z, BlockState s) {
      if (inside(c, x, y, z)) {
         BlockPos p = new BlockPos(x, y, z);
         BlockState old = c.getBlockState(p);
         if (old.isAir() || old.is(Blocks.JUNGLE_LEAVES) && s.is(Blocks.JUNGLE_LOG)) {
            P.setBlockState(c, p, s);
         }
      }
   }

   private static void palm(ChunkAccess c, Palm p) {
      int height = 6 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(p.key(), 3, 3)) * 4.0);
      double lean = JurassicTerrain.unit(JurassicTerrain.hash(p.key(), 4, 4)) * Math.PI * 2.0;
      int lx = (int)Math.round(Math.cos(lean) * 2.0);
      int lz = (int)Math.round(Math.sin(lean) * 2.0);
      BlockState log = (BlockState)Blocks.JUNGLE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y);
      BlockState leaf = (BlockState)Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
      int tx = p.x();
      int tz = p.z();

      for (int n = 1; n <= height; n++) {
         double t = (double)n / height;
         tx = p.x() + (int)Math.round(lx * t * t);
         tz = p.z() + (int)Math.round(lz * t * t);
         put(c, tx, p.y() + n, tz, log);
      }

      int top = p.y() + height;
      put(c, tx, top + 1, tz, leaf);
      int[][] arms = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};

      for (int[] a : arms) {
         int reach = a[0] != 0 && a[1] != 0 ? 3 : 4;

         for (int r = 1; r <= reach; r++) {
            int drop = r >= reach - 1 ? 1 : 0;
            put(c, tx + a[0] * r, top + 1 - drop - (r == reach ? 1 : 0), tz + a[1] * r, leaf);
         }
      }

      if (JurassicTerrain.unit(JurassicTerrain.hash(p.key(), 5, 5)) < 0.5) {
         put(c, tx + 1, top - 1, tz, Blocks.MELON.defaultBlockState());
      }
   }

   private static void palms(ChunkAccess c, long seed) {
      int minX = c.getPos().getMinBlockX();
      int minZ = c.getPos().getMinBlockZ();

      for (int gx = Math.floorDiv(minX - 8, 9); gx <= Math.floorDiv(minX + 23, 9); gx++) {
         for (int gz = Math.floorDiv(minZ - 8, 9); gz <= Math.floorDiv(minZ + 23, 9); gz++) {
            Palm p = ThalassaTerrain.palm(seed, gx, gz);
            if (p != null) {
               palm(c, p);
            }
         }
      }
   }

   public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
      super.applyBiomeDecoration(level, chunk, structures);
      long seed = level.getSeed();
      int minX = chunk.getPos().getMinBlockX();
      int minZ = chunk.getPos().getMinBlockZ();

      for (int cx = Math.floorDiv(minX - 6 - 2, 176); cx <= Math.floorDiv(minX + 15 + 6 + 2, 176); cx++) {
         for (int cz = Math.floorDiv(minZ - 6 - 2, 176); cz <= Math.floorDiv(minZ + 15 + 6 + 2, 176); cz++) {
            Ruin r = ThalassaTerrain.ruin(seed, cx, cz);
            if (r != null) {
               buildRuin(level, chunk, r);
            }
         }
      }
   }

   private static void buildRuin(WorldGenLevel level, ChunkAccess chunk, Ruin r) {
      int minX = chunk.getPos().getMinBlockX();
      int minZ = chunk.getPos().getMinBlockZ();
      MutableBlockPos pos = new MutableBlockPos();
      BiPredicate<Integer, Integer> mine = (xx, zx) -> xx >= minX && xx < minX + 16 && zx >= minZ && zx < minZ + 16;
      BlockState[] stones = new BlockState[]{
         Blocks.PRISMARINE_BRICKS.defaultBlockState(),
         Blocks.PRISMARINE.defaultBlockState(),
         Blocks.CRACKED_STONE_BRICKS.defaultBlockState(),
         Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
      };
      int base = r.floor();

      for (int dx = -6; dx <= 6; dx++) {
         for (int dz = -6; dz <= 6; dz++) {
            int x = r.x() + dx;
            int z = r.z() + dz;
            if (mine.test(x, z)) {
               long h = JurassicTerrain.hash(r.key(), dx, dz);

               for (int y = base - 2; y <= base; y++) {
                  level.setBlock(pos.set(x, y, z), stones[Math.floorMod(h + y, 3)], 2);
               }

               for (int y = base + 1; y <= base + 12; y++) {
                  if (!level.getFluidState(pos.set(x, y, z)).isEmpty() || level.getBlockState(pos).isAir()) {
                     level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
                  }
               }

               boolean wall = Math.abs(dx) == 6 || Math.abs(dz) == 6;
               boolean door = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
               boolean corner = Math.abs(dx) == 5 && Math.abs(dz) == 5;
               if (wall && !door) {
                  int height = 1 + Math.floorMod(h >>> 8, 5);

                  for (int y = 1; y <= height; y++) {
                     level.setBlock(pos.set(x, base + y, z), stones[Math.floorMod(h + y * 7, 4)], 2);
                  }
               }

               if (corner) {
                  int height = 7 + Math.floorMod(h >>> 12, 4);

                  for (int y = 1; y <= height; y++) {
                     level.setBlock(pos.set(x, base + y, z), Blocks.DARK_PRISMARINE.defaultBlockState(), 2);
                  }

                  level.setBlock(pos.set(x, base + height + 1, z), Blocks.SEA_LANTERN.defaultBlockState(), 2);
               }

               if (dx == 0 && dz == 0 || dx == 2 && dz == -2 && Math.floorMod(h, 2) == 0) {
                  level.setBlock(pos.set(x, base + 1, z), (BlockState)Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true), 2);
                  if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
                     chest.setLootTable(ThalassaContent.RUIN_LOOT, h);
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
      return 200;
   }

   public int getMinY() {
      return 0;
   }

   public int getSeaLevel() {
      return 96;
   }

   public int getBaseHeight(int x, int z, Types t, LevelHeightAccessor a, RandomState r) {
      return (
            t != Types.OCEAN_FLOOR_WG && t != Types.OCEAN_FLOOR
               ? Math.max(96, ThalassaTerrain.surface(r.seed(), x, z))
               : ThalassaTerrain.surface(r.seed(), x, z)
         )
         + 1;
   }

   public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor a, RandomState r) {
      BlockState[] states = new BlockState[200];
      Column column = ThalassaTerrain.column(r.seed(), x, z);

      for (int y = 0; y < states.length; y++) {
         states[y] = state(r.seed(), x, y, z, column);
      }

      return new NoiseColumn(0, states);
   }

   public void spawnOriginalMobs(WorldGenRegion region) {
   }

   public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos p, SamplerContext c) {
      Column col = ThalassaTerrain.column(r.seed(), p.getX(), p.getZ());
      out.add("Thalassa: isla=" + col.island() + ", fondo=" + col.floor() + ", mar=96");
   }
}
