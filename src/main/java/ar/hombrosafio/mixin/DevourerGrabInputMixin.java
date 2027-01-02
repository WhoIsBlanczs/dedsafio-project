package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaDevourer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class DevourerGrabInputMixin {
   @Shadow
   public ServerPlayer player;

   @Inject(
      method = "handlePlayerInput",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setPlayerInput(FFZZ)V"),
      cancellable = true
   )
   private void hs$holdMovement(CallbackInfo ci) {
      if (GlebaDevourer.isHeld(this.player)) {
         this.player.setPlayerInput(0.0F, 0.0F, false, false);
         this.player.setShiftKeyDown(false);
         this.player.resetLastActionTime();
         ci.cancel();
      }
   }
}
