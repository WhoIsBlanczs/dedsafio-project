package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.Feature;

public final class JurassicEntrance extends Feature<net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration> {
   public JurassicEntrance() {
      super(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC);
   }

   public static final JurassicEntrance INSTANCE = new JurassicEntrance();

   public boolean place(net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration> c$) {
      return false;
   }

   public static int bottomY(LevelHeightAccessor level) {
      return P.getMinY(level) + 2;
   }

   public static int surfaceY(WorldGenLevel level, int x, int z) {
      int y;
      for (y = level.getHeight(level instanceof ServerLevel ? Types.WORLD_SURFACE : Types.WORLD_SURFACE_WG, x, z) - 1; y > P.getMinY(level); y--) {
         BlockPos pos = new BlockPos(x, y, z);
         BlockState state = level.getBlockState(pos);
         if (!level.getFluidState(pos).isEmpty()
            || !state.isAir()
               && !state.canBeReplaced()
               && !state.is(BlockTags.LEAVES)
               && !state.is(BlockTags.LOGS)
               && !state.is(Blocks.RED_MUSHROOM_BLOCK)
               && !state.is(Blocks.BROWN_MUSHROOM_BLOCK)
               && !state.is(Blocks.MUSHROOM_STEM)) {
            break;
         }
      }

      return y + 1;
   }

   public static void carve(WorldGenLevel l, BlockPos center, int top) {
      int x = center.getX();
      int z = center.getZ();
      int bottom = center.getY();
      if (top <= bottom + 6) {
         throw new IllegalArgumentException("Jurassic shaft surface must be above its bottom; load the terrain before querying its height.");
      }

      for (int dx = -18; dx <= 18; dx++) {
         for (int dz = -18; dz <= 18; dz++) {
            double r = Math.hypot(dx, dz);
            if (!(r > 18.0)) {
               int clearTo = Math.max(
                  top + 8, Math.min(top + 32, l.getHeight(l instanceof ServerLevel ? Types.WORLD_SURFACE : Types.WORLD_SURFACE_WG, x + dx, z + dz) + 1)
               );

               for (int y = bottom; y < clearTo; y++) {
                  BlockPos p = new BlockPos(x + dx, y, z + dz);
                  if (r < 16.0) {
                     l.setBlock(p, y <= bottom + 1 ? JurassicContent.block("transition_mist").defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                  } else if (y < top - 3) {
                     l.setBlock(p, JurassicContent.block("ancestral_rock").defaultBlockState(), 2);
                  }
               }

               if (bottom == bottomY(l)) {
                  l.setBlock(new BlockPos(x + dx, P.getMinY(l), z + dz), Blocks.BEDROCK.defaultBlockState(), 2);
                  l.setBlock(new BlockPos(x + dx, bottom - 1, z + dz), Blocks.BEDROCK.defaultBlockState(), 2);
               } else {
                  l.setBlock(new BlockPos(x + dx, bottom - 1, z + dz), JurassicContent.block("ancestral_rock").defaultBlockState(), 2);
               }
            }
         }
      }

      l.setBlock(center.below(), JurassicContent.block("rope_anchor").defaultBlockState(), 2);

      for (int dx : new int[]{-14, 14}) {
         for (int y = bottom + 2; y <= top + 2; y++) {
            l.setBlock(new BlockPos(x + dx, y, z), JurassicContent.block("rope").defaultBlockState(), 2);
         }

         for (int n = 14; n <= 19; n++) {
            l.setBlock(
               new BlockPos(x + (dx < 0 ? -n : n), top + 3, z),
               (BlockState)JurassicContent.block("rope_anchor").defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X),
               2
            );
         }

         for (int n = 15; n <= 19; n++) {
            l.setBlock(
               new BlockPos(x + (dx < 0 ? -n : n), top, z),
               (BlockState)JurassicContent.block("rope_anchor").defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X),
               2
            );
         }
      }

      JurassicTravel.noteEntrance(l.getLevel(), center, top);
   }
}
