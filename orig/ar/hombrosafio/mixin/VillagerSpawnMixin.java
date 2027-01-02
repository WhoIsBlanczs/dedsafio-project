package ar.hombrosafio.mixin;

import ar.hombrosafio.VillagerRetirement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class VillagerSpawnMixin {
   @Inject(method = "addEntity(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
   private void hs$blockVanillaVillagers(Entity entity, CallbackInfoReturnable<Boolean> result) {
      if (VillagerRetirement.isDisabled(entity)) {
         entity.discard();
         result.setReturnValue(false);
      }
   }
}
