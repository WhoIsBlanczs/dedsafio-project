package ar.hombrosafio.mixin;

import ar.hombrosafio.nuclear.NuclearCreepers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class RadioactiveSphereItemEntityMixin {
   @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
   private void hs$preventExplosionAndFireDamage(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
      ItemEntity entity = (ItemEntity)(Object)this;
      if (entity.getItem().is(NuclearCreepers.ESFERA_RADIACTIVA) && (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FIRE))) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "ignoreExplosion", at = @At("HEAD"), cancellable = true)
   private void hs$ignoreExplosions(Explosion explosion, CallbackInfoReturnable<Boolean> cir) {
      ItemEntity entity = (ItemEntity)(Object)this;
      if (entity.getItem().is(NuclearCreepers.ESFERA_RADIACTIVA)) {
         cir.setReturnValue(true);
      }
   }
}
