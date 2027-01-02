package ar.hombrosafio.jurasico;

import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class AncestralEquipment {
   public static final ToolMaterial CRYSTAL = new ToolMaterial(
      BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2437, 9.0F, 5.0F, 18, TagKey.create(Registries.ITEM, JurassicContent.id("repairs_crystal_tools"))
   );
   public static final ArmorMaterial ARMOR = new ArmorMaterial(
      90,
      Map.of(ArmorType.HELMET, 4, ArmorType.CHESTPLATE, 10, ArmorType.LEGGINGS, 8, ArmorType.BOOTS, 4),
      20,
      SoundEvents.ARMOR_EQUIP_NETHERITE,
      4.0F,
      0.15F,
      TagKey.create(Registries.ITEM, JurassicContent.id("repairs_jungle_armor")),
      ResourceKey.create(EquipmentAssets.ROOT_ID, JurassicContent.id("jungle"))
   );

   private AncestralEquipment() {
   }
}
