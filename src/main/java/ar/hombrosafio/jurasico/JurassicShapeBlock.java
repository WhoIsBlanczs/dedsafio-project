package ar.hombrosafio.jurasico;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class JurassicShapeBlock extends Block {
   private final VoxelShape shape;
   private final boolean solid;

   public JurassicShapeBlock(Properties p, VoxelShape shape, boolean solid) {
      super(p);
      this.shape = shape;
      this.solid = solid;
   }

   protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
      return this.shape;
   }

   protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
      return this.solid ? this.shape : Shapes.empty();
   }
}
