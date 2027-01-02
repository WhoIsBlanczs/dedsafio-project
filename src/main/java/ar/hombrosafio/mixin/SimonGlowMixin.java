package ar.hombrosafio.mixin;

import ar.hombrosafio.simon.SimonGlowState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class SimonGlowMixin {
   @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
   private void hs$simonRed(CallbackInfoReturnable<Integer> result) {
      if ((Object)this instanceof Player player && SimonGlowState.red(player.getUUID())) {
         result.setReturnValue(16722474);
      }
   }
}
