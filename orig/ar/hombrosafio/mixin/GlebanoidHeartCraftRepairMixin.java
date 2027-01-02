package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaResources.Heart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RepairItemRecipe.class)
public abstract class GlebanoidHeartCraftRepairMixin {
   @Inject(method = "canCombine", at = @At("HEAD"), cancellable = true)
   private static void hs$noCombiningHeartUses(ItemStack first, ItemStack second, CallbackInfoReturnable<Boolean> cir) {
      if (first.getItem() instanceof Heart || second.getItem() instanceof Heart) {
         cir.setReturnValue(false);
      }
   }
}
