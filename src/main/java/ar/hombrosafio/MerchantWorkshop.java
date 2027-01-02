package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;

public final class MerchantWorkshop {
   public static Block DILITIO_BLOCK;
   public static Item DILITIO_BLOCK_ITEM;
   public static StructureType<MerchantWorkshopStructure> STRUCTURE_TYPE;
   public static StructurePieceType PIECE_TYPE;

   private MerchantWorkshop() {
   }

   public static void register() {
      ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id("bloque_dilitio"));
      DILITIO_BLOCK = (Block)Registry.register(
         BuiltInRegistries.BLOCK,
         blockKey,
         new Block(Properties.of().mapColor(MapColor.EMERALD).strength(3.0F, 5.0F).sound(SoundType.AMETHYST).requiresCorrectToolForDrops())
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("bloque_dilitio"));
      DILITIO_BLOCK_ITEM = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         itemKey,
         new BlockItem(DILITIO_BLOCK, P.useBlockDescriptionPrefix(new net.minecraft.world.item.Item.Properties()))
      );
      ((BlockItem)DILITIO_BLOCK_ITEM).registerBlocks(Item.BY_BLOCK, DILITIO_BLOCK_ITEM);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register((ModifyEntries)output -> output.accept(DILITIO_BLOCK_ITEM));
      StructureType<MerchantWorkshopStructure> type = () -> MerchantWorkshopStructure.CODEC;
      STRUCTURE_TYPE = (StructureType<MerchantWorkshopStructure>)Registry.register(BuiltInRegistries.STRUCTURE_TYPE, id("taller_robot"), type);
      StructurePieceType pieceType = (context, tag) -> new MerchantWorkshopPiece(tag);
      PIECE_TYPE = (StructurePieceType)Registry.register(BuiltInRegistries.STRUCTURE_PIECE, id("taller_robot"), pieceType);
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }
}
