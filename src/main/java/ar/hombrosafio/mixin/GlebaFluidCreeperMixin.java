package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.FluidHallucinationPayload;
import ar.hombrosafio.gleba.YellowCreeper;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Creeper.class)
public abstract class GlebaFluidCreeperMixin {
   @Inject(method = "explodeCreeper", at = @At("HEAD"))
   private void hs$fluidHallucination(CallbackInfo ci) {
      if ((Object)this instanceof YellowCreeper creeper && creeper.level() instanceof ServerLevel level) {
         for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && creeper.distanceToSqr(player) < 64.0) {
               ServerPlayNetworking.send(player, new FluidHallucinationPayload());
            }
         }
      }
   }
}
