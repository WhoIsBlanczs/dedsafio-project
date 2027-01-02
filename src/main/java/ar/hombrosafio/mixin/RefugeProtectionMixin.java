package ar.hombrosafio.mixin;

import ar.hombrosafio.RefugeBlocks;
import ar.hombrosafio.dungeon.DungeonEdits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class RefugeProtectionMixin {
   @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
   private void hs$refuge(BlockPos pos, BlockState replacement, int flags, int limit, CallbackInfoReturnable<Boolean> cir) {
      Level level = (Level)(Object)this;
      if (!level.isClientSide()
         && !RefugeBlocks.internalEdit()
         && !DungeonEdits.active(level, pos)
         && RefugeBlocks.protectedBlock(level.getBlockState(pos))
         && !replacement.equals(level.getBlockState(pos))) {
         cir.setReturnValue(false);
      }
   }
}
