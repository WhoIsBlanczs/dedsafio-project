package com.nahuel.hombroafio;

import com.nahuel.hombroafio.block.ModBlocks;
import com.nahuel.hombroafio.entity.ModEntities;
import com.nahuel.hombroafio.item.ModItems;
import com.nahuel.hombroafio.worldgen.ModFoliagePlacers;
import com.nahuel.hombroafio.worldgen.ModTrunkPlacers;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HombroafioMod implements ModInitializer {
   public static final String MOD_ID = "hombroafio";
   public static final Logger LOGGER = LoggerFactory.getLogger("hombroafio");

   public void onInitialize() {
      LOGGER.info("Inicializando Micosafío Mod para Minecraft 1.21.1 con GeckoLib!");
      ModEntities.registerModEntities();
      ModBlocks.registerModBlocks();
      ModItems.registerModItems();
      ModTrunkPlacers.registerModTrunkPlacers();
      ModFoliagePlacers.registerModFoliagePlacers();
   }
}
