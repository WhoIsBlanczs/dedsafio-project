package ar.hombrosafio.mixin;

import ar.hombrosafio.space.Spaceship;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientShipTickMixin {
   @Inject(method = "tickEntities", at = @At("TAIL"))
   private void ship$tickOwnShip(CallbackInfo ci) {
      ClientLevel self = (ClientLevel)this;
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null
         && player.level() == self
         && player.getRootVehicle() instanceof Spaceship ship
         && !ship.isRemoved()
         && ship.tickedAt() != self.getGameTime()) {
         self.tickNonPassenger(ship);
      }
   }
}
