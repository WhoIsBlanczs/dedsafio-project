package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.NameAndId;
import ar.hombrosafio.EndAccess;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
public abstract class EndPlayerDataMixin {
   @Inject(method = "load", at = @At("RETURN"), cancellable = true)
   private void hs$redirectEndLogin(net.minecraft.server.level.ServerPlayer profile, CallbackInfoReturnable<Optional<CompoundTag>> result) {
      result.setReturnValue(result.getReturnValue().map(EndAccess::redirectSavedPlayer));
   }
}
