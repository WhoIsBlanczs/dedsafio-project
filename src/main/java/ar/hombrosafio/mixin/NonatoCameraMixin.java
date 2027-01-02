package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.gleba.nonato.NonatoCueClient;
import ar.hombrosafio.space.Spaceship;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

//CLIENTE
@Mixin(Camera.class)
public abstract class NonatoCameraMixin {
   @Shadow
   protected abstract void setPosition(Vec3 pos);

   @Shadow
   protected abstract void setRotation(float yaw, float pitch);

   @Shadow
   protected abstract void move(float a, float b, float c);

   @Shadow
   private float getMaxZoom(float distance) {
      throw new AssertionError();
   }

   @ModifyArgs(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
   private void nonato$shake(Args args, BlockGetter world, Entity entity, boolean detached, boolean mirrored, float partial) {
      args.set(0, (Float)args.get(0) + NonatoCueClient.yawShake(partial));
      args.set(1, (Float)args.get(1) + NonatoCueClient.pitchShake(partial));
   }

   @Inject(method = "setup", at = @At("TAIL"))
   private void ship$reclinedEyes(BlockGetter world, Entity entity, boolean detached, boolean mirrored, float partial, CallbackInfo ci) {
      if (entity != null && entity.getVehicle() instanceof Spaceship ship) {
         Vec3 base = new Vec3(Mth.lerp(partial, entity.xo, entity.getX()), Mth.lerp(partial, entity.yo, entity.getY()), Mth.lerp(partial, entity.zo, entity.getZ()));
         this.setPosition(base.add(ship.cabinOffset(new Vec3(0.0, 1.02, -0.64), partial)));
         float yaw = entity.getViewYRot(partial);
         float pitch = entity.getViewXRot(partial) + (ship.phase() == 15 ? 0.0F : ship.tilt(partial));
         if (detached && mirrored) {
            yaw += 180.0F;
            pitch = -pitch;
         }

         this.setRotation(yaw, pitch);
         if (detached) {
            this.move(-this.getMaxZoom(7.0F), 0.0F, 0.0F);
         }
      }
   }
}
