package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

//CLIENTE
@Mixin(net.minecraft.client.renderer.LightTexture.class)
public abstract class CrystalLightMixin {
   @Inject(method = "updateLightTexture", at = @At("HEAD"))
   private void hombrosafio$luzPrepara(float partial, CallbackInfo ci) {
      Ambiente.luzPrepara();
   }

   @ModifyArgs(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;setPixelRGBA(III)V"))
   private void hombrosafio$luz(Args args) {
      args.set(2, Ambiente.luz((Integer)args.get(0), (Integer)args.get(1), (Integer)args.get(2)));
   }
}
