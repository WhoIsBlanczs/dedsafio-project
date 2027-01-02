package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.AuthManager;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerConnectionAuthMixin {
   @Inject(method = "placeNewPlayer", at = @At("HEAD"))
   private void hs$quarantineBeforePermissions(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
      AuthManager.getInstance().beginConnection(player);
   }

   @Inject(
      method = "sendPlayerPermissionLevel(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/permissions/LevelBasedPermissionSet;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void hs$hideOperatorPacketBeforeLogin(ServerPlayer player, LevelBasedPermissionSet permissions, CallbackInfo ci) {
      if (!AuthManager.getInstance().isAuthenticated(player)) {
         player.connection.send(new ClientboundEntityEventPacket(player, (byte)24));
         ci.cancel();
      }
   }
}
