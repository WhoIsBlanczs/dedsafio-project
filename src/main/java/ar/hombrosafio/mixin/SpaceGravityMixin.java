package ar.hombrosafio.mixin;

import ar.hombrosafio.space.SpaceWorld;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class SpaceGravityMixin {
   @Inject(method = "getGravity", at = @At("HEAD"), cancellable = true)
   private void space$noGravity(CallbackInfoReturnable<Double> cir) {
      if (SpaceWorld.zeroGravity((Entity)(Object)this)) {
         cir.setReturnValue(0.0);
      }
   }
}
