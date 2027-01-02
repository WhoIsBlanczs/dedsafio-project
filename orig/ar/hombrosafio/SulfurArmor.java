package ar.hombrosafio;

import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;

public final class SulfurArmor {
   public static final Item HELMET = register("helmet", ArmorType.HELMET);
   public static final Item CHESTPLATE = register("chestplate", ArmorType.CHESTPLATE);
   public static final Item LEGGINGS = register("leggings", ArmorType.LEGGINGS);
   public static final Item BOOTS = register("boots", ArmorType.BOOTS);
   public static final List<Item> SET = List.of(HELMET, CHESTPLATE, LEGGINGS, BOOTS);

   private static Item register(String piece, ArmorType type) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombrosafio", "sulfur_" + piece));
      return (Item)Registry.register(
         BuiltInRegistries.ITEM, key, new SulfurArmorItem(new Properties().setId(key).fireResistant().humanoidArmor(ArmorMaterials.NETHERITE, type), piece)
      );
   }

   public static void register() {
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register((ModifyOutput)output -> SET.forEach(output::accept));
   }

   public static void give(ServerPlayer player) {
      for (Item item : SET) {
         ItemStack stack = new ItemStack(item);
         if (!player.getInventory().add(stack)) {
            player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack));
         }
      }
   }

   private SulfurArmor() {
   }
}
