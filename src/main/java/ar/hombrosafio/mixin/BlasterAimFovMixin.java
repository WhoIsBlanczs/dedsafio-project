package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.space.BlasterClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//CLIENTE
@Mixin(AbstractClientPlayer.class)
public abstract class BlasterAimFovMixin {
   @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
   private void blaster$aimZoom(CallbackInfoReturnable<Float> cir) {
      if ((Object)this == Minecraft.getInstance().player && BlasterClient.holding()) {
         float zoom = BlasterClient.adsFovZoom();
         if (zoom < 0.999F) {
            cir.setReturnValue((Float)cir.getReturnValue() * zoom);
         }
      }
   }
}
