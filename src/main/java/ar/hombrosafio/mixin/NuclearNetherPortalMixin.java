package ar.hombrosafio.mixin;

import ar.hombrosafio.RedDisasters;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NetherPortalBlock.class)
public abstract class NuclearNetherPortalMixin {
   @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
   private void hs$closeNetherBeforeSearch(ServerLevel origin, Entity entity, BlockPos pos, CallbackInfoReturnable<DimensionTransition> cir) {
      ResourceKey<Level> destination = origin.dimension().equals(Level.NETHER) ? Level.OVERWORLD : Level.NETHER;
      if (entity.getPassengersAndSelf().anyMatch(e -> e instanceof ServerPlayer p && RedDisasters.blocksTravel(p, destination))) {
         cir.setReturnValue(null);
      }
   }
}
