package ar.hombrosafio.dungeon;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;

public final class DungeonItems {
   public static Item LIZARD_TAIL;
   public static Item CRYPT_NECKLACE;

   private DungeonItems() {
   }

   public static void register() {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, DungeonCreatures.id("lizard_tail"));
      LIZARD_TAIL = (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new Properties().setId(key).stacksTo(64)));
      ResourceKey<Item> necklaceKey = ResourceKey.create(Registries.ITEM, DungeonCreatures.id("crypt_necklace"));
      CRYPT_NECKLACE = (Item)Registry.register(
         BuiltInRegistries.ITEM, necklaceKey, new Item(new Properties().setId(necklaceKey).stacksTo(1).rarity(Rarity.RARE))
      );
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register((ModifyOutput)out -> out.accept(LIZARD_TAIL));
   }
}
