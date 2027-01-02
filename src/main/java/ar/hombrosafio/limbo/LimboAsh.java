package ar.hombrosafio.limbo;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

public final class LimboAsh {
   public static Block BLOCK;

   public static void register() {
      ResourceLocation id = Limbo.id("limbo_ash");
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
      BLOCK = (Block)Registry.register(
         BuiltInRegistries.BLOCK, key, new Block(Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.65F).sound(SoundType.SAND))
      );
      Registry.register(
         BuiltInRegistries.ITEM, id, new BlockItem(BLOCK, new net.minecraft.world.item.Item.Properties())
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register((ModifyEntries)out -> out.accept(BLOCK));
   }

   private LimboAsh() {
   }
}
