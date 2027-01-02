package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class LimboTravelAccessMixin {
   @Inject(
      method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void limbo$gate(DimensionTransition t, CallbackInfoReturnable<net.minecraft.world.entity.Entity> cir) {
      ServerPlayer player = (ServerPlayer)(Object)this;
      if (Limbo.is(t.newLevel()) && (!LimboAccess.allowed(player) || !SeasonGates.open(Feature.LIMBO, player)) && !AuthManager.getInstance().restoring(player)) {
         cir.setReturnValue(null);
      }
   }
}
