package ar.hombrosafio.mixin;

import ar.hombrosafio.DisabledNetheriteArmor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public abstract class DisabledArmorInventoryMixin {
   @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
   private void hs$rejectNetheriteArmor(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
      if (DisabledNetheriteArmor.isBlocked(stack)) {
         cir.setReturnValue(false);
      }
   }
}
