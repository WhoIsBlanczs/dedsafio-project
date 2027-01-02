package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboEncounters;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Mob.class)
public abstract class LimboVindicatorDamageMixin {
   @WrapOperation(
      method = "doHurtTarget",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"
      )
   )
   private boolean hs$balancedLimboVindicator(Entity target, ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
      Mob mob = (Mob)(Object)this;
      return Limbo.is(level) && LimboEncounters.vindicator(mob)
         ? (Boolean)original.call(new Object[]{target, level, mob.damageSources().source(LimboEncounters.VINDICATOR_DAMAGE, mob, mob), 55.555553F})
         : (Boolean)original.call(new Object[]{target, level, source, amount});
   }
}
