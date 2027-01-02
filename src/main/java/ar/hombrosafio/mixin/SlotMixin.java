package ar.hombrosafio.mixin;

import ar.hombrosafio.DisabledNetheriteArmor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class SlotMixin {
   @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
   private void hs$blockNetheriteArmorPlacement(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
      if (DisabledNetheriteArmor.isBlocked(stack)) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
   private void hs$blockNetheriteArmorFromContainers(Player player, CallbackInfoReturnable<Boolean> cir) {
      Slot slot = (Slot)(Object)this;
      if (!(slot.container instanceof Inventory) && DisabledNetheriteArmor.isBlocked(slot.getItem())) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
   private void hs$getMaxStackSize(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (stack.getMaxStackSize() > 64) {
         cir.setReturnValue(Math.min(100, stack.getMaxStackSize()));
      }
   }
}
