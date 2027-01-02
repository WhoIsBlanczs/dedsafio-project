package ar.hombrosafio.mixin;

import ar.hombrosafio.CustomTotems;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class LimboVisionMixin {
   @Inject(method = "nightVisionScale", at = @At("HEAD"), cancellable = true)
   private static void hs$steadyLimboVision(LivingEntity entity, float partial, CallbackInfoReturnable<Float> cir) {
      if (entity instanceof Player player && CustomTotems.hasLimbo(player)) {
         cir.setReturnValue(1.0F);
      }
   }
}
