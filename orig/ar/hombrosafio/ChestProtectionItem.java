package ar.hombrosafio;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ChestProtectionItem extends Item {
   public ChestProtectionItem(Properties properties) {
      super(properties);
   }

   public InteractionResult useOn(UseOnContext context) {
      BlockState state = context.getLevel().getBlockState(context.getClickedPos());
      if (!state.is(Blocks.CHEST) && !state.is(Blocks.TRAPPED_CHEST)) {
         return InteractionResult.PASS;
      }

      if (context.getPlayer() instanceof ServerPlayer player) {
         ProtectedChests.requestSetup(player, context.getClickedPos(), context.getHand());
      }

      return InteractionResult.SUCCESS;
   }
}
