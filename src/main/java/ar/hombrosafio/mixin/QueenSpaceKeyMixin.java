package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.DevourerGrabClient;
import ar.hombrosafio.jurasico.client.QueenAttackClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class QueenSpaceKeyMixin {
   @Inject(method = "keyPress", at = @At("HEAD"))
   private void hs$physicalSpacePress(long handle, int action, KeyEvent event, CallbackInfo ci) {
      if (DevourerGrabClient.active()) {
         DevourerGrabClient.key(action, event.keycode());
      } else {
         QueenAttackClient.key(action, event.keycode());
      }
   }
}
