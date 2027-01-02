package ar.hombrosafio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class ShipTrackingMixin {
   @Shadow
   @Final
   Entity entity;

   @WrapOperation(
      method = "updatePlayer",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap;isChunkTracked(Lnet/minecraft/server/level/ServerPlayer;II)Z")
   )
   private boolean ship$keepOwnVehicle(ChunkMap map, ServerPlayer player, int x, int z, Operation<Boolean> original) {
      return this.entity != player && player.getRootVehicle() == this.entity || (Boolean)original.call(new Object[]{map, player, x, z});
   }
}
