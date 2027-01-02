package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.gleba.GlebaDevourer;
import ar.hombrosafio.jurasico.client.JurassicCreeperClient;
import ar.hombrosafio.jurasico.client.QueenAttackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.player.KeyboardInput.class)
public abstract class QueenControlInputMixin {
   @Inject(method = "tick", at = @At("RETURN"))
   private void hs$noVoluntaryMovement(CallbackInfo ci) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (JurassicCreeperClient.trapped() || QueenAttackClient.pulling() || player != null && GlebaDevourer.isHeld(player)) {
         C.sinTeclas((net.minecraft.client.player.Input)(Object)this);
      }
   }
}
