package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.PreservationFruit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PreservationPlayerMixin {
   @Inject(method = "dropEquipment", at = @At("HEAD"), cancellable = true)
   private void hs$preserveItems(ServerLevel level, CallbackInfo ci) {
      if ((Object)this instanceof ServerPlayer p && PreservationFruit.keepingDeathInventory(p)) {
         ci.cancel();
      }
   }

   @Inject(method = "getBaseExperienceReward", at = @At("HEAD"), cancellable = true)
   private void hs$preserveXp(ServerLevel level, CallbackInfoReturnable<Integer> result) {
      if ((Object)this instanceof ServerPlayer p && PreservationFruit.keepingDeathInventory(p)) {
         result.setReturnValue(0);
      }
   }
}
