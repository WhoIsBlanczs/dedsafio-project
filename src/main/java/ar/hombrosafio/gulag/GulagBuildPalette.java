package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;

public final class GulagBuildPalette {
   private static Set<Item> items;

   public static void register() {
      Registry.register(
         BuiltInRegistries.CREATIVE_MODE_TAB,
         ResourceLocation.fromNamespaceAndPath("hombrosafio", "build_battle"),
         FabricItemGroup.builder()
            .title(Component.literal("Build Battle · Materiales"))
            .icon(() -> new ItemStack(Items.BRICKS))
            .displayItems((parameters, output) -> items().forEach(output::accept))
            .build()
      );
   }

   public static Set<Item> items() {
      if (items != null) {
         return items;
      }

      LinkedHashSet<Item> result = new LinkedHashSet();
      String[] colors = new String[]{
         "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
      };

      for (String c : colors) {
         for (String suffix : List.of("wool", "concrete", "terracotta", "stained_glass", "stained_glass_pane", "glazed_terracotta", "carpet")) {
            add(result, c + "_" + suffix);
         }
      }

      for (String wood : List.of(
         new String[]{"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped"}
      )) {
         for (String suffix : List.of("planks", "stairs", "slab", "fence", "fence_gate", "log", "wood", "stem", "hyphae", "leaves")) {
            add(result, wood + "_" + suffix);
         }

         for (String suffix : List.of("log", "wood", "stem", "hyphae")) {
            add(result, "stripped_" + wood + "_" + suffix);
         }
      }

      for (String stone : List.of(
         new String[]{
            "stone",
            "smooth_stone",
            "cobblestone",
            "mossy_cobblestone",
            "stone_brick",
            "mossy_stone_brick",
            "granite",
            "polished_granite",
            "diorite",
            "polished_diorite",
            "andesite",
            "polished_andesite",
            "deepslate_brick",
            "deepslate_tile",
            "cobbled_deepslate",
            "polished_deepslate",
            "brick",
            "mud_brick",
            "sandstone",
            "smooth_sandstone",
            "red_sandstone",
            "smooth_red_sandstone",
            "quartz",
            "smooth_quartz",
            "prismarine",
            "prismarine_brick",
            "dark_prismarine",
            "purpur",
            "end_stone_brick",
            "blackstone",
            "polished_blackstone",
            "polished_blackstone_brick",
            "nether_brick",
            "red_nether_brick"
         }
      )) {
         add(result, stone);
         add(result, stone + "s");

         for (String suffix : List.of("stairs", "slab", "wall")) {
            add(result, stone + "_" + suffix);
         }
      }

      for (String name : List.of(
         new String[]{
            "terracotta",
            "glass",
            "glass_pane",
            "glowstone",
            "sea_lantern",
            "shroomlight",
            "bone_block",
            "quartz_block",
            "quartz_pillar",
            "chiseled_quartz_block",
            "purpur_block",
            "end_stone",
            "obsidian",
            "crying_obsidian",
            "iron_block",
            "gold_block",
            "diamond_block",
            "emerald_block",
            "lapis_block",
            "copper_block",
            "exposed_copper",
            "weathered_copper",
            "oxidized_copper",
            "waxed_copper_block",
            "waxed_oxidized_copper",
            "dirt",
            "grass_block",
            "coarse_dirt",
            "rooted_dirt",
            "podzol",
            "mycelium",
            "moss_block",
            "snow_block",
            "packed_ice",
            "blue_ice",
            "white_carpet",
            "red_carpet",
            "green_carpet",
            "torch",
            "lantern",
            "iron_bars",
            "chain",
            "hay_block",
            "dried_kelp_block",
            "honeycomb_block",
            "magma_block",
            "netherrack",
            "red_mushroom_block",
            "brown_mushroom_block",
            "mushroom_stem"
         }
      )) {
         add(result, name);
      }

      items = Collections.unmodifiableSet(result);
      return items;
   }

   private static void add(Set<Item> result, String name) {
      Item item = (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("minecraft", name));
      if (item instanceof BlockItem block && !(block.getBlock() instanceof EntityBlock)) {
         result.add(item);
      }
   }

   public static boolean allowed(ItemStack stack) {
      return stack.isEmpty() || items().contains(stack.getItem()) && stack.getComponentsPatch().isEmpty();
   }
}
