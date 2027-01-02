package com.nahuel.hombroafio.worldgen;

import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

public class ModTrunkPlacers {
   public static final TrunkPlacerType<AraucariaTrunkPlacer> ARAUCARIA_TRUNK_PLACER = (TrunkPlacerType<AraucariaTrunkPlacer>)Registry.register(
      BuiltInRegistries.TRUNK_PLACER_TYPE,
      ResourceLocation.fromNamespaceAndPath("hombroafio", "araucaria_trunk_placer"),
      new TrunkPlacerType<>(AraucariaTrunkPlacer.CODEC)
   );
   public static final TrunkPlacerType<SequoiaTrunkPlacer> SEQUOIA_TRUNK_PLACER = (TrunkPlacerType<SequoiaTrunkPlacer>)Registry.register(
      BuiltInRegistries.TRUNK_PLACER_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "sequoia_trunk_placer"), new TrunkPlacerType<>(SequoiaTrunkPlacer.CODEC)
   );

   public static void registerModTrunkPlacers() {
   }
}
