package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SafeBlock extends Block {
   public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final IntegerProperty X = IntegerProperty.create("x", 0, 3);
   public static final IntegerProperty Y = IntegerProperty.create("y", 0, 3);
   public static final IntegerProperty Z = IntegerProperty.create("z", 0, 3);
   private boolean dismantling;

   public SafeBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(X, 0))
               .setValue(Y, 0))
            .setValue(Z, 0)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, X, Y, Z});
   }

   public static BlockPos calculateOrigin(BlockPos pos, Direction facing) {
      int minY = pos.getY();
      int minX;
      int minZ;
      switch (facing) {
         case NORTH:
            minX = pos.getX() - 1;
            minZ = pos.getZ();
            break;
         case SOUTH:
            minX = pos.getX() - 1;
            minZ = pos.getZ() - 3;
            break;
         case WEST:
            minX = pos.getX();
            minZ = pos.getZ() - 1;
            break;
         case EAST:
            minX = pos.getX() - 3;
            minZ = pos.getZ() - 1;
            break;
         default:
            minX = pos.getX();
            minZ = pos.getZ();
      }

      return new BlockPos(minX, minY, minZ);
   }

   public static BlockPos origin(BlockPos pos, BlockState state) {
      return state.hasProperty(X) && state.hasProperty(Y) && state.hasProperty(Z)
         ? pos.offset(-(Integer)state.getValue(X), -(Integer)state.getValue(Y), -(Integer)state.getValue(Z))
         : pos;
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getHorizontalDirection().getOpposite();
      BlockPos pos = context.getClickedPos();
      Level level = context.getLevel();
      BlockPos origin = calculateOrigin(pos, facing);

      for (int dx = 0; dx < 4; dx++) {
         for (int dy = 0; dy < 4; dy++) {
            for (int dz = 0; dz < 4; dz++) {
               BlockPos p = origin.offset(dx, dy, dz);
               if (!p.equals(pos) && !level.getBlockState(p).canBeReplaced(context)) {
                  if (context.getPlayer() != null && !level.isClientSide()) {
                     P.sendOverlayMessage(context.getPlayer(), Component.literal("No hay suficiente espacio: la Caja Fuerte requiere 4x4x4 bloques libres."));
                  }

                  return null;
               }
            }
         }
      }

      int ox = pos.getX() - origin.getX();
      int oy = pos.getY() - origin.getY();
      int oz = pos.getZ() - origin.getZ();
      return (BlockState)((BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(X, ox)).setValue(Y, oy))
         .setValue(Z, oz);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      BlockPos origin = origin(pos, state);
      Direction facing = (Direction)state.getValue(FACING);
      int ox = (Integer)state.getValue(X);
      int oy = (Integer)state.getValue(Y);
      int oz = (Integer)state.getValue(Z);

      for (int dx = 0; dx < 4; dx++) {
         for (int dy = 0; dy < 4; dy++) {
            for (int dz = 0; dz < 4; dz++) {
               if (dx != ox || dy != oy || dz != oz) {
                  BlockPos p = origin.offset(dx, dy, dz);
                  level.setBlock(
                     p,
                     (BlockState)((BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(X, dx)).setValue(Y, dy))
                        .setValue(Z, dz),
                     3
                  );
               }
            }
         }
      }

      if (level instanceof ServerLevel server) {
         SafeManager.ensureDisplay(server, origin, facing);
      }
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.block();
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      BlockPos origin = origin(pos, state);
      if (level instanceof ServerLevel server) {
         SafeManager.ensureDisplay(server, origin, (Direction)state.getValue(FACING));
      }

      if (player instanceof ServerPlayer sp && !sp.isSpectator()) {
         SafeManager.openTeamSafe(sp, origin);
      }

      return InteractionResult.SUCCESS;
   }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(held, state, level, pos, player, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return this.useWithoutItem(state, level, pos, player, hit);
   }

   public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide() && !player.isCreative()) {
         BlockPos origin = origin(pos, state);
         popResource(level, origin.above(), new ItemStack(SafeManager.SAFE_ITEM));
      }

      return super.playerWillDestroy(level, pos, state, player);
   }

   protected void onRemove(BlockState viejo$, Level mundo$, BlockPos sitio$, BlockState nuevo$, boolean movido$) {
      super.onRemove(viejo$, mundo$, sitio$, nuevo$, movido$);
      if (!viejo$.is(nuevo$.getBlock()) && mundo$ instanceof ServerLevel nivel$) {
         this.affectNeighborsAfterRemoval(viejo$, nivel$, sitio$, movido$);
      }
   }

   protected void affectNeighborsAfterRemoval(BlockState old, ServerLevel level, BlockPos pos, boolean moved) {
      if (!this.dismantling) {
         this.dismantling = true;

         try {
            BlockPos origin = origin(pos, old);

            for (int dx = 0; dx < 4; dx++) {
               for (int dy = 0; dy < 4; dy++) {
                  for (int dz = 0; dz < 4; dz++) {
                     BlockPos other = origin.offset(dx, dy, dz);
                     if (!other.equals(pos) && level.getBlockState(other).is(this)) {
                        level.setBlock(other, Blocks.AIR.defaultBlockState(), 3);
                     }
                  }
               }
            }

            SafeManager.removeDisplay(level, origin);
         } finally {
            this.dismantling = false;
         }
      }
   }
}
