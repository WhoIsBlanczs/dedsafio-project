package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.PreservationFruit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class PreservationServerPlayerMixin {
   @Inject(method = "die", at = @At("HEAD"))
   private void hs$consumeProtection(DamageSource damage, CallbackInfo ci) {
      PreservationFruit.beginDeath((ServerPlayer)(Object)this);
   }

   @Inject(method = "restoreFrom", at = @At("TAIL"))
   private void hs$restoreProtectedInventory(ServerPlayer previous, boolean restoreAll, CallbackInfo ci) {
      PreservationFruit.restore((ServerPlayer)(Object)this, previous, restoreAll);
   }
}
