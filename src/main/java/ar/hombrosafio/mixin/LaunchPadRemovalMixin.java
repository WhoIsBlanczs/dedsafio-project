package ar.hombrosafio.mixin;

import ar.hombrosafio.space.LaunchPad;
import ar.hombrosafio.space.Spaceflight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LaunchPadRemovalMixin {
   @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
   private void space$remove(BlockPos p, BlockState replacement, int flags, int limit, CallbackInfoReturnable<Boolean> cir) {
      Level l = (Level)(Object)this;
      if (!l.isClientSide() && Spaceflight.PAD != null && !LaunchPad.internal()) {
         BlockState old = l.getBlockState(p);
         if (old.is(Spaceflight.PAD) && (!replacement.is(Spaceflight.PAD) || old.getValue(LaunchPad.PART) != replacement.getValue(LaunchPad.PART))) {
            cir.setReturnValue(LaunchPad.replace(l, p, old, replacement, flags, limit));
         }
      }
   }
}
