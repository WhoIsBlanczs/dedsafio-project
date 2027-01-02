package ar.hombrosafio.oil;

import ar.hombrosafio.SpawnProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

public final class DistillationBlock extends BaseEntityBlock {
   protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
      return simpleCodec(p$ -> this);
   }

   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
   public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty RUNNING = BlockStateProperties.POWERED;

   DistillationBlock(Properties p) {
      super(p);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(PART, 0)).setValue(FACING, Direction.NORTH))
            .setValue(RUNNING, false)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      b.add(new Property[]{PART, FACING, RUNNING});
   }

   public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
      return s.getValue(PART) == 0 ? new DistillationEntity(p, s) : null;
   }

   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
      return !l.isClientSide() && s.getValue(PART) == 0 ? createTickerHelper(t, Distillation.TYPE, DistillationEntity::tick) : null;
   }

   protected RenderShape getRenderShape(BlockState s) {
      return RenderShape.MODEL;
   }

   public BlockState getStateForPlacement(BlockPlaceContext c) {
      Level l = c.getLevel();
      BlockPos base = c.getClickedPos();
      if (!l.getBlockState(base.below()).isFaceSturdy(l, base.below(), Direction.UP)) {
         return null;
      }

      for (int i = 0; i < 3; i++) {
         BlockPos p = base.above(i);
         if (l.isOutsideBuildHeight(p)
            || !l.getWorldBorder().isWithinBounds(p)
            || !l.hasChunkAt(p)
            || !l.getBlockState(p).canBeReplaced(c)
            || !l.isUnobstructed(Blocks.STONE.defaultBlockState(), p, CollisionContext.empty())
            || c.getPlayer() != null && SpawnProtection.isSpawnArea(l, p) && !SpawnProtection.canBuildAtSpawn(c.getPlayer())) {
            return null;
         }
      }

      return (BlockState)this.defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
   }

   public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack item) {
      super.setPlacedBy(l, p, s, who, item);
      OilMachine.edit(() -> {
         for (int i = 1; i < 3; i++) {
            l.setBlock(p.above(i), (BlockState)((BlockState)s.setValue(PART, i)).setValue(RUNNING, false), 3);
         }
      });
   }

   protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
      return s.getValue(PART) == 0 ? Shapes.block() : Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
   }

   protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
      if (who instanceof ServerPlayer sp) {
         Distillation.open(sp, p, s);
      }

      return InteractionResult.SUCCESS;
   }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack item, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(item, s, l, p, who, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack item, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
      if (who instanceof ServerPlayer sp) {
         if (item.is(Distillation.CANISTER)) {
            Distillation.fillCanister(sp, Distillation.core(l, p, s), hand);
         } else {
            Distillation.open(sp, p, s);
         }
      }

      return InteractionResult.SUCCESS;
   }
}
