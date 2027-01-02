package ar.hombrosafio.mixin;

import ar.hombrosafio.EndAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EndEntityTravelMixin {
   @Inject(method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;", at = @At("HEAD"), cancellable = true)
   private void hs$closedEnd(DimensionTransition transition, CallbackInfoReturnable<Entity> result) {
      if (EndAccess.blocked(transition.newLevel())) {
         result.setReturnValue(null);
      }
   }
}
