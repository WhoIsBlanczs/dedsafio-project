package ar.hombrosafio;

import ar.hombrosafio.config.Feature;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutputAll;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class DisabledNetheriteArmor {
   private DisabledNetheriteArmor() {
   }

   public static boolean isBlocked(Item item) {
      return Feature.NETHERITE_PROHIBIDA.on()
         && (item == Items.NETHERITE_HELMET || item == Items.NETHERITE_CHESTPLATE || item == Items.NETHERITE_LEGGINGS || item == Items.NETHERITE_BOOTS);
   }

   public static boolean isBlocked(ItemStack stack) {
      return !stack.isEmpty() && isBlocked(stack.getItem());
   }

   public static void register() {
      CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((ModifyOutputAll)(tab, output) -> {
         output.getDisplayStacks().removeIf(DisabledNetheriteArmor::isBlocked);
         output.getSearchTabStacks().removeIf(DisabledNetheriteArmor::isBlocked);
      });
   }
}
