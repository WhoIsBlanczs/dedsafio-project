package com.nahuel.hombroafio.block;

import com.nahuel.hombroafio.HombroafioMod;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class ModBlocks {
   public static final Block JURASSIC_PORTAL = registerBlock(
      "jurassic_portal", p -> new JurassicPortalBlock(Properties.ofFullCopy(Blocks.NETHER_PORTAL).setId(p))
   );
   public static final Block ANCIENT_OBSIDIAN = registerBlock("ancient_obsidian", p -> new Block(Properties.ofFullCopy(Blocks.OBSIDIAN).setId(p)));
   public static final Block PRIMITIVE_SEQUOIA_LOG = registerBlock(
      "primitive_sequoia_log", p -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG).setId(p))
   );
   public static final Block PRIMITIVE_SEQUOIA_LEAVES = registerBlock(
      "primitive_sequoia_leaves", p -> new Block(Properties.ofFullCopy(Blocks.OAK_LEAVES).setId(p))
   );
   public static final Block JURASSIC_PALM_LOG = registerBlock("jurassic_palm_log", p -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG).setId(p)));
   public static final Block JURASSIC_PALM_LEAVES = registerBlock("jurassic_palm_leaves", p -> new Block(Properties.ofFullCopy(Blocks.OAK_LEAVES).setId(p)));
   public static final Block TREE_FERN_LOG = registerBlock("tree_fern_log", p -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG).setId(p)));
   public static final Block TREE_FERN_LEAVES = registerBlock("tree_fern_leaves", p -> new Block(Properties.ofFullCopy(Blocks.OAK_LEAVES).setId(p)));
   public static final Block ANCESTRAL_ARAUCARIA_LOG = registerBlock(
      "ancestral_araucaria_log", p -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG).setId(p))
   );
   public static final Block ANCESTRAL_ARAUCARIA_LEAVES = registerBlock(
      "ancestral_araucaria_leaves", p -> new Block(Properties.ofFullCopy(Blocks.OAK_LEAVES).setId(p))
   );
   public static final Block AMBER_TREE_LOG = registerBlock("amber_tree_log", p -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG).setId(p)));
   public static final Block AMBER_TREE_LEAVES = registerBlock("amber_tree_leaves", p -> new Block(Properties.ofFullCopy(Blocks.OAK_LEAVES).setId(p)));
   public static final Block GIANT_CYCAD_LOG = registerBlock("giant_cycad_log", p -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_LOG).setId(p)));
   public static final Block GIANT_CYCAD_LEAVES = registerBlock("giant_cycad_leaves", p -> new Block(Properties.ofFullCopy(Blocks.OAK_LEAVES).setId(p)));

   private static Block registerBlock(String name, Function<ResourceKey<Block>, Block> factory) {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("hombroafio", name));
      Block registeredBlock = (Block)Registry.register(BuiltInRegistries.BLOCK, key, (Block)factory.apply(key));
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombroafio", name));
      net.minecraft.world.item.Item.Properties itemProperties = new net.minecraft.world.item.Item.Properties().setId(itemKey);
      Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(registeredBlock, itemProperties));
      return registeredBlock;
   }

   public static void registerModBlocks() {
      HombroafioMod.LOGGER.info("Registering blocks for hombroafio");
   }
}
