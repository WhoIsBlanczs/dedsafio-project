package ar.hombrosafio.musica;

import ar.hombrosafio.mixin.SoundEngineAccessor;
import ar.hombrosafio.mixin.SoundManagerAccessor;
import ar.hombrosafio.musica.ForcedMusicClient.Song;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import ar.hombrosafio.compat.cliente.HudElementRegistry;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

public final class FadeClient {
   private static final int RETURN_TICKS = 40;
   public static final int MUSIC_TAIL_TICKS = 240;
   private static boolean active;
   private static int duration = 1;
   private static int elapsed;
   private static float progress;
   private static float previous;
   private static float musicProgress;
   private static boolean applied;

   private FadeClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(FadePayload.TYPE, (payload, context) -> context.client().execute(() -> {
         active = payload.active();
         duration = Math.max(1, payload.durationTicks());
         elapsed = payload.elapsedTicks();
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         active = false;
         progress = 0.0F;
         previous = 0.0F;
         musicProgress = 0.0F;
      });
      ClientTickEvents.END_CLIENT_TICK.register(FadeClient::tick);
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "fade_out"), (g, delta) -> draw(g, delta.getGameTimeDeltaPartialTick(false)));
   }

   public static void draw(GuiGraphicsExtractor g, float partialTick) {
      float p = previous + (progress - previous) * partialTick;
      if (!(p <= 0.0F)) {
         float alpha = p * p * (3.0F - 2.0F * p);
         g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int)(alpha * 255.0F) << 24);
      }
   }

   public static float volume() {
      return 1.0F - progress;
   }

   public static float progress() {
      return progress;
   }

   public static float musicVolume() {
      return 1.0F - musicProgress;
   }

   public static float musicProgress() {
      return musicProgress;
   }

   private static void tick(Minecraft mc) {
      previous = progress;
      if (active) {
         elapsed++;
         progress = Math.min(1.0F, (float)elapsed / duration);
         float start = duration * 0.75F;
         musicProgress = Math.clamp((elapsed - start) / (duration - start + 240.0F), 0.0F, 1.0F);
      } else {
         progress = Math.max(0.0F, progress - 0.025F);
         musicProgress = Math.max(0.0F, musicProgress - 0.025F);
      }

      if (progress != 0.0F || musicProgress != 0.0F || applied) {
         SoundEngine engine = ((SoundManagerAccessor)mc.getSoundManager()).hs$engine();

         for (SoundSource source : SoundSource.values()) {
            engine.updateCategoryVolume(source, mc.options.getSoundSourceVolume(source));
         }

         Song song = ForcedMusicClient.current();
         ChannelHandle songChannel = song == null ? null : (ChannelHandle)((SoundEngineAccessor)engine).hs$playing().get(song);
         FadeReverb.apply(((SoundEngineAccessor)engine).hs$channels(), progress, songChannel, musicProgress);
         applied = progress > 0.0F || musicProgress > 0.0F;
      }
   }
}
