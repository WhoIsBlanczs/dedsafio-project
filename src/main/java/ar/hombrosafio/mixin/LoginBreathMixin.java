package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.AuthManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LoginBreathMixin {
   @Inject(method = "decreaseAirSupply", at = @At("HEAD"), cancellable = true)
   private void hs$holdBreathWhileLoggingIn(int air, CallbackInfoReturnable<Integer> result) {
      if ((Object)this instanceof ServerPlayer player && !AuthManager.getInstance().isAuthenticated(player)) {
         result.setReturnValue(player.getMaxAirSupply());
      }
   }
}
