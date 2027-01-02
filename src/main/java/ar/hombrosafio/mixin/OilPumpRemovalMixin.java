package ar.hombrosafio.mixin;

import ar.hombrosafio.oil.Distillation;
import ar.hombrosafio.oil.DistillationBlock;
import ar.hombrosafio.oil.OilMachine;
import ar.hombrosafio.oil.OilPumpBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class OilPumpRemovalMixin {
   @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
   private void oil$remove(BlockPos pos, BlockState replacement, int flags, int limit, CallbackInfoReturnable<Boolean> cir) {
      Level level = (Level)(Object)this;
      if (!level.isClientSide() && OilMachine.BLOCK != null && !OilMachine.internalEdit()) {
         BlockState old = level.getBlockState(pos);
         if (old.is(OilMachine.BLOCK)
            && (
               !replacement.is(OilMachine.BLOCK)
                  || old.getValue(OilPumpBlock.PART) != replacement.getValue(OilPumpBlock.PART)
                  || old.getValue(OilPumpBlock.FACING) != replacement.getValue(OilPumpBlock.FACING)
            )) {
            cir.setReturnValue(OilMachine.replace(level, pos, old, replacement, flags, limit));
         }

         if (Distillation.BLOCK != null
            && old.is(Distillation.BLOCK)
            && (
               !replacement.is(Distillation.BLOCK)
                  || old.getValue(DistillationBlock.PART) != replacement.getValue(DistillationBlock.PART)
                  || old.getValue(DistillationBlock.FACING) != replacement.getValue(DistillationBlock.FACING)
            )) {
            cir.setReturnValue(Distillation.replace(level, pos, old, replacement, flags, limit));
         }
      }
   }
}
