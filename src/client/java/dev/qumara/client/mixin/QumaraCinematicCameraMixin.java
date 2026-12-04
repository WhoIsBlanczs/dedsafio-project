package dev.qumara.client.mixin;

import dev.qumara.cinematic.QumaraCameraEntity;
import dev.qumara.cinematic.QumaraCinematic;
import dev.qumara.entity.QumaraEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Camera.class})
public abstract class QumaraCinematicCameraMixin {
   @Shadow
   protected abstract void setPosition(double var1, double var3, double var5);

   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Inject(
      method = {"update"},
      at = {@At("TAIL")}
   )
   private void qumara$sampleCameraAtRenderRate(net.minecraft.client.DeltaTracker dt, CallbackInfo ci) {
      Camera self = (Camera)(Object)this;
      Entity focusedEntity = self.entity();
      if (focusedEntity == null) {
         return;
      }
      float tickDelta = self.getCameraEntityPartialTicks(dt);
      if (focusedEntity instanceof QumaraCameraEntity camera) {
         if (camera.level().getEntity(camera.getOwnerEntityId()) instanceof QumaraEntity boss && boss.isAlive()) {
            QumaraCinematic.CameraPose pose = QumaraCinematic.sampleCamera(camera, boss, camera.tickCount + tickDelta, tickDelta);
            this.setPosition(pose.x(), pose.y(), pose.z());
            this.setRotation(pose.yaw(), pose.pitch());
         }
      }
   }
}
