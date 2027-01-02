package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaCombat;
import ar.hombrosafio.gleba.YellowCreeper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DamageSources.class)
public abstract class GlebaDamageSourceMixin {
   @Inject(method = "mobAttack", at = @At("HEAD"), cancellable = true)
   private void gleba$balancedBite(LivingEntity mob, CallbackInfoReturnable<DamageSource> cir) {
      if (GlebaCombat.profile(mob) != null) {
         cir.setReturnValue(GlebaCombat.source(mob, false));
      }
   }

   @Inject(
      method = "explosion(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/damagesource/DamageSource;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void gleba$balancedBlast(Entity direct, Entity cause, CallbackInfoReturnable<DamageSource> cir) {
      if (direct instanceof YellowCreeper creeper) {
         cir.setReturnValue(GlebaCombat.source(creeper, true));
      }
   }
}
