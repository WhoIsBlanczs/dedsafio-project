package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.RouletteDifficultyChanges;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PathfinderMob.class)
public abstract class RouletteZombieLightMixin {
   @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
   private void hs$anyLight(LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason, CallbackInfoReturnable<Boolean> result) {
      PathfinderMob self = (PathfinderMob)(Object)this;
      if (RouletteDifficultyChanges.zombiesAnyLight() && RouletteDifficultyChanges.isRouletteZombie(self)) {
         result.setReturnValue(true);
      } else if (RouletteDifficultyChanges.creepersAnyLight() && self instanceof Creeper) {
         result.setReturnValue(true);
      }
   }
}
