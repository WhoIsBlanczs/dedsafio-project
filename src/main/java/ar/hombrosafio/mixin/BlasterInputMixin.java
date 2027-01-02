package ar.hombrosafio.mixin;

import ar.hombrosafio.space.BlasterClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class BlasterInputMixin {
   @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
   private void blaster$fire(CallbackInfoReturnable<Boolean> cir) {
      if (BlasterClient.holding()) {
         BlasterClient.clicked();
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
   private void blaster$noMining(boolean down, CallbackInfo ci) {
      if (BlasterClient.holding()) {
         ci.cancel();
      }
   }

   @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
   private void blaster$aimInstead(CallbackInfo ci) {
      if (BlasterClient.holding()) {
         ci.cancel();
      }
   }
}
