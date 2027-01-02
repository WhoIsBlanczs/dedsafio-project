package com.nahuel.hombroafio.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageAttachment;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageSetter;

public class SequoiaFoliagePlacer extends FoliagePlacer {
   public static final MapCodec<SequoiaFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(
      instance -> foliagePlacerParts(instance).apply(instance, SequoiaFoliagePlacer::new)
   );

   public SequoiaFoliagePlacer(IntProvider radius, IntProvider offset) {
      super(radius, offset);
   }

   protected FoliagePlacerType<?> type() {
      return ModFoliagePlacers.SEQUOIA_FOLIAGE_PLACER;
   }

   protected void createFoliage(
      net.minecraft.world.level.LevelSimulatedReader level,
      FoliageSetter foliageSetter,
      RandomSource random,
      net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration treeFeature,
      int maxFreeTreeHeight,
      FoliageAttachment attachment,
      int foliageHeight,
      int foliageRadius,
      int offset
   ) {
      BlockPos center = attachment.pos();
      if (attachment.doubleTrunk()) {
         int spireLayers = 7;

         for (int layer = 0; layer < spireLayers; layer++) {
            int yOffset = spireLayers - 1 - layer;
            int currentRadius;
            if (layer <= 1) {
               currentRadius = 0;
            } else if (layer <= 3) {
               currentRadius = 1;
            } else if (layer <= 5) {
               currentRadius = 2;
            } else {
               currentRadius = 3;
            }

            this.placeLeavesRow(level, foliageSetter, random, treeFeature, center, currentRadius, yOffset, true);
         }
      } else {
         this.placeLeavesRow(level, foliageSetter, random, treeFeature, center, 2, 0, false);
         this.placeLeavesRow(level, foliageSetter, random, treeFeature, center, 1, 1, false);
      }
   }

   public int foliageHeight(RandomSource random, int height, net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration treeFeature) {
      return 7;
   }

   protected boolean shouldSkipLocation(RandomSource random, int localX, int localY, int localZ, int range, boolean large) {
      if (range <= 0) {
         return false;
      } else {
         return localX == range && localZ == range ? true : localX * localX + localZ * localZ > range * range + 1;
      }
   }
}
