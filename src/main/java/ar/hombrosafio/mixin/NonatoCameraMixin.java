package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.nonato.NonatoCueClient;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class NonatoCameraMixin {
   @ModifyArgs(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
   private void nonato$shake(Args args, float partial) {
      args.set(0, (Float)args.get(0) + NonatoCueClient.yawShake(partial));
      args.set(1, (Float)args.get(1) + NonatoCueClient.pitchShake(partial));
   }
}
