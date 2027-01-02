package ar.hombrosafio.mixin.ledger;

import ar.hombrosafio.LedgerChestInventory;
import ar.hombrosafio.LedgerItemChanges;
import ar.hombrosafio.PinChestMenu;
import ar.hombrosafio.ModerationTools.EditingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AbstractContainerMenu.class, priority = 900)
public abstract class LedgerMenuChangesMixin {
   @Inject(method = "onStackChanged", at = @At("HEAD"), cancellable = true, remap = false)
   private void hs$recordEachHalf(ItemStack before, ItemStack after, BlockPos pos, CallbackInfo ci) {
      Object menu = this;
      if (menu instanceof PinChestMenu pin && pin.getContainer() instanceof LedgerChestInventory || menu instanceof EditingMenu edit && edit.ledgerChest()) {
         LedgerItemChanges.changed((AbstractContainerMenu)menu, before, after, pos);
         ci.cancel();
      }
   }
}
