package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaResources.Heart;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public abstract class GlebanoidHeartWearMixin {
   @Inject(method = "setDamageValue", at = @At("HEAD"), cancellable = true)
   private void hs$heartCannotRegainUses(int damage, CallbackInfo ci) {
      ItemStack stack = (ItemStack)(Object)this;
      if (stack.getItem() instanceof Heart && damage < stack.getDamageValue()) {
         ci.cancel();
      }
   }
}
