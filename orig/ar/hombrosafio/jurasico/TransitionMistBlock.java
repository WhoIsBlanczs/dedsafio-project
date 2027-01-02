package ar.hombrosafio.jurasico;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public final class TransitionMistBlock extends Block {
   public TransitionMistBlock(Properties p) {
      super(p);
   }

   protected void entityInside(BlockState s, Level l, BlockPos pos, Entity e, InsideBlockEffectApplier applier, boolean precise) {
      if (e instanceof ServerPlayer p) {
         JurassicTravel.touch(p, pos);
      }
   }
}
