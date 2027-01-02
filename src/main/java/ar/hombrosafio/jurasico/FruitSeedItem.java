package ar.hombrosafio.jurasico;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

public final class FruitSeedItem extends Item {
   private final FruitCropBlock crop;

   public FruitSeedItem(Properties p, FruitCropBlock crop) {
      super(p);
      this.crop = crop;
   }

   public InteractionResult useOn(UseOnContext c) {
      if (c.getClickedFace().getAxis().isHorizontal() && c.getLevel().getBlockState(c.getClickedPos()).is(JurassicContent.block(this.crop.log))) {
         BlockPos pos = c.getClickedPos().relative(c.getClickedFace());
         if (c.getLevel().getBlockState(pos).canBeReplaced()
            && (c.getPlayer() == null || c.getPlayer().mayUseItemAt(pos, c.getClickedFace(), c.getItemInHand()))) {
            if (c.getLevel() instanceof ServerLevel l) {
               l.setBlock(pos, (BlockState)this.crop.defaultBlockState().setValue(FruitCropBlock.FACING, c.getClickedFace().getOpposite()), 3);
               if (c.getPlayer() == null || !c.getPlayer().hasInfiniteMaterials()) {
                  c.getItemInHand().shrink(1);
               }
            }

            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.FAIL;
      }
   }
}
