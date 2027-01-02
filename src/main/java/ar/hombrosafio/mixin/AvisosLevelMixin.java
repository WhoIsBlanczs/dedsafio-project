package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.Avisos;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Level.class)
public abstract class AvisosLevelMixin {
   @WrapMethod(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z")
   private boolean hs$avisos(BlockPos pos, BlockState state, int flags, int depth, Operation<Boolean> original) {
      int before = Avisos.pon(flags);

      try {
         Level self = (Level)(Object)this;
         if ((flags & 256) != 0 && !self.isClientSide() && !self.isOutsideBuildHeight(pos) && !self.getBlockState(pos).is(state.getBlock())) {
            self.removeBlockEntity(pos);
         }

         return original.call(pos, state, flags, depth);
      } finally {
         Avisos.pon(before);
      }
   }
}
