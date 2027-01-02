package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaDevourer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class DevourerGrabPoseMixin {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL")
   )
   private void hs$danglingLegs(Avatar entity, AvatarRenderState state, float partial, CallbackInfo ci) {
      if (entity instanceof Player player && GlebaDevourer.isHeld(player)) {
         state.isPassenger = false;
      }
   }
}
