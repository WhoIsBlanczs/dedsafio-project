package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaResources.Heart;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
public abstract class GlebanoidHeartGrindstoneMixin {
   @Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
   private void hs$noGrindingHeartUses(ItemStack first, ItemStack second, CallbackInfoReturnable<ItemStack> cir) {
      if (!first.isEmpty() && !second.isEmpty() && (first.getItem() instanceof Heart || second.getItem() instanceof Heart)) {
         cir.setReturnValue(ItemStack.EMPTY);
      }
   }
}
