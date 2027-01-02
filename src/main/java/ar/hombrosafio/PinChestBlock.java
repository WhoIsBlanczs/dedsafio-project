package ar.hombrosafio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PinChestBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
   protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
      return simpleCodec(p$ -> this);
   }

   public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<ChestType> TYPE = BlockStateProperties.CHEST_TYPE;

   public PinChestBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(TYPE, ChestType.SINGLE))
            .setValue(BlockStateProperties.WATERLOGGED, false)
      );
   }

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new PinChestEntity(pos, state);
   }

   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return createTickerHelper(type, ProtectedChests.ENTITY_TYPE, PinChestEntity::tick);
   }

   protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int value) {
      BlockEntity entity = level.getBlockEntity(pos);
      return entity != null && entity.triggerEvent(id, value);
   }

   protected RenderShape getRenderShape(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if (state.getValue(TYPE) != ChestType.SINGLE) {
         return switch (ChestBlock.getConnectedDirection(state)) {
            case EAST -> box(1.0, 0.0, 1.0, 16.0, 14.0, 15.0);
            case WEST -> box(0.0, 0.0, 1.0, 15.0, 14.0, 15.0);
            case SOUTH -> box(1.0, 0.0, 1.0, 15.0, 14.0, 16.0);
            case NORTH -> box(1.0, 0.0, 0.0, 15.0, 14.0, 15.0);
            default -> box(1.0, 0.0, 1.0, 15.0, 14.0, 15.0);
         };
      } else {
         return box(1.0, 0.0, 1.0, 15.0, 14.0, 15.0);
      }
   }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(stack, state, level, pos, player, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return this.useWithoutItem(state, level, pos, player, hit);
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (player instanceof ServerPlayer serverPlayer) {
         ProtectedChests.requestOpen(serverPlayer, pos);
      }

      return InteractionResult.SUCCESS;
   }

   protected FluidState getFluidState(BlockState state) {
      return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, TYPE, BlockStateProperties.WATERLOGGED});
   }
}
