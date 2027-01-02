package ar.hombrosafio.mixin;

import ar.hombrosafio.EndAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.portal.TeleportTransition.PostTeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class EndPlayerTravelMixin {
   @Inject(
      method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$closedEnd(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> result) {
      if (EndAccess.blocked(transition.newLevel())) {
         result.setReturnValue(null);
      }
   }

   @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("RETURN"), cancellable = true)
   private void hs$noEndRespawn(boolean consumeSpawnBlock, PostTeleportTransition callback, CallbackInfoReturnable<TeleportTransition> result) {
      if (EndAccess.blocked(((TeleportTransition)result.getReturnValue()).newLevel())) {
         TeleportTransition safe = EndAccess.exit((ServerPlayer)this);
         result.setReturnValue(new TeleportTransition(safe.newLevel(), safe.position(), safe.deltaMovement(), safe.yRot(), safe.xRot(), callback));
      }
   }

   @Inject(method = "setCamera", at = @At("HEAD"), cancellable = true)
   private void hs$noEndSpectatorCamera(Entity camera, CallbackInfo result) {
      if (camera != null && camera != this && EndAccess.blocked(camera.level())) {
         result.cancel();
      }
   }
}
