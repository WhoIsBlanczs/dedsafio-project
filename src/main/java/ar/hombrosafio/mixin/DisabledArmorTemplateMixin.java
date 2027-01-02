package ar.hombrosafio.mixin;

import ar.hombrosafio.DisabledNetheriteArmor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStackTemplate.class)
public abstract class DisabledArmorTemplateMixin {
   @Inject(method = "validate", at = @At("HEAD"), cancellable = true)
   private void hs$blockArmorOutput(ItemStack result, CallbackInfoReturnable<ItemStack> cir) {
      if (DisabledNetheriteArmor.isBlocked(result)) {
         cir.setReturnValue(ItemStack.EMPTY);
      }
   }
}
