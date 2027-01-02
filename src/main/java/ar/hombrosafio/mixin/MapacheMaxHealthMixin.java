package ar.hombrosafio.mixin;

import ar.hombrosafio.coliseo.MapacheBoss;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MapacheMaxHealthMixin {
   @Inject(method = "getMaxHealth", at = @At("HEAD"), cancellable = true)
   private void hs$mapacheMaxHealth(CallbackInfoReturnable<Float> result) {
      if ((Object)this instanceof ServerPlayer player) {
         float max = MapacheBoss.maxHealthOverride(player);
         if (max > 0.0F) {
            result.setReturnValue(max);
         }
      }
   }
}
