package com.nahuel.hombroafio.worldgen;

import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageAttachment;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

public class AraucariaTrunkPlacer extends TrunkPlacer {
   public static final MapCodec<AraucariaTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(
      instance -> trunkPlacerParts(instance).apply(instance, AraucariaTrunkPlacer::new)
   );

   public AraucariaTrunkPlacer(int baseHeight, int heightRandA, int heightRandB) {
      super(baseHeight, heightRandA, heightRandB);
   }

   protected TrunkPlacerType<?> type() {
      return ModTrunkPlacers.ARAUCARIA_TRUNK_PLACER;
   }

   public List<FoliageAttachment> placeTrunk(
      LevelSimulatedReader level, BiConsumer<BlockPos, BlockState> blockSetter, RandomSource random, int freeTreeHeight, BlockPos pos, TreeConfiguration treeFeature
   ) {
      setDirtAt(level, blockSetter, random, pos.below(), treeFeature);
      List<FoliageAttachment> attachments = new ArrayList();

      for (int y = 0; y < freeTreeHeight; y++) {
         this.placeLog(level, blockSetter, random, pos.above(y), treeFeature);
      }

      attachments.add(new FoliageAttachment(pos.above(freeTreeHeight), 0, false));
      int branchStartY = freeTreeHeight - (5 + random.nextInt(2));
      if (branchStartY < 6) {
         branchStartY = 6;
      }

      int[][] cardinalDirs = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

      for (int[] dir : cardinalDirs) {
         int dx = dir[0];
         int dz = dir[1];
         int reach = 4;
         this.placeLog(level, blockSetter, random, pos.offset(dx, branchStartY, dz), treeFeature);
         this.placeLog(level, blockSetter, random, pos.offset(dx * 2, branchStartY, dz * 2), treeFeature);
         this.placeLog(level, blockSetter, random, pos.offset(dx * 3, branchStartY + 1, dz * 3), treeFeature);
         this.placeLog(level, blockSetter, random, pos.offset(dx * reach, branchStartY + 2, dz * reach), treeFeature);
         int endY = freeTreeHeight + (random.nextInt(2) - 1);

         for (int y = branchStartY + 3; y <= endY; y++) {
            this.placeLog(level, blockSetter, random, pos.offset(dx * reach, y, dz * reach), treeFeature);
         }

         attachments.add(new FoliageAttachment(pos.offset(dx * reach, endY + 1, dz * reach), 0, false));
      }

      int[][] diagonalDirs = new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}};

      for (int[] dir : diagonalDirs) {
         int dx = dir[0];
         int dz = dir[1];
         int reach = 3;
         this.placeLog(level, blockSetter, random, pos.offset(dx, branchStartY, dz), treeFeature);
         this.placeLog(level, blockSetter, random, pos.offset(dx * 2, branchStartY + 1, dz * 2), treeFeature);
         this.placeLog(level, blockSetter, random, pos.offset(dx * reach, branchStartY + 2, dz * reach), treeFeature);
         int endY = freeTreeHeight + (random.nextInt(2) - 1);

         for (int y = branchStartY + 3; y <= endY; y++) {
            this.placeLog(level, blockSetter, random, pos.offset(dx * reach, y, dz * reach), treeFeature);
         }

         attachments.add(new FoliageAttachment(pos.offset(dx * reach, endY + 1, dz * reach), 0, false));
      }

      return attachments;
   }
}
