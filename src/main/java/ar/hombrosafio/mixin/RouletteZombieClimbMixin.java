package ar.hombrosafio.mixin;

import ar.hombrosafio.ClimbingNavigation;
import ar.hombrosafio.RouletteDifficultyChanges;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class RouletteZombieClimbMixin {
   @Inject(method = "onClimbable", at = @At("HEAD"), cancellable = true)
   private void hs$zombieClimbs(CallbackInfoReturnable<Boolean> result) {
      LivingEntity self = (LivingEntity)(Object)this;
      boolean wall = self.horizontalCollision || self instanceof Mob mob && mob.getNavigation() instanceof ClimbingNavigation nav && nav.gripping();
      if (wall && RouletteDifficultyChanges.zombiesClimb() && RouletteDifficultyChanges.isRouletteZombie(self)) {
         result.setReturnValue(true);
      }
   }
}
