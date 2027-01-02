package ar.hombrosafio.mixin;

import ar.hombrosafio.EndAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.portal.DimensionTransition.PostTeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class EndPlayerTravelMixin {
   @Inject(
      method = "teleport(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/server/level/ServerPlayer;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$closedEnd(DimensionTransition transition, CallbackInfoReturnable<ServerPlayer> result) {
      if (EndAccess.blocked(transition.newLevel())) {
         result.setReturnValue(null);
      }
   }

   @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("RETURN"), cancellable = true)
   private void hs$noEndRespawn(boolean consumeSpawnBlock, PostTeleportTransition callback, CallbackInfoReturnable<DimensionTransition> result) {
      if (EndAccess.blocked(((DimensionTransition)result.getReturnValue()).newLevel())) {
         DimensionTransition safe = EndAccess.exit((ServerPlayer)(Object)this);
         result.setReturnValue(new DimensionTransition(safe.newLevel(), safe.position(), safe.deltaMovement(), safe.yRot(), safe.xRot(), callback));
      }
   }

   @Inject(method = "setCamera", at = @At("HEAD"), cancellable = true)
   private void hs$noEndSpectatorCamera(Entity camera, CallbackInfo result) {
      if (camera != null && camera != this && EndAccess.blocked(camera.level())) {
         result.cancel();
      }
   }
}
