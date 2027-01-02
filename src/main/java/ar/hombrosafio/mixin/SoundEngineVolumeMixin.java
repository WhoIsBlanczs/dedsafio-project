package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.musica.FadeClient;
import ar.hombrosafio.musica.ForcedMusicClient.Song;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//CLIENTE
@Mixin(net.minecraft.client.sounds.SoundEngine.class)
public abstract class SoundEngineVolumeMixin {
   @Unique
   private static final ThreadLocal<SoundInstance> hs$current = new ThreadLocal<>();

   @Inject(method = "play", at = @At("HEAD"))
   private void hs$playStart(SoundInstance sound, CallbackInfo ci) {
      hs$current.set(sound);
   }

   @Inject(method = "play", at = @At("RETURN"))
   private void hs$playEnd(SoundInstance sound, CallbackInfo ci) {
      hs$current.remove();
   }

   @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("HEAD"))
   private void hs$volumeStart(SoundInstance sound, CallbackInfoReturnable<Float> result) {
      hs$current.set(sound);
   }

   @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
   private void hs$volumeEnd(SoundInstance sound, CallbackInfoReturnable<Float> result) {
      hs$current.remove();
   }

   @Inject(method = "calculateVolume(FLnet/minecraft/sounds/SoundSource;)F", at = @At("RETURN"), cancellable = true)
   private void hs$volume(float volume, SoundSource source, CallbackInfoReturnable<Float> result) {
      float original = (Float)result.getReturnValue();
      boolean song = hs$current.get() instanceof Song;
      float base = song ? Math.clamp(volume, 0.0F, 1.0F) : original;
      float fade = song ? FadeClient.musicVolume() : FadeClient.volume();
      if (base != original || fade < 1.0F) {
         result.setReturnValue(base * fade);
      }
   }
}
