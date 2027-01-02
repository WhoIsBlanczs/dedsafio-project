package ar.hombrosafio.missions;

import ar.hombrosafio.TallPedestalBlock;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

public final class MissionPedestalBlock extends TallPedestalBlock implements EntityBlock {
   MissionPedestalBlock(Properties properties) {
      super(properties);
   }

   public static boolean isBase(BlockState state) {
      return state.is(DailyMissions.PEDESTAL) && state.getValue(HALF) == DoubleBlockHalf.LOWER;
   }

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new MissionPedestalEntity(pos, state) : null;
   }

   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
      return !l.isClientSide() && s.getValue(HALF) == DoubleBlockHalf.LOWER && type == DailyMissions.PEDESTAL_TYPE
         ? (level, pos, state, entity) -> ((MissionPedestalEntity)entity).tick((ServerLevel)level)
         : null;
   }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(held, state, level, pos, player, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      pos = basePos(pos, state);
      if (player instanceof ServerPlayer sp && !MissionRewards.canEdit(sp) && !Feature.MISIONES.on()) {
         SeasonGates.tellClosed(sp, Feature.MISIONES);
         return InteractionResult.SUCCESS;
      } else if (player instanceof ServerPlayer serverPlayer && MissionRewards.canEdit(serverPlayer)) {
         MissionRewards.openEditor(serverPlayer, pos);
         return InteractionResult.SUCCESS;
      } else if (held.is(DailyMissions.TOKEN)) {
         if (player instanceof ServerPlayer serverPlayer) {
            DailyMissions.redeem(serverPlayer, held, pos);
         }

         return InteractionResult.SUCCESS;
      } else {
         return ar.hombrosafio.compat.P.MANO_VACIA;
      }
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      pos = basePos(pos, state);
      if (player instanceof ServerPlayer sp && !MissionRewards.canEdit(sp) && !Feature.MISIONES.on()) {
         SeasonGates.tellClosed(sp, Feature.MISIONES);
         return InteractionResult.SUCCESS;
      } else {
         if (player instanceof ServerPlayer serverPlayer) {
            if (MissionRewards.canEdit(serverPlayer)) {
               MissionRewards.openEditor(serverPlayer, pos);
            } else if (player.getOffhandItem().is(DailyMissions.TOKEN)) {
               DailyMissions.redeem(serverPlayer, player.getOffhandItem(), pos);
            } else if (!MissionRewards.openPersonal(serverPlayer, pos)) {
               DailyMissions.status(serverPlayer);
            }
         }

         return InteractionResult.SUCCESS;
      }
   }

   protected void pedestalRemoved(ServerLevel level, BlockPos base) {
      MissionPedestalEntity.removeLabel(level, base);
   }
}
