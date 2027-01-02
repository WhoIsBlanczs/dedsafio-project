package ar.hombrosafio.colossus;

import ar.hombrosafio.Compressor;
import ar.hombrosafio.ProtectedChests;
import ar.hombrosafio.RefugeBlocks;
import ar.hombrosafio.jurasico.JurassicContent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class AmberRuins {
   public static final int RADIUS = 6;

   private AmberRuins() {
   }

   public static boolean protectedBlock(ServerLevel level, BlockPos pos, BlockState state) {
      return state.getDestroySpeed(level, pos) < 0.0F
         || state.is(BlockTags.WITHER_IMMUNE)
         || state.hasBlockEntity()
         || state.is(ProtectedChests.BLOCK)
         || state.is(Compressor.BLOCK)
         || RefugeBlocks.protectedBlock(state);
   }

   public static Map<BlockPos, BlockState> plan(BlockPos center) {
      LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap();

      for (int x = -6; x <= 6; x++) {
         for (int z = -6; z <= 6; z++) {
            int r = x * x + z * z;
            if (r <= 36) {
               BlockState state = (r >= 25
                     ? Blocks.POLISHED_ANDESITE
                     : (Math.floorMod(x * 17 + z * 31, 7) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.TUFF_BRICKS))
                  .defaultBlockState();
               if (Math.abs(x) == 2 && Math.abs(z) == 2) {
                  state = JurassicContent.block("amber_block").defaultBlockState();
               }

               blocks.put(center.offset(x, -1, z), state);
            }
         }
      }

      for (int x : new int[]{-4, 4}) {
         for (int z : new int[]{-4, 4}) {
            blocks.put(center.offset(x, 0, z), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            blocks.put(center.offset(x, 1, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
            blocks.put(center.offset(x, 2, z), JurassicContent.block("amber_block").defaultBlockState());
            blocks.put(center.offset(x, 3, z), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
         }
      }

      return blocks;
   }

   public static Map<BlockPos, BlockState> build(ServerLevel level, BlockPos center) {
      Map<BlockPos, BlockState> plan = plan(center);
      LinkedHashMap<BlockPos, BlockState> previous = new LinkedHashMap();

      for (Entry<BlockPos, BlockState> entry : plan.entrySet()) {
         BlockPos pos = (BlockPos)entry.getKey();
         if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
            return null;
         }

         BlockState old = level.getBlockState(pos);
         if (protectedBlock(level, pos, old)) {
            return null;
         }

         previous.put(pos, old);
      }

      for (Entry<BlockPos, BlockState> entry : plan.entrySet()) {
         if (!level.getBlockState((BlockPos)entry.getKey()).equals(entry.getValue())
            && !level.setBlock((BlockPos)entry.getKey(), (BlockState)entry.getValue(), 3)) {
            restore(level, previous);
            return null;
         }
      }

      return previous;
   }

   public static void restore(ServerLevel level, Map<BlockPos, BlockState> states) {
      states.forEach((pos, state) -> level.setBlock(pos, state, 3));
   }
}
