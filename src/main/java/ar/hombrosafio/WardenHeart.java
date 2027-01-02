package ar.hombrosafio;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public final class WardenHeart {
   public static Item ITEM;

   private WardenHeart() {
   }

   public static void register() {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("hombrosafio", "warden_heart");
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
      ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new Properties()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> out.accept(ITEM));
   }
}
