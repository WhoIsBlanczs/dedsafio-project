package ar.hombrosafio.mixin;

import ar.hombrosafio.config.Settings;
import ar.hombrosafio.space.FlightVisuals;
import ar.hombrosafio.space.OrbitSkyRenderer;
import ar.hombrosafio.space.Spaceship;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class SpaceshipCameraMixin {
   @Shadow
   private boolean detached;

   @Shadow
   protected abstract void setPosition(Vec3 var1);

   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Shadow
   protected abstract void move(float var1, float var2, float var3);

   @Shadow
   private float getMaxZoom(float distance) {
      throw new AssertionError();
   }

   @Inject(method = "alignWithEntity", at = @At("HEAD"), cancellable = true)
   private void ship$reclinedEyes(float partial, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      Entity entity = mc.getCameraEntity();
      if (entity != null && entity.getVehicle() instanceof Spaceship ship) {
         Vec3 base = new Vec3(
            Mth.lerp(partial, entity.xo, entity.getX()), Mth.lerp(partial, entity.yo, entity.getY()), Mth.lerp(partial, entity.zo, entity.getZ())
         );
         Vec3 offset = ship.cabinOffset(new Vec3(0.0, 1.02, -0.64), partial);
         this.detached = !mc.options.getCameraType().isFirstPerson();
         this.setPosition(base.add(offset));
         float yaw = entity.getViewYRot(partial);
         float pitch = entity.getViewXRot(partial) + (ship.phase() == 15 ? 0.0F : ship.tilt(partial));
         if (this.detached && mc.options.getCameraType().isMirrored()) {
            yaw += 180.0F;
            pitch = -pitch;
         }

         this.setRotation(yaw, pitch);
         if (this.detached) {
            this.move(-this.getMaxZoom(7.0F), 0.0F, 0.0F);
         }

         ci.cancel();
      }
   }

   @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
   private void ship$warpFov(float partial, CallbackInfoReturnable<Float> cir) {
      float jump = OrbitSkyRenderer.jumpProgress();
      if (jump >= 0.0F) {
         cir.setReturnValue(Math.min(160.0F, (Float)cir.getReturnValue() * FlightVisuals.warpFov(jump)));
      }

      Entity entity = Minecraft.getInstance().getCameraEntity();
      if (entity != null && entity.getVehicle() instanceof Spaceship ship && ship.phase() == 15) {
         double max = Settings.NAVE_VELOCIDAD.get() / 20.0;
         double over = Math.clamp((ship.getDeltaMovement().length() - max) / (max * 1.5), 0.0, 1.0);
         cir.setReturnValue((Float)cir.getReturnValue() * (float)(1.0 + 0.22 * over));
      }
   }
}
