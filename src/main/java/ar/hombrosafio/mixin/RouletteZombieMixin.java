package ar.hombrosafio.mixin;

import ar.hombrosafio.ClimbingNavigation;
import ar.hombrosafio.RouletteDifficultyChanges;
import net.minecraft.world.entity.monster.zombie.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Zombie.class)
public abstract class RouletteZombieMixin {
   @Inject(method = "tick", at = @At("TAIL"))
   private void hs$pressOn(CallbackInfo ci) {
      Zombie self = (Zombie)(Object)this;
      if (!self.level().isClientSide() && !self.isNoAi() && RouletteDifficultyChanges.zombiesClimb() && RouletteDifficultyChanges.isRouletteZombie(self)) {
         ClimbingNavigation.pressOn(self);
      }
   }

   @Inject(method = "isSunSensitive", at = @At("HEAD"), cancellable = true)
   private void hs$noSunburn(CallbackInfoReturnable<Boolean> result) {
      if (RouletteDifficultyChanges.zombiesClimb() && RouletteDifficultyChanges.isRouletteZombie((Zombie)(Object)this)) {
         result.setReturnValue(false);
      }
   }
}
