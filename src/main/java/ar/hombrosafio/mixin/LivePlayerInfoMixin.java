package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//CLIENTE
@Mixin(AbstractClientPlayer.class)
public abstract class LivePlayerInfoMixin {
   @Inject(method = "getPlayerInfo", at = @At("HEAD"), cancellable = true)
   private void hs$currentPlayerInfo(CallbackInfoReturnable<PlayerInfo> cir) {
      ClientPacketListener connection = Minecraft.getInstance().getConnection();
      cir.setReturnValue(connection == null ? null : connection.getPlayerInfo(((AbstractClientPlayer)(Object)this).getUUID()));
   }
}
