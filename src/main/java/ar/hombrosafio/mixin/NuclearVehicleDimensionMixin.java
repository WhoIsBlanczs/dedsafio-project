package ar.hombrosafio.mixin;

import ar.hombrosafio.RedDisasters;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class NuclearVehicleDimensionMixin {
   @Inject(method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;", at = @At("HEAD"), cancellable = true)
   private void hs$bombPassengerTravel(DimensionTransition t, CallbackInfoReturnable<Entity> cir) {
      if (((Entity)(Object)this).getPassengersAndSelf().anyMatch(e -> e instanceof ServerPlayer p && RedDisasters.blocksTravel(p, t.newLevel().dimension()))) {
         cir.setReturnValue(null);
      }
   }
}
