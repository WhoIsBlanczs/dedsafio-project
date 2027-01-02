package ar.hombrosafio;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class DormantMerchantBlock extends Block implements EntityBlock {
   public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
   private final VoxelShape[][] shapes = new VoxelShape[4][2];
   private static final ThreadLocal<Boolean> CLEARING_PARTNER = ThreadLocal.withInitial(() -> false);

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new DormantMerchantBlockEntity(pos, state);
   }

   public boolean placeFigure(ServerLevel level, BlockPos pos, Direction facing, ItemStack figure) {
      BlockPos top = pos.above();
      if (level.isInWorldBounds(pos) && level.isInWorldBounds(top) && level.getWorldBorder().isWithinBounds(pos) && level.getWorldBorder().isWithinBounds(top)) {
         BlockState oldLower = level.getBlockState(pos);
         BlockState oldUpper = level.getBlockState(top);
         if (oldLower.canBeReplaced() && oldUpper.canBeReplaced()) {
            BlockState state = (BlockState)this.defaultBlockState().setValue(FACING, facing);
            if (level.setBlock(pos, state, 3)
               && level.getBlockState(pos).is(this)
               && level.getBlockState(top).is(this)
               && level.getBlockEntity(pos) instanceof DormantMerchantBlockEntity lower
               && level.getBlockEntity(top) instanceof DormantMerchantBlockEntity upper) {
               lower.storeFigure(figure);
               upper.storeFigure(figure);
               return true;
            } else {
               level.setBlock(pos, oldLower, 35);
               level.setBlock(top, oldUpper, 35);
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   protected List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
      List<ItemStack> drops = super.getDrops(state, params);
      return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof DormantMerchantBlockEntity figure
         ? drops.stream().map(stack -> stack.is(GreenMerchants.DORMANT_ITEM) ? figure.collectedItem() : stack).toList()
         : drops;
   }

   public DormantMerchantBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(HALF, DoubleBlockHalf.LOWER)
      );

      for (int turn = 0; turn < 4; turn++) {
         for (int half = 0; half < 2; half++) {
            VoxelShape shape = Shapes.empty();

            for (double[] b : DormantMerchantShape.BOXES[half]) {
               double x0 = b[0];
               double z0 = b[2];
               double x1 = b[3];
               double z1 = b[5];

               for (int n = 0; n < turn; n++) {
                  double oldX0 = x0;
                  double oldX1 = x1;
                  x0 = 16.0 - z1;
                  x1 = 16.0 - z0;
                  z0 = oldX0;
                  z1 = oldX1;
               }

               shape = Shapes.or(shape, box(x0, b[1], z0, x1, b[4], z1));
            }

            this.shapes[turn][half] = shape.optimize();
         }
      }
   }

   protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      int turn = switch ((Direction)state.getValue(FACING)) {
         case EAST -> 1;
         case SOUTH -> 2;
         case WEST -> 3;
         default -> 0;
      };
      return this.shapes[turn][state.getValue(HALF) == DoubleBlockHalf.LOWER ? 0 : 1];
   }

   private static BlockPos partner(BlockPos pos, BlockState state) {
      return state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
   }

   private boolean isPartner(BlockState state, BlockState other) {
      return other.is(this) && state.getValue(HALF) != other.getValue(HALF);
   }

   private void clearPartner(Level level, BlockPos pos, BlockState state) {
      BlockPos other = partner(pos, state);
      if (this.isPartner(state, level.getBlockState(other))) {
         CLEARING_PARTNER.set(true);

         try {
            level.setBlock(other, Blocks.AIR.defaultBlockState(), 50);
         } finally {
            CLEARING_PARTNER.remove();
         }
      }
   }

   protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
      super.onPlace(state, level, pos, oldState, moved);
      if (!level.isClientSide() && !oldState.is(this)) {
         BlockPos other = partner(pos, state);
         // La 26.3 se saltaba este aviso al poner la otra mitad.
         if (level.getBlockState(other).is(this) && level.getBlockState(other).getValue(HALF) != state.getValue(HALF)) {
            return;
         }

         if (level.isInWorldBounds(other) && level.getBlockState(other).canBeReplaced()) {
            DoubleBlockHalf half = state.getValue(HALF) == DoubleBlockHalf.LOWER ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER;
            level.setBlock(other, (BlockState)state.setValue(HALF, half), 515);
         } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 35);
            popResource(level, pos, new ItemStack(GreenMerchants.DORMANT_ITEM));
         }
      }
   }

   public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      this.clearPartner(level, pos, state);
      return super.playerWillDestroy(level, pos, state, player);
   }

   protected void onRemove(BlockState viejo$, Level mundo$, BlockPos sitio$, BlockState nuevo$, boolean movido$) {
      super.onRemove(viejo$, mundo$, sitio$, nuevo$, movido$);
      if (!viejo$.is(nuevo$.getBlock()) && mundo$ instanceof ServerLevel nivel$) {
         this.affectNeighborsAfterRemoval(viejo$, nivel$, sitio$, movido$);
      }
   }

   protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
      if (!(Boolean)CLEARING_PARTNER.get()) {
         this.clearPartner(level, pos, state);
      }
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, HALF});
   }
}
