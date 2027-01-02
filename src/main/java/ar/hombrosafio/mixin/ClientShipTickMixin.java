package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.crystal.CrystalClient;
import ar.hombrosafio.space.Spaceship;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//CLIENTE
@Mixin(ClientLevel.class)
public abstract class ClientShipTickMixin {
   @Inject(method = "tickEntities", at = @At("TAIL"))
   private void ship$tickOwnShip(CallbackInfo ci) {
      ClientLevel self = (ClientLevel)(Object)this;
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null
         && player.level() == self
         && player.getRootVehicle() instanceof Spaceship ship
         && !ship.isRemoved()
         && ship.tickedAt() != self.getGameTime()) {
         self.tickNonPassenger(ship);
      }
   }

   @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
   private void hs$crystalSky(Vec3 pos, float partial, CallbackInfoReturnable<Vec3> cir) {
      SkyRenderState state = new SkyRenderState();
      state.skyColor = cir.getReturnValue().toVector3f();
      CrystalClient.sky((ClientLevel)(Object)this, state);
      if (state.skyColor != null) {
         cir.setReturnValue(new Vec3(state.skyColor.x(), state.skyColor.y(), state.skyColor.z()));
      }
   }

   @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
   private void hs$clouds(float partial, CallbackInfoReturnable<Vec3> cir) {
      int c = Ambiente.nubes(cir.getReturnValue());
      cir.setReturnValue(new Vec3((c >> 16 & 255) / 255.0, (c >> 8 & 255) / 255.0, (c & 255) / 255.0));
   }
}
