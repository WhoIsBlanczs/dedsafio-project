package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public final class SlotMachineItem extends BlockItem {
   public SlotMachineItem(Block block, Properties properties) {
      super(block, properties);
   }

   public InteractionResult place(BlockPlaceContext context) {
      BlockPos base = context.getClickedPos();

      for (int i = 1; i <= 2; i++) {
         BlockPos upper = base.above(i);
         if (upper.getY() >= P.getMaxY(context.getLevel()) || !context.getLevel().getBlockState(upper).canBeReplaced()) {
            return InteractionResult.FAIL;
         }
      }

      return super.place(context);
   }
}
