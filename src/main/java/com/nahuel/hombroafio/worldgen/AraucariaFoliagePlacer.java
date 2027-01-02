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

public class AraucariaFoliagePlacer extends FoliagePlacer {
   public static final MapCodec<AraucariaFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(
      instance -> foliagePlacerParts(instance).apply(instance, AraucariaFoliagePlacer::new)
   );

   public AraucariaFoliagePlacer(IntProvider radius, IntProvider offset) {
      super(radius, offset);
   }

   protected FoliagePlacerType<?> type() {
      return ModFoliagePlacers.ARAUCARIA_FOLIAGE_PLACER;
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
      this.placeLeavesRow(level, foliageSetter, random, treeFeature, center, foliageRadius, 0, attachment.doubleTrunk());
      if (foliageRadius > 1) {
         this.placeLeavesRow(level, foliageSetter, random, treeFeature, center, foliageRadius - 1, 1, attachment.doubleTrunk());
      }
   }

   public int foliageHeight(RandomSource random, int height, net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration treeFeature) {
      return 2;
   }

   protected boolean shouldSkipLocation(RandomSource random, int localX, int localY, int localZ, int range, boolean large) {
      return localX == range && localZ == range && range > 0 ? true : localX * localX + localZ * localZ > range * range + 1;
   }
}
