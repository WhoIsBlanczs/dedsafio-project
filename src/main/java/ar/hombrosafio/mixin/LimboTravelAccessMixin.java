package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class LimboTravelAccessMixin {
   @Inject(
      method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void limbo$gate(TeleportTransition t, CallbackInfoReturnable<ServerPlayer> cir) {
      ServerPlayer player = (ServerPlayer)this;
      if (Limbo.is(t.newLevel()) && (!LimboAccess.allowed(player) || !SeasonGates.open(Feature.LIMBO, player)) && !AuthManager.getInstance().restoring(player)) {
         cir.setReturnValue(null);
      }
   }
}
