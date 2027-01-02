package ar.hombrosafio.mixin;

import ar.hombrosafio.DisabledNetheriteArmor;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
   @Inject(method = "isItemEnabled", at = @At("HEAD"), cancellable = true)
   private void hs$disableNetheriteArmor(FeatureFlagSet flags, CallbackInfoReturnable<Boolean> cir) {
      if (DisabledNetheriteArmor.isBlocked((ItemStack)(Object)this)) {
         cir.setReturnValue(false);
      }
   }

   @ModifyConstant(method = "*", constant = @Constant(intValue = 99), require = 1, allow = 1)
   private static int hs$widenItemStackCount(int original) {
      return 100;
   }
}
