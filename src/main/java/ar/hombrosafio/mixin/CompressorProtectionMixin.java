package ar.hombrosafio.mixin;

import ar.hombrosafio.Compressor;
import ar.hombrosafio.CompressorBlock;
import ar.hombrosafio.dungeon.DungeonEdits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class CompressorProtectionMixin {
   @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
   private void hs$compressor(BlockPos pos, BlockState replacement, int flags, int limit, CallbackInfoReturnable<Boolean> cir) {
      Level level = (Level)(Object)this;
      if (!level.isClientSide() && Compressor.BLOCK != null && !Compressor.internalEdit() && !DungeonEdits.active(level, pos)) {
         BlockState old = level.getBlockState(pos);
         if (old.is(Compressor.BLOCK)
            && (!replacement.is(Compressor.BLOCK) || old.getValue(CompressorBlock.PART) != replacement.getValue(CompressorBlock.PART))) {
            cir.setReturnValue(Compressor.replace(level, pos, old, replacement, flags, limit));
         }
      }
   }
}
