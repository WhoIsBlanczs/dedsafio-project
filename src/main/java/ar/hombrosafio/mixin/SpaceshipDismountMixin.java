package ar.hombrosafio.mixin;

import ar.hombrosafio.gulag.GulagRaceShip;
import ar.hombrosafio.space.Spaceship;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class SpaceshipDismountMixin {
   @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
   private void ship$staySeated(CallbackInfoReturnable<Boolean> cir) {
      Entity vehicle = ((Player)(Object)this).getVehicle();
      if (vehicle instanceof Spaceship s && s.flying() && !s.dockable() || vehicle instanceof GulagRaceShip) {
         cir.setReturnValue(false);
      }
   }
}
