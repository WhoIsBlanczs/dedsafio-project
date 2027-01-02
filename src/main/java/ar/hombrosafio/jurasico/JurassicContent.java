package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.ToolMaterial;
import ar.hombrosafio.compat.ArmorMaterial;
import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ArmorType;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public final class JurassicContent implements ModInitializer {
   public static final Map<String, Block> BLOCKS = new LinkedHashMap();
   public static final Map<String, Item> ITEMS = new LinkedHashMap();
   public static final List<String> OLD_DECORATIONS = List.of("jurassic_fern", "horsetail", "glow_mushroom", "ancestral_flower", "jurassic_vine");
   public static Holder<MobEffect> POISON;
   public static Holder<MobEffect> PRESERVATION;

   public static ResourceLocation id(String name) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", name);
   }

   public static Block block(String name) {
      return (Block)Objects.requireNonNull((Block)BLOCKS.get(name), name);
   }

   public static Item item(String name) {
      return (Item)Objects.requireNonNull((Item)ITEMS.get(name), name);
   }

   private static Block registerBlock(String name, Function<Properties, Block> factory, boolean inventory, float strength, SoundType sound) {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
      Block value = (Block)Registry.register(BuiltInRegistries.BLOCK, key, (Block)factory.apply(Properties.of().strength(strength).sound(sound)));
      BLOCKS.put(name, value);
      if (inventory) {
         registerItem(name, p -> new BlockItem(value, P.useBlockDescriptionPrefix(p)));
      }

      return value;
   }

   private static Item registerItem(String name, Function<net.minecraft.world.item.Item.Properties, Item> factory) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
      Item value = (Item)Registry.register(BuiltInRegistries.ITEM, key, (Item)factory.apply(new net.minecraft.world.item.Item.Properties()));
      ITEMS.put(name, value);
      return value;
   }

   public void onInitialize() {
      POISON = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("primitive_poison"), new PrimitivePoisonEffect());
      PRESERVATION = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("inventory_preservation"), new PreservationEffect());
      PreservationFruit.register();
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> PreservationFruit.migrateLegacy(handler.player));

      for (String name : List.of("ancestral_rock", "mossy_ancestral_rock", "fossil_rock", "pale_crystal_block", "amber_block")) {
         registerBlock(name, p -> new Block(p.requiresCorrectToolForDrops()), true, 3.0F, SoundType.STONE);
      }

      for (String name : List.of("pale_crystal_ore", "amber_ore")) {
         registerBlock(name, p -> new DropExperienceBlock(UniformInt.of(2, 5), p.requiresCorrectToolForDrops()), true, 4.0F, SoundType.STONE);
      }

      registerBlock(
         "pale_crystal_cluster",
         p -> new AmethystClusterBlock(10.0F, 3.0F, p.noOcclusion().requiresCorrectToolForDrops().lightLevel(s -> 7)),
         true,
         1.5F,
         SoundType.AMETHYST_CLUSTER
      );

      for (String name : List.of("ancestral_soil", "jurassic_grass_block")) {
         registerBlock(name, Block::new, true, 0.65F, SoundType.GRASS);
      }

      for (String name : List.of("resin_log", "pod_log", "cycad_log", "giant_root", "rope_anchor")) {
         registerBlock(name, RotatedPillarBlock::new, true, 2.0F, SoundType.WOOD);
      }

      for (String name : List.of("resin_leaves", "pod_leaves", "cycad_leaves")) {
         registerBlock(name, p -> new Block(p.noOcclusion()), true, 0.2F, SoundType.GRASS);
      }

      for (String name : OLD_DECORATIONS) {
         registerBlock(
            name, p -> new TallGrassBlock(p.noCollission().noOcclusion().replaceable().instabreak().offsetType(OffsetType.XZ)), true, 0.0F, SoundType.GRASS
         );
      }

      registerBlock("rope", p -> new JurassicShapeBlock(p.noOcclusion(), Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0), false), true, 0.6F, SoundType.WOOL);
      registerBlock("ancestral_dung", p -> new JurassicShapeBlock(p.noOcclusion(), Block.box(1.0, 0.0, 1.0, 15.0, 10.0, 15.0), true), true, 0.4F, SoundType.MUD);
      registerBlock("transition_mist", p -> new TransitionMistBlock(p.noCollission().noOcclusion().strength(-1.0F, 3600000.0F)), false, -1.0F, SoundType.EMPTY);
      registerBlock(
         "boss_crack",
         p -> new JurassicShapeBlock(p.noCollission().noOcclusion(), Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0), false),
         false,
         0.0F,
         SoundType.ROOTS
      );
      String[][] fruits = new String[][]{
         {"resin_fruit_crop", "resin_log", "resin_fruit", "resin_seeds"},
         {"pod_fruit_crop", "pod_log", "pod_fruit", "pod_seeds"},
         {"melon_crop", "cycad_log", "ancient_melon", "melon_seeds"}
      };

      for (String[] fruit : fruits) {
         registerBlock(fruit[0], p -> new FruitCropBlock(p.noCollission().noOcclusion().randomTicks(), fruit[1], fruit[2]), false, 0.2F, SoundType.CROP);
      }

      for (String name : List.of(
         "pale_crystal",
         "amber",
         "primitive_scale",
         "primitive_tooth",
         "primitive_claw",
         "primitive_filament",
         "primitive_plumage",
         "primitive_stinger",
         "dung_clump",
         "primitive_binder"
      )) {
         registerItem(name, Item::new);
      }

      for (String name : List.of("primitive_cloth", "primitive_glue", "reinforced_rope")) {
         registerItem(name, Item::new);
      }

      for (int i = 0; i < fruits.length; i++) {
         int index = i;
         registerItem(
            fruits[i][2],
            p -> new JurassicFruitItem(p.food(new Builder().nutrition(6).saturationModifier(index == 2 ? 0.6F : 1.2F).alwaysEdible().build()), index)
         );
         FruitCropBlock crop = (FruitCropBlock)block(fruits[i][0]);
         registerItem(fruits[i][3], p -> new FruitSeedItem(p, crop));
      }

      registerItem("primitive_fertilizer", JurassicFertilizerItem::new);
      registerItem(
         "antidote_vial", p -> new JurassicFruitItem(p.stacksTo(16).food(new Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build()), 3)
      );
      registerItem("preservation_fruit", p -> new JurassicFruitItem(p.food(new Builder().nutrition(6).saturationModifier(1.2F).alwaysEdible().build()), 4));
      TagKey<Item> repairs = TagKey.create(Registries.ITEM, id("repairs_primitive_tools"));
      ToolMaterial material = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1750, 8.5F, 3.5F, 16, repairs);
      registerItem("fang_sword", p -> new net.minecraft.world.item.SwordItem(AncestralEquipment.CRYSTAL, p.fireResistant().attributes(net.minecraft.world.item.SwordItem.createAttributes(AncestralEquipment.CRYSTAL, 3, -2.4F))));
      registerItem("amber_sword", p -> new net.minecraft.world.item.SwordItem(material, p.attributes(net.minecraft.world.item.SwordItem.createAttributes(material, 4, -2.6F))));
      registerItem("claw_axe", p -> new net.minecraft.world.item.AxeItem(material, p.attributes(net.minecraft.world.item.AxeItem.createAttributes(material, 6.0F, -3.0F))));
      registerItem("crystal_pickaxe", p -> new net.minecraft.world.item.PickaxeItem(material, p.attributes(net.minecraft.world.item.PickaxeItem.createAttributes(material, 1.0F, -2.8F))));
      ArmorMaterial armor = AncestralEquipment.ARMOR;

      for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) {
         String piece = switch (type) {
            case HELMET -> "helmet";
            case CHESTPLATE -> "chestplate";
            case LEGGINGS -> "leggings";
            default -> "boots";
         };
         registerItem("jungle_" + piece, p -> new JungleArmorItem(armor, type, p.fireResistant(), piece));
      }

      registerItem(
         "ancestral_upgrade_template",
         p -> new SmithingTemplateItem(
            Component.translatable("item.hombrosafio.ancestral_upgrade_template.applies_to"),
            Component.translatable("item.hombrosafio.ancestral_upgrade_template.ingredients"),
            Component.translatable("item.hombrosafio.ancestral_upgrade_template").withStyle(net.minecraft.ChatFormatting.GRAY),
            Component.translatable("item.hombrosafio.ancestral_upgrade_template.base_slot"),
            Component.translatable("item.hombrosafio.ancestral_upgrade_template.addition_slot"),
            List.of(ResourceLocation.withDefaultNamespace("container/slot/helmet"), ResourceLocation.withDefaultNamespace("container/slot/chestplate")),
            List.of(ResourceLocation.withDefaultNamespace("container/slot/ingot"))
         )
      );
      JurassicDinosaurSounds.register();
      QueenSounds.register();
      JurassicEntities.register();
      JurassicWorld.register();
      JurassicTravel.register();
      JurassicBossManager.register();
      QueenArena.register();
      QueenSettings.register();
      QueenAttacks.register();
      JurassicCommands.register();
      Registry.register(
         BuiltInRegistries.CREATIVE_MODE_TAB,
         id("jurassic"),
         FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.hombrosafio.jurassic"))
            .icon(() -> new ItemStack(item("ancient_melon")))
            .displayItems((parameters, out) -> ITEMS.forEach((name, item) -> {
               if (!name.equals("venom_glob") && !name.equals("spike_dart") && !OLD_DECORATIONS.contains(name)) {
                  out.accept(item);
               }
            }))
            .build()
      );
   }
}
