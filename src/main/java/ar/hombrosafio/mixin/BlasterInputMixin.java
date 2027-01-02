package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.jurasico.client.JurassicCreeperClient;
import ar.hombrosafio.space.BlasterClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//CLIENTE
@Mixin(Minecraft.class)
public abstract class BlasterInputMixin {
   @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
   private void blaster$fire(CallbackInfoReturnable<Boolean> cir) {
      if (JurassicCreeperClient.trapped()) {
         cir.setReturnValue(false);
      } else if (BlasterClient.holding()) {
         BlasterClient.clicked();
         cir.setReturnValue(false);
      }
   }

   @Inject(method = {"continueAttack", "startUseItem"}, at = @At("HEAD"), cancellable = true)
   private void blaster$noMining(CallbackInfo ci) {
      if (BlasterClient.holding() || JurassicCreeperClient.trapped()) {
         ci.cancel();
      }
   }

   @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
   private void hs$onlyVineScreenInput(CallbackInfo ci) {
      if (JurassicCreeperClient.trapped()) {
         ci.cancel();
      }
   }
}
