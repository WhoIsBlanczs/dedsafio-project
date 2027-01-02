package ar.hombrosafio.oil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;

/** El petroleo frena a quien entra (en la 1.21.1 eso lo hace el bloque, no el fluido). */
public final class PetroleoBlock extends LiquidBlock {
   public PetroleoBlock(FlowingFluid fluid, Properties properties) {
      super(fluid, properties);
   }

   protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
      entity.makeStuckInBlock(state, new Vec3(0.45, 0.8, 0.45));
   }
}
