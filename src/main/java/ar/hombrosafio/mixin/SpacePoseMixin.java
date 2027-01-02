package ar.hombrosafio.mixin;

import ar.hombrosafio.space.SpaceSuit;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class SpacePoseMixin {
   @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
   private void space$upright(CallbackInfo ci) {
      Player self = (Player)(Object)this;
      if (SpaceSuit.floating(self) && !self.isSleeping()) {
         self.setPose(Pose.STANDING);
         ci.cancel();
      }
   }
}
