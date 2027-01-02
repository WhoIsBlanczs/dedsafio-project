package ar.hombrosafio.mixin;

import ar.hombrosafio.ModerationIsland;
import ar.hombrosafio.gulag.Gulag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class GulagBlockItemMixin {
   @Inject(method = "canPlace", at = @At("HEAD"), cancellable = true)
   private void hs$pillarBuildLimit(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> result) {
      if (!context.getLevel().isClientSide()
         && (
            !Gulag.mayPlaceBlock(context.getPlayer(), context.getLevel(), context.getClickedPos())
               || !ModerationIsland.mayBuild(context.getPlayer(), context.getLevel(), context.getClickedPos())
         )) {
         result.setReturnValue(false);
      }
   }
}
