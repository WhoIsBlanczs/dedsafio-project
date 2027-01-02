package ar.hombrosafio.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class LivePlayerInfoMixin {
   @Inject(method = "getPlayerInfo", at = @At("HEAD"), cancellable = true)
   private void hs$currentPlayerInfo(CallbackInfoReturnable<PlayerInfo> cir) {
      ClientPacketListener connection = Minecraft.getInstance().getConnection();
      AbstractClientPlayer player = (AbstractClientPlayer)this;
      cir.setReturnValue(connection == null ? null : connection.getPlayerInfo(player.getUUID()));
   }
}
