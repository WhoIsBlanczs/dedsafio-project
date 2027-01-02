package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.client.JurassicCreeperClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class VineTrapInputMixin {
   @Inject(method = {"handleKeybinds", "continueAttack", "startUseItem"}, at = @At("HEAD"), cancellable = true)
   private void hs$onlyVineScreenInput(CallbackInfo ci) {
      if (JurassicCreeperClient.trapped()) {
         ci.cancel();
      }
   }

   @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
   private void hs$noAttackingThroughVines(CallbackInfoReturnable<Boolean> cir) {
      if (JurassicCreeperClient.trapped()) {
         cir.setReturnValue(false);
      }
   }
}
