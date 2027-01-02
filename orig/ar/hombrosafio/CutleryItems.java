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

public final class CutleryItems {
   public static Item CUCHARA;
   public static Item TENEDOR;

   private CutleryItems() {
   }

   public static void register() {
      CUCHARA = registerItem("cuchara");
      TENEDOR = registerItem("tenedor");
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register((ModifyOutput)output -> {
         output.accept(CUCHARA);
         output.accept(TENEDOR);
      });
   }

   private static Item registerItem(String path) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombrosafio", path));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new Properties().setId(key)));
   }
}
