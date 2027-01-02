package ar.hombrosafio;

import java.util.ArrayList;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

final class RouletteSounds {
   private static RoulettePayload state = RoulettePayload.NONE;
   private static final ArrayList<SoundInstance> voices = new ArrayList();
   private static int last = -1;
   static int submitted;

   static ResourceLocation id(String name) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette." + name);
   }

   static void register() {
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (mc.level != null && state.active()) {
            advance(mc, (int)Math.floor(RouletteHud.elapsed()));
         }
      });
   }

   static void receive(RoulettePayload payload, Minecraft mc) {
      if (!payload.active()) {
         if (state.active() && RouletteHud.elapsed() < 252.0) {
            stop(mc);
         }

         voices.clear();
         state = payload;
      } else {
         if (!state.active() || payload.sequence() != state.sequence()) {
            stop(mc);
            submitted = 0;
            last = payload.elapsed() - 1;
         }

         state = payload;
      }
   }

   static void reset(Minecraft mc) {
      stop(mc);
      state = RoulettePayload.NONE;
      last = -1;
   }

   private static void stop(Minecraft mc) {
      for (SoundInstance sound : voices) {
         mc.getSoundManager().stop(sound);
      }

      voices.clear();
   }

   private static void play(Minecraft mc, String cue, float volume, float pitch) {
      play(mc, id(cue), volume, pitch);
   }

   private static void play(Minecraft mc, ResourceLocation cue, float volume, float pitch) {
      SimpleSoundInstance sound = new SimpleSoundInstance(
         cue, SoundSource.PLAYERS, volume, pitch, RandomSource.create(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
      );
      voices.removeIf(s -> !mc.getSoundManager().isActive(s));
      voices.add(sound);
      mc.getSoundManager().play(sound);
      submitted++;
   }

   private static void advance(Minecraft mc, int elapsed) {
      elapsed = Math.min(277, elapsed);
      if (elapsed > last) {
         if (elapsed - last > 4) {
            last = elapsed - 1;
         }

         for (int t = last + 1; t <= elapsed; t++) {
            if (t == 0) {
               play(mc, "spin", 1.0F, 1.0F);
            }

            if (t == 218 && state.chosen() == RouletteColor.PINK) {
               play(mc, "nutria", 1.0F, 1.0F);
            }
         }

         last = elapsed;
      }
   }

   private RouletteSounds() {
   }
}
