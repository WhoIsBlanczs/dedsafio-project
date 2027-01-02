package ar.hombrosafio.mixin.ledger;

import ar.hombrosafio.ProtectedChests;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.quiltservertools.ledger.actions.ItemChangeActionType", remap = false)
public abstract class LedgerRollbackMixin {
   @Inject(method = "getInventory", at = @At("HEAD"), cancellable = true)
   private void hs$protectedRollback(ServerLevel level, CallbackInfoReturnable<Container> cir) {
      try {
         BlockPos pos = (BlockPos)this.getClass().getMethod("getPos", new Class[0]).invoke(this, new Object[0]);
         level.getBlockState(pos);
         Container storage = ProtectedChests.ledgerInventory(level, pos);
         if (storage != null) {
            cir.setReturnValue(storage);
         }
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException("No se pudo resolver la posición de Ledger", e);
      }
   }
}
