package ar.hombrosafio.mixin;

import ar.hombrosafio.SpawnProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DedicatedServer.class)
public abstract class SpawnBuildAccessMixin {
   @Inject(method = "isUnderSpawnProtection", at = @At("HEAD"), cancellable = true)
   private void hs$moderatorSpawnBuild(ServerLevel level, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir) {
      if (SpawnProtection.canBuildAtSpawn(player)) {
         cir.setReturnValue(false);
      }
   }
}
