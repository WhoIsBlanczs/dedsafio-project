package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public final class SlotMachineBlock extends Block implements EntityBlock {
   public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<SlotMachineBlock.Part> PART = EnumProperty.create("part", SlotMachineBlock.Part.class);
   private boolean dismantling;

   public SlotMachineBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PART, SlotMachineBlock.Part.BASE)
      );
   }

   protected RenderShape getRenderShape(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(PART) == SlotMachineBlock.Part.BASE ? new SlotMachineEntity(pos, state) : null;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, PART});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public static BlockPos base(BlockPos pos, BlockState state) {
      return pos.below(((SlotMachineBlock.Part)state.getValue(PART)).ordinal());
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (state.getValue(PART) == SlotMachineBlock.Part.BASE) {
         level.setBlock(pos.above(), (BlockState)state.setValue(PART, SlotMachineBlock.Part.REELS), 3);
         level.setBlock(pos.above(2), (BlockState)state.setValue(PART, SlotMachineBlock.Part.TOP), 3);
         if (level instanceof ServerLevel server) {
            Casino.ensureVisuals(server, pos, (Direction)state.getValue(FACING));
         }
      }
   }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(held, state, level, pos, player, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!Feature.TRAGAMONEDAS.on()) {
         SeasonGates.tellClosed(player, Feature.TRAGAMONEDAS);
         return InteractionResult.SUCCESS;
      }

      if (!held.is(Casino.TOKEN)) {
         if (Casino.tierOf(held) != null) {
            if (player instanceof ServerPlayer sp) {
               P.sendOverlayMessage(sp, Component.literal("La tragamonedas solo acepta fichas naranjas. Cambialas con el Cambista."));
            }

            return InteractionResult.SUCCESS;
         } else {
            return ar.hombrosafio.compat.P.MANO_VACIA;
         }
      } else {
         if (level instanceof ServerLevel server) {
            Casino.play(server, base(pos, state), (Direction)state.getValue(FACING), player, held);
         }

         return InteractionResult.SUCCESS;
      }
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (level instanceof ServerLevel server) {
         Casino.ensureVisuals(server, base(pos, state), (Direction)state.getValue(FACING));
         if (player instanceof ServerPlayer sp) {
            P.sendOverlayMessage(sp, Component.literal("Insertá una ficha naranja para jugar a la tragamonedas."));
         }
      }

      return InteractionResult.SUCCESS;
   }

   public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide() && !player.isCreative()) {
         popResource(level, base(pos, state), new ItemStack(Casino.MACHINE_ITEM));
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
            BlockPos base = base(pos, old);

            for (int i = 0; i < 3; i++) {
               BlockPos other = base.above(i);
               if (!other.equals(pos) && level.getBlockState(other).is(this)) {
                  level.setBlock(other, Blocks.AIR.defaultBlockState(), 3);
               }
            }

            Casino.remove(level, base);
         } finally {
            this.dismantling = false;
         }
      }
   }

   public enum Part implements StringRepresentable {
      BASE("base"),
      REELS("reels"),
      TOP("top");

      private final String name;

      Part(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
