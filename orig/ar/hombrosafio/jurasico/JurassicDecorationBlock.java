package ar.hombrosafio.jurasico;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class JurassicDecorationBlock extends Block {
   public JurassicDecorationBlock(Properties p) {
      super(p);
   }

   protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
      return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP);
   }

   protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess ticks, BlockPos p, Direction d, BlockPos q, BlockState n, RandomSource r) {
      return this.canSurvive(s, l, p) ? super.updateShape(s, l, ticks, p, d, q, n, r) : Blocks.AIR.defaultBlockState();
   }
}
