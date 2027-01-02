package ar.hombrosafio.gulag;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class GulagMusic {
   private static final ResourceLocation FLOORS = ResourceLocation.fromNamespaceAndPath("hombrosafio", "gulag.floor_music");
   private static final ResourceLocation RACE = ResourceLocation.fromNamespaceAndPath("hombrosafio", "gulag.race_music");
   private static SoundInstance music;
   private static ResourceLocation playing;

   private GulagMusic() {
   }

   static ResourceLocation track(GulagPayload state) {
      if (!state.visible()) {
         return null;
      } else if (!state.phase().equals("Piso en caída") && !state.phase().startsWith("Fundición") && !state.phase().startsWith("Papa Caliente")) {
         return (state.phase().startsWith("Carrera larga ·") || state.phase().startsWith("Duelo Orbital ·")) && !state.phase().endsWith("Preparados")
            ? RACE
            : null;
      } else {
         return FLOORS;
      }
   }

   static void receive(Minecraft client, GulagPayload state) {
      ResourceLocation track = track(state);
      if (track == null) {
         stop(client);
      } else if (music == null || !track.equals(playing)) {
         stop(client);
         client.getMusicManager().stopPlaying();
         music = new SimpleSoundInstance(
            track, SoundSource.MUSIC, track == RACE ? 0.6F : 0.48F, 1.0F, RandomSource.create(), true, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
         );
         playing = track;
         client.getSoundManager().play(music);
      }
   }

   public static ResourceLocation playing() {
      return music == null ? null : playing;
   }

   public static SoundInstance current() {
      return music;
   }

   static void stop(Minecraft client) {
      if (music != null) {
         client.getSoundManager().stop(music);
         music = null;
         playing = null;
      }
   }
}
