package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.Limbo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.ChestBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerExplosion.class)
public abstract class LimboChestExplosionMixin {
   @Shadow
   @Final
   private ServerLevel level;

   @ModifyVariable(method = "interactWithBlocks", at = @At("HEAD"), argsOnly = true)
   private List<BlockPos> hs$keepLimboChests(List<BlockPos> targets) {
      if (!Limbo.is(this.level)) {
         return targets;
      }

      ArrayList<BlockPos> result = new ArrayList(targets.size());

      for (BlockPos p : targets) {
         if (!(this.level.getBlockState(p).getBlock() instanceof ChestBlock)) {
            result.add(p);
         }
      }

      return result;
   }
}
