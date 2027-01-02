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

public class SequoiaTrunkPlacer extends TrunkPlacer {
   public static final MapCodec<SequoiaTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(
      instance -> trunkPlacerParts(instance).apply(instance, SequoiaTrunkPlacer::new)
   );

   public SequoiaTrunkPlacer(int baseHeight, int heightRandA, int heightRandB) {
      super(baseHeight, heightRandA, heightRandB);
   }

   protected TrunkPlacerType<?> type() {
      return ModTrunkPlacers.SEQUOIA_TRUNK_PLACER;
   }

   public List<FoliageAttachment> placeTrunk(
      LevelSimulatedReader level, BiConsumer<BlockPos, BlockState> blockSetter, RandomSource random, int freeTreeHeight, BlockPos pos, TreeConfiguration treeFeature
   ) {
      List<FoliageAttachment> attachments = new ArrayList();

      for (int x = 0; x <= 1; x++) {
         for (int z = 0; z <= 1; z++) {
            setDirtAt(level, blockSetter, random, pos.offset(x, -1, z), treeFeature);
         }
      }

      for (int y = 0; y < freeTreeHeight; y++) {
         this.placeLog(level, blockSetter, random, pos.offset(0, y, 0), treeFeature);
         this.placeLog(level, blockSetter, random, pos.offset(1, y, 0), treeFeature);
         this.placeLog(level, blockSetter, random, pos.offset(0, y, 1), treeFeature);
         this.placeLog(level, blockSetter, random, pos.offset(1, y, 1), treeFeature);
      }

      int[][] buttressOffsets = new int[][]{{0, -1}, {1, -1}, {0, 2}, {1, 2}, {-1, 0}, {-1, 1}, {2, 0}, {2, 1}};

      for (int[] offset : buttressOffsets) {
         this.placeLog(level, blockSetter, random, pos.offset(offset[0], 0, offset[1]), treeFeature);
         setDirtAt(level, blockSetter, random, pos.offset(offset[0], -1, offset[1]), treeFeature);
         if (random.nextBoolean()) {
            this.placeLog(level, blockSetter, random, pos.offset(offset[0], 1, offset[1]), treeFeature);
         }
      }

      int[][] cornerOffsets = new int[][]{{-1, -1}, {2, -1}, {-1, 2}, {2, 2}};

      for (int[] offset : cornerOffsets) {
         if (random.nextInt(3) != 0) {
            this.placeLog(level, blockSetter, random, pos.offset(offset[0], 0, offset[1]), treeFeature);
            setDirtAt(level, blockSetter, random, pos.offset(offset[0], -1, offset[1]), treeFeature);
         }
      }

      int branchStartY = (int)(freeTreeHeight * 0.55);
      int[][] branchDirs = new int[][]{{0, -1}, {1, 0}, {0, 1}, {-1, 0}, {1, -1}, {1, 1}, {-1, 1}, {-1, -1}};
      int dirIndex = random.nextInt(branchDirs.length);

      for (int y = branchStartY; y < freeTreeHeight - 3; y += 2 + random.nextInt(2)) {
         int[] dir = branchDirs[dirIndex % branchDirs.length];
         dirIndex++;
         int branchLen = 2 + random.nextInt(2);
         int originX = dir[0] > 0 ? 1 : 0;
         int originZ = dir[1] > 0 ? 1 : 0;
         BlockPos currentPos = pos.offset(originX, y, originZ);

         for (int step = 1; step <= branchLen; step++) {
            currentPos = currentPos.offset(dir[0], step == branchLen && random.nextBoolean() ? 1 : 0, dir[1]);
            this.placeLog(level, blockSetter, random, currentPos, treeFeature);
         }

         attachments.add(new FoliageAttachment(currentPos.above(), 0, false));
      }

      attachments.add(new FoliageAttachment(pos.offset(0, freeTreeHeight, 0), 1, true));
      return attachments;
   }
}
