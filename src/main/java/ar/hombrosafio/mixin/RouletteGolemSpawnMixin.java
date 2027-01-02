package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.RouletteDifficultyChanges;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class RouletteGolemSpawnMixin {
   @Inject(method = "addEntity(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
   private void hs$blockIronAndSnowGolems(Entity var1, CallbackInfoReturnable<Boolean> var2) {
      if (RouletteDifficultyChanges.golemsDisabled(var1) && !P.entityTags(var1).contains("ic.mob")) {
         var1.discard();
         var2.setReturnValue(Boolean.FALSE);
      }
   }
}
