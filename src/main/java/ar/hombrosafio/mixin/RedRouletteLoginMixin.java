package ar.hombrosafio.mixin;

import ar.hombrosafio.RedRouletteAccess;
import java.net.SocketAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
public abstract class RedRouletteLoginMixin {
   @Inject(method = "canPlayerLogin", at = @At("RETURN"), cancellable = true)
   private void hs$redEntry(SocketAddress address, NameAndId profile, CallbackInfoReturnable<Component> cir) {
      if (cir.getReturnValue() == null) {
         Component denied = RedRouletteAccess.entryDenied(((PlayerList)(Object)this).getServer(), profile);
         if (denied != null) {
            cir.setReturnValue(denied);
         }
      }
   }
}
