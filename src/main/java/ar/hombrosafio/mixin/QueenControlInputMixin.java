package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaDevourer;
import ar.hombrosafio.jurasico.client.JurassicCreeperClient;
import ar.hombrosafio.jurasico.client.QueenAttackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class QueenControlInputMixin extends ClientInput {
   @Inject(method = "tick", at = @At("RETURN"))
   private void hs$noVoluntaryMovement(CallbackInfo ci) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (JurassicCreeperClient.trapped() || QueenAttackClient.pulling() || player != null && GlebaDevourer.isHeld(player)) {
         this.keyPresses = Input.EMPTY;
         this.moveVector = Vec2.ZERO;
      }
   }
}
