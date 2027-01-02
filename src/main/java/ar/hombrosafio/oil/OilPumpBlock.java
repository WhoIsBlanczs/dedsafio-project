package ar.hombrosafio.oil;

import ar.hombrosafio.SpawnProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class OilPumpBlock extends BaseEntityBlock {
   protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
      return simpleCodec(p$ -> this);
   }

   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 17);
   public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty RUNNING = BlockStateProperties.POWERED;

   OilPumpBlock(Properties p) {
      super(p);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(PART, 0)).setValue(FACING, Direction.NORTH))
            .setValue(RUNNING, false)
      );
   }

   private static BlockPos offset(Direction f, int part) {
      int x = part % 3;
      int z = part / 3 % 2;
      int y = part / 6;

      return switch (f) {
         case EAST -> new BlockPos(-z, y, x);
         case SOUTH -> new BlockPos(-x, y, -z);
         case WEST -> new BlockPos(z, y, -x);
         default -> new BlockPos(x, y, z);
      };
   }

   public static BlockPos part(BlockPos base, Direction facing, int i) {
      return base.offset(offset(facing, i));
   }

   public static BlockPos base(BlockPos pos, BlockState s) {
      BlockPos d = offset((Direction)s.getValue(FACING), (Integer)s.getValue(PART));
      return pos.offset(-d.getX(), -d.getY(), -d.getZ());
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      b.add(new Property[]{PART, FACING, RUNNING});
   }

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(PART) == 0 ? new OilPumpEntity(pos, state) : null;
   }

   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
      return !l.isClientSide() && s.getValue(PART) == 0 ? createTickerHelper(t, OilMachine.TYPE, OilPumpEntity::tick) : null;
   }

   protected RenderShape getRenderShape(BlockState s) {
      return RenderShape.INVISIBLE;
   }

   public BlockState getStateForPlacement(BlockPlaceContext c) {
      Level l = c.getLevel();
      BlockPos base = c.getClickedPos();
      Direction facing = c.getHorizontalDirection().getOpposite();
      if (!l.isOutsideBuildHeight(base.below()) && l.getBlockState(base.below()).isFaceSturdy(l, base.below(), Direction.UP)) {
         for (int i = 0; i < 18; i++) {
            BlockPos p = part(base, facing, i);
            if (c.getPlayer() != null && SpawnProtection.isSpawnArea(l, p) && !SpawnProtection.canBuildAtSpawn(c.getPlayer())) {
               return null;
            }

            if (l.isOutsideBuildHeight(p)
               || !l.getWorldBorder().isWithinBounds(p)
               || !l.hasChunkAt(p)
               || !l.getBlockState(p).canBeReplaced(c)
               || !l.isUnobstructed(Blocks.STONE.defaultBlockState(), p, CollisionContext.empty())) {
               return null;
            }
         }

         return (BlockState)this.defaultBlockState().setValue(FACING, facing);
      } else {
         return null;
      }
   }

   public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack item) {
      super.setPlacedBy(l, p, s, who, item);
      OilMachine.edit(() -> {
         for (int i = 1; i < 18; i++) {
            l.setBlock(part(p, (Direction)s.getValue(FACING), i), (BlockState)s.setValue(PART, i), 3);
         }
      });
   }

   protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
      if (who instanceof ServerPlayer sp) {
         OilMachine.open(sp, p, s);
      }

      return InteractionResult.SUCCESS;
   }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack item, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(item, s, l, p, who, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack item, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
      if (who instanceof ServerPlayer sp) {
         OilMachine.open(sp, p, s);
      }

      return InteractionResult.SUCCESS;
   }

   protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
      return Shapes.block();
   }

   protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
      int i = (Integer)s.getValue(PART);
      int x = i % 3;
      int y = i / 6;
      if (y == 0) {
         return Block.box(0.0, 0.0, 0.0, 16.0, x == 2 ? 16.0 : 5.0, 16.0);
      } else if (x == 1) {
         return Block.box(4.0, 0.0, 4.0, 12.0, 16.0, 12.0);
      } else {
         return y == 2
            ? (((Direction)s.getValue(FACING)).getAxis() == Axis.X ? Block.box(4.0, 6.0, 0.0, 12.0, 14.0, 16.0) : Block.box(0.0, 6.0, 4.0, 16.0, 14.0, 12.0))
            : Shapes.empty();
      }
   }
}
