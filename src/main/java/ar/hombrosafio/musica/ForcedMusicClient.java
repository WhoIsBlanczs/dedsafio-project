package ar.hombrosafio.musica;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

public final class ForcedMusicClient {
   private static ForcedMusicClient.Song playing;

   private ForcedMusicClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(ForcedMusicPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         SoundManager sounds = Minecraft.getInstance().getSoundManager();
         if (playing != null) {
            sounds.stop(playing);
            playing = null;
         }

         if (!payload.sound().isEmpty()) {
            playing = new ForcedMusicClient.Song(ResourceLocation.parse(payload.sound()));
            sounds.play(playing);
         }
      }));
   }

   public static ForcedMusicClient.Song current() {
      return playing;
   }

   public static boolean playing() {
      return playing != null && Minecraft.getInstance().getSoundManager().isActive(playing);
   }

   public static final class Song extends AbstractSoundInstance {
      Song(ResourceLocation id) {
         super(id, SoundSource.MASTER, SoundInstance.createUnseededRandom());
         this.volume = 1.0F;
         this.pitch = 1.0F;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.looping = false;
         this.x = 0.0;
         this.y = 0.0;
         this.z = 0.0;
      }
   }
}
