package ar.hombrosafio.mixin;

import ar.hombrosafio.EndAccess;
import ar.hombrosafio.RedDisasters;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.portal.DimensionTransition.PostTeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class NuclearDimensionMixin {
   @Inject(
      method = "teleport(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/server/level/ServerPlayer;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$bombTravel(DimensionTransition t, CallbackInfoReturnable<ServerPlayer> cir) {
      if (RedDisasters.blocksTravel((ServerPlayer)(Object)this, t.newLevel().dimension())) {
         cir.setReturnValue(null);
      }
   }

   @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FFZ)Z", at = @At("HEAD"), cancellable = true)
   private void hs$bombCoordinateTravel(
      ServerLevel target, double x, double y, double z, Set<Relative> flags, float yaw, float pitch, boolean camera, CallbackInfoReturnable<Boolean> cir
   ) {
      if (RedDisasters.blocksTravel((ServerPlayer)(Object)this, target.dimension())) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("RETURN"), cancellable = true)
   private void hs$bombRespawn(boolean consume, PostTeleportTransition callback, CallbackInfoReturnable<DimensionTransition> cir) {
      if (RedDisasters.blocksTravel((ServerPlayer)(Object)this, ((DimensionTransition)cir.getReturnValue()).newLevel().dimension())) {
         DimensionTransition safe = EndAccess.exit((ServerPlayer)(Object)this);
         cir.setReturnValue(new DimensionTransition(safe.newLevel(), safe.position(), safe.deltaMovement(), safe.yRot(), safe.xRot(), callback));
      }
   }

   @Inject(method = "setCamera", at = @At("HEAD"), cancellable = true)
   private void hs$bombCamera(Entity target, CallbackInfo ci) {
      if (target != null && target != this && RedDisasters.blocksTravel((ServerPlayer)(Object)this, target.level().dimension())) {
         ci.cancel();
      }
   }
}
