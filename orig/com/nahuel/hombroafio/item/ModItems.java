package com.nahuel.hombroafio.item;

import com.nahuel.hombroafio.HombroafioMod;
import com.nahuel.hombroafio.block.ModBlocks;
import com.nahuel.hombroafio.entity.ModEntities;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

public class ModItems {
   public static final Item VOID_STALKER_SPAWN_EGG = registerSpawnEgg("void_stalker_spawn_egg", ModEntities.VOID_STALKER);
   public static final Item SULFUR_CREEPER_SPAWN_EGG = registerSpawnEgg("sulfur_creeper_spawn_egg", ModEntities.SULFUR_CREEPER);
   public static final Item CLOCKWORK_GOLEM_SPAWN_EGG = registerSpawnEgg("clockwork_golem_spawn_egg", ModEntities.CLOCKWORK_GOLEM);
   public static final Item SULFUR_ZOMBIE_SPAWN_EGG = registerSpawnEgg("sulfur_zombie_spawn_egg", ModEntities.SULFUR_ZOMBIE);
   public static final Item SULFUR_SKELETON_SPAWN_EGG = registerSpawnEgg("sulfur_skeleton_spawn_egg", ModEntities.SULFUR_SKELETON);
   public static final Item SULFUR_SPIDER_SPAWN_EGG = registerSpawnEgg("sulfur_spider_spawn_egg", ModEntities.SULFUR_SPIDER);
   public static final Item SULFUR_GOLEM_SPAWN_EGG = registerSpawnEgg("sulfur_golem_spawn_egg", ModEntities.SULFUR_GOLEM);
   public static final Item DAPPLED_CREEPER_SPAWN_EGG = registerSpawnEgg("dappled_creeper_spawn_egg", ModEntities.DAPPLED_CREEPER);
   public static final Item DAPPLED_ZOMBIE_SPAWN_EGG = registerSpawnEgg("dappled_zombie_spawn_egg", ModEntities.DAPPLED_ZOMBIE);
   public static final Item DAPPLED_SKELETON_SPAWN_EGG = registerSpawnEgg("dappled_skeleton_spawn_egg", ModEntities.DAPPLED_SKELETON);
   public static final Item DAPPLED_SPIDER_SPAWN_EGG = registerSpawnEgg("dappled_spider_spawn_egg", ModEntities.DAPPLED_SPIDER);
   public static final Item DAPPLED_TREANT_SPAWN_EGG = registerSpawnEgg("dappled_treant_spawn_egg", ModEntities.DAPPLED_TREANT);
   public static final ArmorMaterial SULFUR_ARMOR_MATERIAL = new ArmorMaterial(
      37,
      ArmorMaterials.makeDefense(3, 6, 8, 3, 11),
      15,
      SoundEvents.ARMOR_EQUIP_NETHERITE,
      3.0F,
      0.1F,
      ItemTags.REPAIRS_NETHERITE_ARMOR,
      ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath("hombroafio", "sulfur"))
   );
   public static final ArmorMaterial DAPPLED_ARMOR_MATERIAL = new ArmorMaterial(
      35,
      ArmorMaterials.makeDefense(3, 6, 8, 3, 11),
      15,
      SoundEvents.ARMOR_EQUIP_GENERIC,
      2.5F,
      0.1F,
      ItemTags.REPAIRS_COPPER_ARMOR,
      ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath("hombroafio", "dappled"))
   );
   public static final Item PRIMORDIAL_ELIXIR = registerItem(
      "primordial_elixir", new PrimordialElixirItem(new Properties().setId(createItemKey("primordial_elixir")))
   );
   public static final Item PALM_FRUIT = registerItem(
      "palm_fruit", new Item(new Properties().setId(createItemKey("palm_fruit")).food(new Builder().nutrition(4).saturationModifier(0.3F).build()))
   );
   public static final Item PRIMITIVE_BERRY = registerItem(
      "primitive_berry", new Item(new Properties().setId(createItemKey("primitive_berry")).food(new Builder().nutrition(2).saturationModifier(0.3F).build()))
   );
   public static final Item INSECT_AMBER = registerItem("insect_amber", new Item(new Properties().setId(createItemKey("insect_amber"))));
   public static final Item FERN_SPORES = registerItem("fern_spores", new Item(new Properties().setId(createItemKey("fern_spores"))));
   public static final Item ARAUCARIA_RESIN = registerItem("araucaria_resin", new Item(new Properties().setId(createItemKey("araucaria_resin"))));
   public static final Item CYCAD_CONE = registerItem("cycad_cone", new Item(new Properties().setId(createItemKey("cycad_cone"))));
   public static final Item SULFUR_HELMET = registerArmorItem("sulfur_helmet", ArmorType.HELMET);
   public static final Item SULFUR_CHESTPLATE = registerArmorItem("sulfur_chestplate", ArmorType.CHESTPLATE);
   public static final Item SULFUR_LEGGINGS = registerArmorItem("sulfur_leggings", ArmorType.LEGGINGS);
   public static final Item SULFUR_BOOTS = registerArmorItem("sulfur_boots", ArmorType.BOOTS);
   public static final Item DAPPLED_HELMET = registerDappledArmorItem("dappled_helmet", ArmorType.HELMET);
   public static final Item DAPPLED_CHESTPLATE = registerDappledArmorItem("dappled_chestplate", ArmorType.CHESTPLATE);
   public static final Item DAPPLED_LEGGINGS = registerDappledArmorItem("dappled_leggings", ArmorType.LEGGINGS);
   public static final Item DAPPLED_BOOTS = registerDappledArmorItem("dappled_boots", ArmorType.BOOTS);

   private static ResourceKey<Item> createItemKey(String name) {
      return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombroafio", name));
   }

   private static Item registerItem(String name, Item item) {
      return (Item)Registry.register(BuiltInRegistries.ITEM, createItemKey(name), item);
   }

   private static Item registerSpawnEgg(String name, EntityType<?> entityType) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombroafio", name));
      Properties properties = new Properties().setId(key).spawnEgg(entityType);
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(properties));
   }

   private static Item registerArmorItem(String name, ArmorType armorType) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombroafio", name));
      Properties properties = new Properties().setId(key).fireResistant().humanoidArmor(SULFUR_ARMOR_MATERIAL, armorType);
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new SulfurArmorItem(properties));
   }

   private static Item registerDappledArmorItem(String name, ArmorType armorType) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombroafio", name));
      Properties properties = new Properties().setId(key).fireResistant().humanoidArmor(DAPPLED_ARMOR_MATERIAL, armorType);
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new DappledArmorItem(properties));
   }

   public static void registerModItems() {
      HombroafioMod.LOGGER.info("Registrando huevos de spawn y armadura de Sulfuro y Bosque Otoñal de Micosafío...");
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyOutput)output -> {
         output.accept(VOID_STALKER_SPAWN_EGG);
         output.accept(SULFUR_CREEPER_SPAWN_EGG);
         output.accept(CLOCKWORK_GOLEM_SPAWN_EGG);
         output.accept(SULFUR_ZOMBIE_SPAWN_EGG);
         output.accept(SULFUR_SKELETON_SPAWN_EGG);
         output.accept(SULFUR_SPIDER_SPAWN_EGG);
         output.accept(SULFUR_GOLEM_SPAWN_EGG);
         output.accept(DAPPLED_CREEPER_SPAWN_EGG);
         output.accept(DAPPLED_ZOMBIE_SPAWN_EGG);
         output.accept(DAPPLED_SKELETON_SPAWN_EGG);
         output.accept(DAPPLED_SPIDER_SPAWN_EGG);
         output.accept(DAPPLED_TREANT_SPAWN_EGG);
         output.accept(ModBlocks.ANCIENT_OBSIDIAN);
         output.accept(ModBlocks.PRIMITIVE_SEQUOIA_LOG);
         output.accept(ModBlocks.PRIMITIVE_SEQUOIA_LEAVES);
         output.accept(ModBlocks.JURASSIC_PALM_LOG);
         output.accept(ModBlocks.JURASSIC_PALM_LEAVES);
         output.accept(ModBlocks.TREE_FERN_LOG);
         output.accept(ModBlocks.TREE_FERN_LEAVES);
         output.accept(ModBlocks.ANCESTRAL_ARAUCARIA_LOG);
         output.accept(ModBlocks.ANCESTRAL_ARAUCARIA_LEAVES);
         output.accept(ModBlocks.AMBER_TREE_LOG);
         output.accept(ModBlocks.AMBER_TREE_LEAVES);
         output.accept(ModBlocks.GIANT_CYCAD_LOG);
         output.accept(ModBlocks.GIANT_CYCAD_LEAVES);
         output.accept(PRIMORDIAL_ELIXIR);
         output.accept(PALM_FRUIT);
         output.accept(PRIMITIVE_BERRY);
         output.accept(INSECT_AMBER);
         output.accept(FERN_SPORES);
         output.accept(ARAUCARIA_RESIN);
         output.accept(CYCAD_CONE);
      });
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register((ModifyOutput)output -> {
         output.accept(SULFUR_HELMET);
         output.accept(SULFUR_CHESTPLATE);
         output.accept(SULFUR_LEGGINGS);
         output.accept(SULFUR_BOOTS);
         output.accept(DAPPLED_HELMET);
         output.accept(DAPPLED_CHESTPLATE);
         output.accept(DAPPLED_LEGGINGS);
         output.accept(DAPPLED_BOOTS);
      });
   }
}
