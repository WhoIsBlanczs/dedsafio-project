package ar.hombrosafio.space;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

public final class CubeBlocks {
   public static Block HULL;
   public static Block HULL_PLATE;
   public static Block HULL_VENT;
   public static Block HULL_SEAM;
   public static Block PANEL;
   public static Block PANEL_TRIM;
   public static Block LIGHT;
   public static Block STRIPE;
   public static Block CONDUIT;
   public static Block GLASS;
   public static Block SEAL;
   public static Block FRAME;
   public static Block MACHINE;
   public static Block CORE;
   public static Block CORE_LIT;
   public static Block GREEBLE;
   public static Block HULL_BURNT;
   public static Block LIGHT_DEAD;

   private static Properties base(ResourceKey<Block> key, int light) {
      return Properties.of()
         .setId(key)
         .mapColor(MapColor.COLOR_BLACK)
         .strength(-1.0F, 3600000.0F)
         .noLootTable()
         .sound(SoundType.NETHERITE_BLOCK)
         .lightLevel(s -> light)
         .isValidSpawn((s, l, p, t) -> false);
   }

   private static ResourceKey<Block> key(String name) {
      return ResourceKey.create(Registries.BLOCK, Spaceflight.id(name));
   }

   private static Block block(String name, int light) {
      ResourceKey<Block> k = key(name);
      return add(name, new Block(base(k, light)));
   }

   private static Block add(String name, Block block) {
      Registry.register(BuiltInRegistries.BLOCK, key(name), block);
      ResourceKey<Item> item = ResourceKey.create(Registries.ITEM, Spaceflight.id(name));
      BlockItem blockItem = (BlockItem)Registry.register(
         BuiltInRegistries.ITEM, item, new BlockItem(block, new net.minecraft.world.item.Item.Properties().setId(item))
      );
      blockItem.registerBlocks(Item.BY_BLOCK, blockItem);
      return block;
   }

   public static void register() {
      HULL = block("cube_hull", 0);
      HULL_PLATE = block("cube_hull_plate", 0);
      HULL_VENT = block("cube_hull_vent", 0);
      HULL_SEAM = block("cube_hull_seam", 0);
      PANEL = block("cube_panel", 0);
      PANEL_TRIM = block("cube_panel_trim", 0);
      LIGHT = block("cube_light", 15);
      STRIPE = block("cube_stripe", 4);
      ResourceKey<Block> ck = key("cube_conduit");
      CONDUIT = add("cube_conduit", new RotatedPillarBlock(base(ck, 0)));
      ResourceKey<Block> gk = key("cube_glass");
      GLASS = add("cube_glass", new TransparentBlock(base(gk, 0).sound(SoundType.GLASS).noOcclusion().isRedstoneConductor((s, l, p) -> false)));
      SEAL = block("cube_seal", 6);
      FRAME = block("cube_frame", 0);
      MACHINE = block("cube_machine", 0);
      CORE = block("cube_core", 1);
      CORE_LIT = block("cube_core_lit", 15);
      GREEBLE = block("cube_greeble", 0);
      HULL_BURNT = block("cube_hull_burnt", 0);
      LIGHT_DEAD = block("cube_light_dead", 0);
   }

   private CubeBlocks() {
   }
}
