package ar.hombrosafio.mixin;

import ar.hombrosafio.coliseo.MapacheAttacks;
import ar.hombrosafio.coliseo.MapacheBoss;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class MapacheSwingMixin {
   @Shadow
   public ServerPlayer player;

   @Inject(method = "handleAnimate", at = @At("TAIL"))
   private void hs$mapacheScratch(ServerboundSwingPacket packet, CallbackInfo info) {
      if (MapacheBoss.isBoss(this.player) && MapacheBoss.transformingTicks() < 0 && this.player.isAlive()) {
         MapacheAttacks.scratch(this.player);
      }
   }
}
