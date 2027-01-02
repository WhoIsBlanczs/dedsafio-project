package ar.hombrosafio.mixin;

import ar.hombrosafio.coliseo.MapacheBoss;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class MapachePvpMixin {
   @Inject(method = "canHarmPlayer", at = @At("HEAD"), cancellable = true)
   private void hs$mapacheFight(Player other, CallbackInfoReturnable<Boolean> result) {
      if (MapacheBoss.fightAllowed((ServerPlayer)(Object)this, other)) {
         result.setReturnValue(true);
      }
   }
}
