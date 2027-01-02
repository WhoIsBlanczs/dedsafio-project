package ar.hombrosafio.gulag;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class ColiseoRomper {
   private ColiseoRomper() {
   }

   static boolean si(ServerLevel var0, BlockPos var1) {
      if (!ColiseoGulag.activo()) {
         return GulagPillarsArena.editable(var1);
      } else if (var0 != null && ColiseoGulag.editable(var1)) {
         Block var2 = var0.getBlockState(var1).getBlock();
         return var2 == Blocks.COBWEB || var2 == Blocks.COBBLESTONE || var2 == Blocks.STONE || var2 == Blocks.OBSIDIAN;
      } else {
         return false;
      }
   }
}
