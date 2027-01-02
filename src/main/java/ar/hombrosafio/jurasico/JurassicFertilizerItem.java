package ar.hombrosafio.jurasico;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

public final class JurassicFertilizerItem extends Item {
   public JurassicFertilizerItem(Properties p) {
      super(p);
   }

   public InteractionResult useOn(UseOnContext c) {
      BlockState state = c.getLevel().getBlockState(c.getClickedPos());
      if (state.getBlock() instanceof FruitCropBlock crop && (Integer)state.getValue(FruitCropBlock.AGE) != 3) {
         if (c.getLevel() instanceof ServerLevel l) {
            crop.grow(l, c.getClickedPos(), state);
            l.sendParticles(
               ParticleTypes.HAPPY_VILLAGER,
               c.getClickedPos().getX() + 0.5,
               c.getClickedPos().getY() + 0.5,
               c.getClickedPos().getZ() + 0.5,
               8,
               0.25,
               0.25,
               0.25,
               0.0
            );
            if (c.getPlayer() == null || !c.getPlayer().hasInfiniteMaterials()) {
               c.getItemInHand().shrink(1);
            }
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.PASS;
      }
   }
}
