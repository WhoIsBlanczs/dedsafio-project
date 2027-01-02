package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.VineKeyPayload;
import ar.hombrosafio.jurasico.VineTrapManager;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerCommonPacketListenerImpl.class, priority = 2100)
public abstract class VineTrapPayloadGuardMixin {
   @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
   private void hs$allowOnlyVineInput(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
      if ((Object)this instanceof ServerGamePacketListenerImpl listener && VineTrapManager.isTrapped(listener.player) && !(packet.payload() instanceof VineKeyPayload)) {
         ci.cancel();
      }
   }

   @Inject(method = "handleCustomClickAction", at = @At("HEAD"), cancellable = true)
   private void hs$blockVineCustomClick(CallbackInfo ci) {
      if ((Object)this instanceof ServerGamePacketListenerImpl listener && VineTrapManager.isTrapped(listener.player)) {
         ci.cancel();
      }
   }
}
