package ar.hombrosafio.handbook;

import ar.hombrosafio.RouletteDifficultyChange;
import java.util.Map;
import java.util.Map.Entry;

public final class HandbookChanges {
   private static final Map<String, String> ICONS = Map.ofEntries(
      new Entry[]{
         Map.entry("ahogamiento_x10", "minecraft:water_bucket"),
         Map.entry("aranas_fuerza_3", "minecraft:spider_eye"),
         Map.entry("aranas_fuerza_4", "minecraft:fermented_spider_eye"),
         Map.entry("aranas_velocidad_1", "minecraft:cobweb"),
         Map.entry("caida_x2", "minecraft:feather"),
         Map.entry("corazones_limbo_una_barra", "hombrosafio:corazon_morado"),
         Map.entry("creepers_cualquier_luz", "minecraft:glowstone"),
         Map.entry("creepers_jurasicos", "minecraft:creeper_head"),
         Map.entry("creepers_nucleares", "minecraft:tnt"),
         Map.entry("creepers_nucleares_10", "minecraft:gunpowder"),
         Map.entry("flashbang_overworld", "minecraft:firework_star"),
         Map.entry("fuego_x10", "minecraft:fire_charge"),
         Map.entry("fuego_x3", "minecraft:blaze_powder"),
         Map.entry("gleba_murcielagos", "modminds:ala_de_murcielago_warden"),
         Map.entry("golems_desactivados", "minecraft:carved_pumpkin"),
         Map.entry("leche_desactivada", "minecraft:milk_bucket"),
         Map.entry("luna_limbo", "minecraft:spyglass"),
         Map.entry("luna_mortal", "minecraft:wither_rose"),
         Map.entry("magma_instakill", "minecraft:magma_block"),
         Map.entry("oxigeno_x5", "minecraft:turtle_helmet"),
         Map.entry("perlas_10", "minecraft:ender_pearl"),
         Map.entry("perlas_ignoran_armadura", "minecraft:ender_eye"),
         Map.entry("phantoms_tnt", "minecraft:phantom_membrane"),
         Map.entry("puertas_sin_aire", "minecraft:oak_door"),
         Map.entry("regeneracion", "minecraft:glistering_melon_slice"),
         Map.entry("sin_brotes", "minecraft:oak_sapling"),
         Map.entry("vacas_sin_leche", "minecraft:bucket"),
         Map.entry("zombificacion", "hombrosafio:pildora_zombificacion"),
         Map.entry("zombis_cualquier_luz", "minecraft:torch"),
         Map.entry("zombis_diamante", "minecraft:diamond_chestplate"),
         Map.entry("zombis_rapidos", "minecraft:rabbit_foot"),
         Map.entry("zombis_trepadores", "minecraft:ladder"),
         Map.entry("botones_mortales", "minecraft:stone_button"),
         Map.entry("placas_mortales", "minecraft:stone_pressure_plate")
      }
   );

   private HandbookChanges() {
   }

   public static String icon(String var0) {
      return (String)ICONS.getOrDefault(var0, "minecraft:paper");
   }

   public static RouletteDifficultyChange byId(String var0) {
      for (RouletteDifficultyChange var4 : RouletteDifficultyChange.values()) {
         if (var4.id.equals(var0)) {
            return var4;
         }
      }

      return null;
   }
}
