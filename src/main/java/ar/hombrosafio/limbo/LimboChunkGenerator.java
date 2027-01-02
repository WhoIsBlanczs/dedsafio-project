package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

public final class LimboChunkGenerator extends ChunkGenerator {
   public static final MapCodec<LimboChunkGenerator> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(LimboChunkGenerator::new, g -> g.biomeSource);
   private volatile LimboChunkGenerator.Plan plan;

   public LimboChunkGenerator(BiomeSource biome) {
      super(biome);
   }

   public LimboLayout layout(long seed) {
      LimboChunkGenerator.Plan p = this.plan;
      if (p == null || p.seed != seed) {
         p = new LimboChunkGenerator.Plan(seed, new LimboLayout(seed));
         this.plan = p;
      }

      return p.layout;
   }

   protected MapCodec<? extends ChunkGenerator> codec() {
      return CODEC;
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
      LimboLayout layout = this.layout(random.seed());
      MutableBlockPos pos = new MutableBlockPos();

      for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos().getMaxBlockX(); x++) {
         for (int z = chunk.getPos().getMinBlockZ(); z <= chunk.getPos().getMaxBlockZ(); z++) {
            for (int y = 0; y < 160; y++) {
               BlockState s = layout.state(x, y, z);
               if (!s.isAir()) {
                  P.setBlockState(chunk, pos.set(x, y, z), s);
               }
            }
         }
      }

      Heightmap.primeHeightmaps(chunk, Set.of(Types.OCEAN_FLOOR_WG, Types.WORLD_SURFACE_WG));
      return CompletableFuture.completedFuture(chunk);
   }

   public int getGenDepth() {
      return 160;
   }

   public int getMinY() {
      return 0;
   }

   public int getSeaLevel() {
      return 35;
   }

   public int getBaseHeight(int x, int z, Types type, LevelHeightAccessor a, RandomState r) {
      LimboLayout l = this.layout(r.seed());

      for (int y = 159; y >= 0; y--) {
         if (type.isOpaque().test(l.state(x, y, z))) {
            return y + 1;
         }
      }

      return 0;
   }

   public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor a, RandomState r) {
      BlockState[] s = new BlockState[160];
      LimboLayout l = this.layout(r.seed());

      for (int y = 0; y < 160; y++) {
         s[y] = l.state(x, y, z);
      }

      return new NoiseColumn(0, s);
   }

   public void spawnOriginalMobs(WorldGenRegion r) {
   }

   public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos p, SamplerContext c) {
      out.add("Limbo: laberinto / corredor / torres");
   }

   private record Plan(long seed, LimboLayout layout) {
   }
}
