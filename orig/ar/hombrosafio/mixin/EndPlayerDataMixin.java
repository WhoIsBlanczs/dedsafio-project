package ar.hombrosafio.mixin;

import ar.hombrosafio.EndAccess;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
public abstract class EndPlayerDataMixin {
   @Inject(method = "loadPlayerData", at = @At("RETURN"), cancellable = true)
   private void hs$redirectEndLogin(NameAndId profile, CallbackInfoReturnable<Optional<CompoundTag>> result) {
      result.setReturnValue(((Optional)result.getReturnValue()).map(EndAccess::redirectSavedPlayer));
   }
}
