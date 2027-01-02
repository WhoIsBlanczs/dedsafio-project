package ar.hombrosafio.mixin;

import ar.hombrosafio.space.ShipPassengerPose;
import ar.hombrosafio.space.SpaceSuit;
import ar.hombrosafio.space.Spaceship;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class SpaceshipPassengerRendererMixin {
   @Unique
   private static final float HIP = 0.703F;
   @Unique
   private static final float LIFT = 0.287F;
   @Unique
   private static final float BACK = 0.273F;

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
      at = @At("TAIL")
   )
   private void ship$faceWindshield(LivingEntity entity, LivingEntityRenderState state, float partial, CallbackInfo ci) {
      ((ShipPassengerPose)state).space$reclined(entity.getVehicle() instanceof Spaceship);
      ((ShipPassengerPose)state).space$tilt(entity.getVehicle() instanceof Spaceship s ? s.tilt(partial) : 0.0F);
      float lean = 0.0F;
      if (entity instanceof Player player && SpaceSuit.floating(player)) {
         state.walkAnimationSpeed = 0.0F;
         if (SpaceSuit.flying(player)) {
            double speed = new Vec3(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo).length();
            float amount = (float)Math.clamp(speed / 0.35, 0.0, 1.0);
            amount = amount * amount * (3.0F - 2.0F * amount);
            float pitch = entity.getXRot(partial);
            lean = amount * (-90.0F - pitch);
            state.bodyRot = Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot);
            state.yRot = 0.0F;
            state.xRot = Math.clamp(pitch + lean, -80.0F, 80.0F);
         }
      }

      ((ShipPassengerPose)state).space$float(lean);
      if (entity.getVehicle() instanceof Spaceship ship) {
         state.bodyRot = Mth.rotLerp(partial, ship.yRotO, ship.getYRot()) + 180.0F;
         float pitch = entity.getXRot(partial) + (ship.phase() == 15 ? 0.0F : ship.tilt(partial));
         Vec3 look = Vec3.directionFromRotation(pitch, Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot));
         Vec3 cabin = look.yRot((float)Math.toRadians(Mth.rotLerp(partial, ship.yRotO, ship.getYRot()))).xRot((float)Math.toRadians(ship.tilt(partial)));
         float relYaw = (float)Math.toDegrees(Math.atan2(-cabin.x, cabin.y));
         float relPitch = (float)(-Math.toDegrees(Math.asin(Math.clamp(-cabin.z, -1.0, 1.0))));
         state.yRot = Math.clamp(relYaw, -75.0F, 75.0F);
         state.xRot = Math.clamp(relPitch, -60.0F, 60.0F);
      }
   }

   @Inject(method = "setupRotations", at = @At("TAIL"))
   private void ship$recline(LivingEntityRenderState state, PoseStack pose, float bodyRot, float scale, CallbackInfo ci) {
      float lean = ((ShipPassengerPose)state).space$float();
      if (lean != 0.0F) {
         pose.translate(0.0F, 0.9F, 0.0F);
         pose.rotateDegrees(Axis.XP, lean);
         pose.translate(0.0F, -0.9F, 0.0F);
      }

      if (((ShipPassengerPose)state).space$reclined()) {
         pose.rotateDegrees(Axis.XP, ((ShipPassengerPose)state).space$tilt());
         pose.rotateDegrees(Axis.YP, 180.0F);
         pose.translate(0.0F, 0.99F, -0.273F);
         pose.rotateDegrees(Axis.XP, 90.0F);
         pose.translate(0.0F, -0.703F, 0.0F);
      }
   }
}
