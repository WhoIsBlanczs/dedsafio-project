package ar.hombrosafio.handbook;

import ar.hombrosafio.compat.RecipeDisplay;
import ar.hombrosafio.compat.P;
import net.minecraft.server.packs.resources.ResourceManager.Empty;
import ar.hombrosafio.handbook.HandbookPayload.RecipeInfo;
import ar.hombrosafio.limbo.LimboAccess;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class HandbookCatalog {
   public static final List<HandbookCatalog.Section> SECTIONS = List.of(
      new HandbookCatalog.Section(
         "jungle",
         "jungle_chestplate",
         List.of(
            new String[]{
               "primitive_fiber",
               "primitive_cloth",
               "primitive_glue",
               "reinforced_rope",
               "large_scale",
               "calcium",
               "bone_necklace",
               "preservation_fruit",
               "primitive_bag",
               "colossus_shield",
               "compressed_crystal",
               "ancestral_upgrade_template",
               "fang_sword",
               "jungle_helmet",
               "jungle_chestplate",
               "jungle_leggings",
               "jungle_boots"
            }
         )
      ),
      new HandbookCatalog.Section(
         "gleba",
         "glebanoid_chestplate",
         List.of(
            new String[]{
               "glebanoid_fiber",
               "glebanoid_rope",
               "greased_leather",
               "gleba_lung_membrane",
               "glebanoid_meat",
               "glebanoid_heart",
               "glebanoid_lungs",
               "dilithium_torch",
               "glebanoid_bag",
               "glebanoid_bow",
               "glebanoid_sword",
               "glebanoid_upgrade_template",
               "glebanoid_helmet",
               "glebanoid_chestplate",
               "glebanoid_leggings",
               "glebanoid_boots"
            }
         )
      ),
      new HandbookCatalog.Section(
         "limbo",
         "limbo_chestplate",
         List.of(
            new String[]{
               "polvo_rojo",
               "polvo_negro",
               "polvo_blanco",
               "polvo_amarillo",
               "polvo_fantasmal",
               "lingote_espectral",
               "limbo_soul_collector",
               "limbo_trident_handle",
               "limbo_trident_head",
               "limbo_trident",
               "limbo_upgrade_template",
               "limbo_helmet",
               "limbo_chestplate",
               "limbo_leggings",
               "limbo_boots"
            }
         )
      ),
      new HandbookCatalog.Section(
         "magic",
         "magic_chestplate",
         List.of(
            new String[]{
               "cristal_magia",
               "cristal_magia_azul",
               "cristal_magia_naranja",
               "cristal_magia_verde",
               "cristal_magia_amarillo",
               "magic_upgrade_template",
               "magic_helmet",
               "magic_chestplate",
               "magic_leggings",
               "magic_boots",
               "magic_sword",
               "magic_bow"
            }
         )
      ),
      new HandbookCatalog.Section(
         "space",
         "spaceship",
         List.of(
            new String[]{
               "spaceship_engine",
               "spaceship_cabin",
               "spaceship_windshield",
               "spaceship_control_panel",
               "spaceship_wing",
               "spaceship_tail",
               "spaceship",
               "launch_pad",
               "space_suit_helmet",
               "space_suit_chestplate",
               "space_suit_leggings",
               "space_suit_boots",
               "phora_pistol",
               "phora_blaster",
               "phora_sniper"
            }
         )
      ),
      new HandbookCatalog.Section(
         "thalassa", "oxygen_tank_medium", List.of("oxygen_tank_small", "oxygen_tank_medium", "oxygen_tank_large", "oxygen_tank_abyssal", "oxygen_station")
      ),
      new HandbookCatalog.Section(
         "industry", "compressor", List.of("compressor", "steel_ingot", "steel_plate", "oil_extractor", "distillation_tower", "empty_fuel_canister")
      ),
      new HandbookCatalog.Section(
         "other", "netherite_hammer", List.of("netherite_hammer", "warden_bow", "corazon_dorado", "chest_protection_kit", "cuchara", "pildora_zombificacion")
      )
   );

   private HandbookCatalog() {
   }

   public static Map<String, List<HandbookCatalog.Entry>> usedIn(List<HandbookCatalog.Entry> entries) {
      Map<String, LinkedHashSet<HandbookCatalog.Entry>> uses = new HashMap();

      for (HandbookCatalog.Entry entry : entries) {
         for (HandbookCatalog.Preview preview : entry.recipes()) {
            for (int i = 0; i < preview.slots().size(); i++) {
               if (i != 1 || !preview.kind().equals("furnace")) {
                  for (ItemStack stack : (List<ItemStack>)preview.slots().get(i)) {
                     if (!stack.isEmpty()) {
                        ((LinkedHashSet)uses.computeIfAbsent(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), k -> new LinkedHashSet())).add(entry);
                     }
                  }
               }
            }
         }
      }

      Map<String, List<HandbookCatalog.Entry>> out = new HashMap();
      uses.forEach((id, set) -> out.put(id, List.copyOf(set)));
      return out;
   }

   private static int[] rank(String id) {
      String path = id.startsWith("hombrosafio:") ? id.substring("hombrosafio:".length()) : id;

      for (int s = 0; s < SECTIONS.size(); s++) {
         int at = ((HandbookCatalog.Section)SECTIONS.get(s)).items().indexOf(path);
         if (at >= 0) {
            return new int[]{s, at};
         }
      }

      return new int[]{SECTIONS.size() - 1, Integer.MAX_VALUE};
   }

   public static List<HandbookCatalog.Entry> build(Level level, List<String> items, List<RecipeInfo> recipes) {
      Map<String, List<HandbookCatalog.Preview>> byItem = new LinkedHashMap();

      for (String id : items) {
         byItem.put(id, new ArrayList());
      }

      for (RecipeInfo info : recipes) {
         if (!LimboAccess.hiddenRecipe(ResourceLocation.tryParse(info.id()))) {
            RecipeDisplay display = info.display();
            String kind = display.kind().equals("furnace") && info.inputCount() > 0 ? "compressor" : display.kind();
            List<List<ItemStack>> resolved = display.slots();
            ItemStack station = display.station().copy();

            for (ItemStack result : display.results()) {
               if (!result.isEmpty()) {
                  String id = BuiltInRegistries.ITEM.getKey(result.getItem()).toString();
                  if (byItem.containsKey(id)) {
                     ((List)byItem.get(id))
                        .add(
                           new HandbookCatalog.Preview(
                              kind,
                              resolved,
                              result.copy(),
                              station,
                              info.inputCount(),
                              info.amberCount(),
                              display.duration()
                           )
                        );
                  }
               }
            }
         }
      }

      ArrayList<HandbookCatalog.Entry> entries = new ArrayList();
      byItem.forEach(
         (idx, previews) -> {
            if (!previews.isEmpty()) {
               ResourceLocation key = ResourceLocation.tryParse(idx);
               if (key != null) {
                  Item item = (Item)P.getValue(BuiltInRegistries.ITEM, key);
                  if (item != null && !item.getDefaultInstance().isEmpty()) {
                     entries.add(
                        new HandbookCatalog.Entry(
                           idx, item.getDefaultInstance().copy(), List.copyOf(previews), ((HandbookCatalog.Section)SECTIONS.get(rank(idx)[0])).key()
                        )
                     );
                  }
               }
            }
         }
      );
      entries.sort(
         Comparator.comparingInt((HandbookCatalog.Entry entry) -> rank(entry.id())[0])
            .thenComparingInt((HandbookCatalog.Entry entry) -> rank(entry.id())[1])
            .thenComparing(entry -> entry.item().getHoverName().getString(), String.CASE_INSENSITIVE_ORDER)
            .thenComparing((HandbookCatalog.Entry e) -> e.id())
      );
      return List.copyOf(entries);
   }

   public record Entry(String id, ItemStack item, List<HandbookCatalog.Preview> recipes, String section) {
   }

   public record Preview(String kind, List<List<ItemStack>> slots, ItemStack result, ItemStack station, int inputCount, int amberCount, int duration) {
   }

   public record Section(String key, String icon, List<String> items) {
   }
}
