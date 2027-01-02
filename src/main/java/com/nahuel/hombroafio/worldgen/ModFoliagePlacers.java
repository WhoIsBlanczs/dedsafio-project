package com.nahuel.hombroafio.worldgen;

import com.nahuel.hombroafio.HombroafioMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

public class ModFoliagePlacers {
   public static final FoliagePlacerType<AraucariaFoliagePlacer> ARAUCARIA_FOLIAGE_PLACER = (FoliagePlacerType<AraucariaFoliagePlacer>)Registry.register(
      BuiltInRegistries.FOLIAGE_PLACER_TYPE,
      ResourceLocation.fromNamespaceAndPath("hombroafio", "araucaria_foliage_placer"),
      new FoliagePlacerType(AraucariaFoliagePlacer.CODEC)
   );
   public static final FoliagePlacerType<SequoiaFoliagePlacer> SEQUOIA_FOLIAGE_PLACER = (FoliagePlacerType<SequoiaFoliagePlacer>)Registry.register(
      BuiltInRegistries.FOLIAGE_PLACER_TYPE,
      ResourceLocation.fromNamespaceAndPath("hombroafio", "sequoia_foliage_placer"),
      new FoliagePlacerType(SequoiaFoliagePlacer.CODEC)
   );

   public static void registerModFoliagePlacers() {
      HombroafioMod.LOGGER.info("Registrando Foliage Placers de Micosafío!");
   }
}
