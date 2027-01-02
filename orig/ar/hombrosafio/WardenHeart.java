package ar.hombrosafio;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public final class WardenHeart {
   public static Item ITEM;

   private WardenHeart() {
   }

   public static void register() {
      Identifier id = Identifier.fromNamespaceAndPath("hombrosafio", "warden_heart");
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
      ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new Properties().setId(key)));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register((ModifyOutput)out -> out.accept(ITEM));
   }
}
