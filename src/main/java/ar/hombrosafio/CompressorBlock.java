package ar.hombrosafio;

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

public final class CompressorBlock extends BaseEntityBlock {
   protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
      return simpleCodec(p$ -> this);
   }

   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);
   public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty RUNNING = BooleanProperty.create("running");

   CompressorBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(PART, 0)).setValue(RUNNING, false))
            .setValue(FACING, Direction.NORTH)
      );
   }

   public static BlockPos base(BlockPos pos, BlockState state) {
      int part = (Integer)state.getValue(PART);
      return pos.offset(-(part & 1), -(part >> 2 & 1), -(part >> 1 & 1));
   }

   static BlockPos part(BlockPos base, int part) {
      return base.offset(part & 1, part >> 2 & 1, part >> 1 & 1);
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{PART, RUNNING, FACING});
   }

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(PART) == 0 ? new CompressorEntity(pos, state) : null;
   }

   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return !level.isClientSide() && state.getValue(PART) == 0 ? createTickerHelper(type, Compressor.TYPE, CompressorEntity::tick) : null;
   }

   protected RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Level level = context.getLevel();
      BlockPos base = context.getClickedPos();

      for (int i = 0; i < 8; i++) {
         BlockPos pos = part(base, i);
         if (level.isOutsideBuildHeight(pos)
            || !level.getWorldBorder().isWithinBounds(pos)
            || !level.getBlockState(pos).canBeReplaced(context)
            || !level.isUnobstructed(Blocks.STONE.defaultBlockState(), pos, CollisionContext.empty())) {
            return null;
         }
      }

      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      Compressor.edit(() -> {
         for (int i = 1; i < 8; i++) {
            level.setBlock(part(pos, i), (BlockState)state.setValue(PART, i), 3);
         }
      });
      if (level.getBlockEntity(pos) instanceof CompressorEntity core) {
         core.owner = placer.getUUID();
         core.setChanged();
      }
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (player instanceof ServerPlayer p) {
         Compressor.request(p, pos, InteractionHand.MAIN_HAND, false);
      }

      return InteractionResult.SUCCESS;
   }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(stack, state, level, pos, player, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (player instanceof ServerPlayer p) {
         Compressor.request(p, pos, hand, stack.is(ProtectedChests.KIT));
      }

      return InteractionResult.SUCCESS;
   }

   protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
      CompressorEntity core = Compressor.core(level, pos, state);
      return core != null && !core.locked ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
   }
}
