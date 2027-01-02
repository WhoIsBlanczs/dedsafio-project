package ar.hombrosafio.dungeon;

import ar.hombrosafio.compat.P;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class CryptArmaments {
   public static final String EQUIPPED = "hs_crypt_arms_v2";

   private CryptArmaments() {
   }

   public static ItemStack visual(Item item, String model, String name) {
      ItemStack stack = new ItemStack(item);
      stack.set(ar.hombrosafio.compat.Componentes.ITEM_MODEL, DungeonCreatures.id(model));
      stack.set(DataComponents.ITEM_NAME, Component.literal(name));
      return stack;
   }

   public static void equip(Mob mob, String role) {
      if (!P.entityTags(mob).contains("hs_crypt_arms_v2") && !role.equals("guardian")) {
         switch (role) {
            case "guard":
               ItemStack blade = new ItemStack(Items.IRON_SWORD);
               blade.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
               mob.setItemSlot(EquipmentSlot.MAINHAND, blade);
               mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
               break;
            case "archer":
               mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
               break;
            case "cantor":
               mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BONE));
         }

         for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.BODY)) {
            mob.setItemSlot(slot, ItemStack.EMPTY);
         }

         for (EquipmentSlot slot : EquipmentSlot.values()) {
            mob.setDropChance(slot, 0.0F);
         }

         mob.removeTag("hs_crypt_arms_v1");
         mob.addTag("hs_crypt_arms_v2");
      }
   }
}
