package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.gleba.DevourerGrabClient;
import ar.hombrosafio.jurasico.client.QueenAttackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//CLIENTE
@Mixin(net.minecraft.client.KeyboardHandler.class)
public abstract class QueenSpaceKeyMixin {
   @Inject(method = "keyPress", at = @At("HEAD"))
   private void hs$physicalSpacePress(long handle, int key, int scan, int action, int mods, CallbackInfo ci) {
      int code = new KeyEvent(key, scan, mods).keycode();
      if (DevourerGrabClient.active()) {
         DevourerGrabClient.key(action, code);
      } else {
         QueenAttackClient.key(action, code);
      }
   }
}
