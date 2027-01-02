package ar.hombrosafio.mixin;

import ar.hombrosafio.EndAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndPortalBlock.class)
public abstract class EndPortalAccessMixin {
   @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
   private void hs$noEndEntry(ServerLevel origin, Entity entity, BlockPos entry, CallbackInfoReturnable<TeleportTransition> result) {
      if (EndAccess.closed() && !Level.END.equals(origin.dimension())) {
         result.setReturnValue(null);
      }
   }
}
