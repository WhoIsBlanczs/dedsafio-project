package ar.hombrosafio.mixin;

import ar.hombrosafio.space.ShipPassengerPose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class SpaceshipPassengerStateMixin implements ShipPassengerPose {
   @Unique
   private boolean space$reclined;
   @Unique
   private float space$tilt;
   @Unique
   private float space$float;

   public float space$float() {
      return this.space$float;
   }

   public void space$float(float value) {
      this.space$float = value;
   }

   public boolean space$reclined() {
      return this.space$reclined;
   }

   public void space$reclined(boolean value) {
      this.space$reclined = value;
   }

   public float space$tilt() {
      return this.space$tilt;
   }

   public void space$tilt(float value) {
      this.space$tilt = value;
   }
}
