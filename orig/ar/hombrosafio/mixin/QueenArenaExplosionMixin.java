package ar.hombrosafio.mixin;

import ar.hombrosafio.jurasico.QueenArena;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerExplosion.class)
public abstract class QueenArenaExplosionMixin {
   @Shadow
   @Final
   private ServerLevel level;

   @ModifyVariable(method = "interactWithBlocks", at = @At("HEAD"), argsOnly = true)
   private List<BlockPos> hs$keepArenaBlocks(List<BlockPos> targets) {
      ArrayList<BlockPos> result = new ArrayList(targets.size());

      for (BlockPos p : targets) {
         if (!QueenArena.protectedAt(this.level, p)) {
            result.add(p);
         }
      }

      return result;
   }
}
