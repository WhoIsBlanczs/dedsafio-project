package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.AuthManager;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerCommonPacketListenerImpl.class, priority = 2000)
public abstract class CommonLoginGuardMixin {
   @Inject(method = {"handleCustomPayload", "handleCustomClickAction"}, at = @At("HEAD"), cancellable = true)
   private void hs$guardCustomActions(CallbackInfo ci) {
      if ((Object)this instanceof ServerGamePacketListenerImpl listener && !AuthManager.getInstance().isAuthenticated(listener.player)) {
         ci.cancel();
      }
   }
}
