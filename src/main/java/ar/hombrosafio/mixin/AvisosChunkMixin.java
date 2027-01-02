package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.Avisos;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelChunk.class)
public abstract class AvisosChunkMixin {
   @WrapOperation(
      method = "setBlockState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;onPlace(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)V")
   )
   private void hs$sinPoner(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved, Operation<Void> original) {
      if (!Avisos.sinPoner()) {
         original.call(state, level, pos, old, moved);
      }
   }
}
