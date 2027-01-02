package ar.hombrosafio.mixin;

import ar.hombrosafio.EndAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData.RespawnData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class EndWorldSpawnMixin {
   @Inject(method = "setRespawnData", at = @At("HEAD"), cancellable = true)
   private void hs$noEndWorldSpawn(RespawnData spawn, CallbackInfo result) {
      if (EndAccess.closed() && Level.END.equals(spawn.dimension())) {
         result.cancel();
      }
   }
}
