package ar.hombrosafio.mixin;

import ar.hombrosafio.EndAccess;
import ar.hombrosafio.RedDisasters;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class NuclearDimensionMixin {
   @Inject(
      method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$bombTravel(DimensionTransition t, CallbackInfoReturnable<Entity> cir) {
      if (RedDisasters.blocksTravel((ServerPlayer)(Object)this, t.newLevel().dimension())) {
         cir.setReturnValue(null);
      }
   }

   @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", at = @At("HEAD"), cancellable = true)
   private void hs$bombCoordinateTravel(
      ServerLevel target, double x, double y, double z, Set<net.minecraft.world.entity.RelativeMovement> flags, float yaw, float pitch, CallbackInfoReturnable<Boolean> cir
   ) {
      if (RedDisasters.blocksTravel((ServerPlayer)(Object)this, target.dimension())) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("RETURN"), cancellable = true)
   private void hs$bombRespawn(boolean consume, DimensionTransition.PostDimensionTransition callback, CallbackInfoReturnable<DimensionTransition> cir) {
      if (RedDisasters.blocksTravel((ServerPlayer)(Object)this, ((DimensionTransition)cir.getReturnValue()).newLevel().dimension())) {
         DimensionTransition safe = EndAccess.exit((ServerPlayer)(Object)this);
         cir.setReturnValue(new DimensionTransition(safe.newLevel(), safe.pos(), safe.speed(), safe.yRot(), safe.xRot(), callback));
      }
   }

   @Inject(method = "setCamera", at = @At("HEAD"), cancellable = true)
   private void hs$bombCamera(Entity target, CallbackInfo ci) {
      if (target != null && target != (Object)this && RedDisasters.blocksTravel((ServerPlayer)(Object)this, target.level().dimension())) {
         ci.cancel();
      }
   }
}
