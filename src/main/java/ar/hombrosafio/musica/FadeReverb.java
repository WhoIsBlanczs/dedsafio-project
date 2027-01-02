package ar.hombrosafio.musica;

import ar.hombrosafio.mixin.ChannelAccessor;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.EXTEfx;

public final class FadeReverb {
   private static boolean tried;
   private static boolean ok;
   private static int effect;
   private static int slot;
   private static int filter;
   private static int songSlot;
   private static int songFilter;

   private FadeReverb() {
   }

   static void apply(ChannelAccess channels, float progress, ChannelHandle song, float songProgress) {
      channels.executeOnChannels(stream -> {
         if (init()) {
            set(slot, filter, progress);
            stream.forEach(channel -> route(channel, slot, filter, progress > 0.0F));
            AL10.alGetError();
         }
      });
      if (song != null) {
         song.execute(channel -> {
            if (init()) {
               set(songSlot, songFilter, songProgress);
               route(channel, songSlot, songFilter, songProgress > 0.0F);
               AL10.alGetError();
            }
         });
      }
   }

   private static void set(int slot, int filter, float progress) {
      EXTEfx.alAuxiliaryEffectSlotf(slot, 2, Math.min(1.0F, progress * 1.4F));
      EXTEfx.alFilterf(filter, 1, 1.0F);
      EXTEfx.alFilterf(filter, 2, Math.max(0.05F, 1.0F - progress * 0.95F));
   }

   private static void route(Channel channel, int slot, int filter, boolean on) {
      int source = ((ChannelAccessor)channel).hs$source();
      AL10.alSourcei(source, 131077, on ? filter : 0);
      AL11.alSource3i(source, 131078, on ? slot : 0, 0, 0);
   }

   private static boolean init() {
      if (tried) {
         return ok;
      }

      tried = true;

      try {
         AL10.alGetError();
         effect = EXTEfx.alGenEffects();
         EXTEfx.alEffecti(effect, 32769, 1);
         EXTEfx.alEffectf(effect, 5, 8.0F);
         EXTEfx.alEffectf(effect, 1, 1.0F);
         EXTEfx.alEffectf(effect, 2, 1.0F);
         EXTEfx.alEffectf(effect, 3, 0.9F);
         EXTEfx.alEffectf(effect, 9, 2.5F);
         EXTEfx.alEffectf(effect, 10, 0.08F);
         slot = EXTEfx.alGenAuxiliaryEffectSlots();
         EXTEfx.alAuxiliaryEffectSloti(slot, 1, effect);
         EXTEfx.alAuxiliaryEffectSlotf(slot, 2, 0.0F);
         filter = EXTEfx.alGenFilters();
         EXTEfx.alFilteri(filter, 32769, 1);
         songSlot = EXTEfx.alGenAuxiliaryEffectSlots();
         EXTEfx.alAuxiliaryEffectSloti(songSlot, 1, effect);
         EXTEfx.alAuxiliaryEffectSlotf(songSlot, 2, 0.0F);
         songFilter = EXTEfx.alGenFilters();
         EXTEfx.alFilteri(songFilter, 32769, 1);
         ok = AL10.alGetError() == 0;
      } catch (Throwable t) {
         ok = false;
      }

      return ok;
   }

   public static boolean available() {
      return ok;
   }
}
