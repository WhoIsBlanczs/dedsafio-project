package ar.hombrosafio;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TallPedestalBlock extends Block {
   public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
   private static final VoxelShape LOWER_SHAPE = Shapes.or(
      box(1.0, 0.0, 1.0, 15.0, 4.0, 15.0),
      new VoxelShape[]{
         box(2.0, 4.0, 2.0, 14.0, 6.0, 14.0),
         box(3.0, 6.0, 3.0, 13.0, 16.0, 13.0),
         box(7.0, 12.0, 2.0, 9.0, 16.0, 3.0),
         box(7.0, 12.0, 13.0, 9.0, 16.0, 14.0),
         box(2.0, 12.0, 7.0, 3.0, 16.0, 9.0),
         box(13.0, 12.0, 7.0, 14.0, 16.0, 9.0)
      }
   );
   private static final VoxelShape UPPER_SHAPE = Shapes.or(
      box(3.0, 0.0, 3.0, 13.0, 8.0, 13.0),
      new VoxelShape[]{
         box(2.0, 8.0, 2.0, 14.0, 12.0, 14.0),
         box(1.0, 12.0, 1.0, 15.0, 16.0, 15.0),
         box(7.0, 0.0, 2.0, 9.0, 2.0, 3.0),
         box(7.0, 0.0, 13.0, 9.0, 2.0, 14.0),
         box(2.0, 0.0, 7.0, 3.0, 2.0, 9.0),
         box(13.0, 0.0, 7.0, 14.0, 2.0, 9.0)
      }
   );
   private static final ThreadLocal<Boolean> CLEARING_PARTNER = ThreadLocal.withInitial(() -> false);

   protected TallPedestalBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(HALF, DoubleBlockHalf.LOWER));
   }

   public static BlockPos basePos(BlockPos pos, BlockState state) {
      return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
   }

   private boolean isOwnBase(BlockState state) {
      return state.is(this) && state.getValue(HALF) == DoubleBlockHalf.LOWER;
   }

   protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
      return s.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER_SHAPE : UPPER_SHAPE;
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockPos pos = context.getClickedPos();
      Level level = context.getLevel();
      return level.isInWorldBounds(pos.above()) && level.getBlockState(pos.above()).canBeReplaced(context) ? this.defaultBlockState() : null;
   }

   public boolean ensureUpper(ServerLevel level, BlockPos pos) {
      if (this.isOwnBase(level.getBlockState(pos)) && level.isInWorldBounds(pos.above())) {
         BlockState upper = level.getBlockState(pos.above());
         return upper.is(this) && upper.getValue(HALF) == DoubleBlockHalf.UPPER
            ? true
            : upper.canBeReplaced() && level.setBlock(pos.above(), (BlockState)this.defaultBlockState().setValue(HALF, DoubleBlockHalf.UPPER), 3);
      } else {
         return false;
      }
   }

   protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
      super.onPlace(state, level, pos, oldState, moved);
      if (level instanceof ServerLevel server && !oldState.is(this)) {
         if (state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            if (!this.ensureUpper(server, pos)) {
               level.setBlock(pos, Blocks.AIR.defaultBlockState(), 35);
            }
         } else if (!this.isOwnBase(level.getBlockState(pos.below()))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 35);
         }
      }
   }

   protected void onRemove(BlockState viejo$, Level mundo$, BlockPos sitio$, BlockState nuevo$, boolean movido$) {
      super.onRemove(viejo$, mundo$, sitio$, nuevo$, movido$);
      if (!viejo$.is(nuevo$.getBlock()) && mundo$ instanceof ServerLevel nivel$) {
         this.affectNeighborsAfterRemoval(viejo$, nivel$, sitio$, movido$);
      }
   }

   protected void affectNeighborsAfterRemoval(BlockState old, ServerLevel level, BlockPos pos, boolean moved) {
      if (!(Boolean)CLEARING_PARTNER.get()) {
         this.pedestalRemoved(level, basePos(pos, old));
         BlockPos other = old.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
         BlockState partner = level.getBlockState(other);
         if (partner.is(this) && partner.getValue(HALF) != old.getValue(HALF)) {
            CLEARING_PARTNER.set(true);

            try {
               level.setBlock(other, Blocks.AIR.defaultBlockState(), 50);
            } finally {
               CLEARING_PARTNER.remove();
            }
         }
      }
   }

   protected void pedestalRemoved(ServerLevel level, BlockPos base) {
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{HALF});
   }
}
