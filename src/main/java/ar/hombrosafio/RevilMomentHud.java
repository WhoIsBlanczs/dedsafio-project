package ar.hombrosafio;

import java.util.Random;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class RevilMomentHud {
   private static final ResourceLocation GIF_LOCATION = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/reviil/animation.gif");
   private static final ResourceLocation RED_SCREEN_LOCATION = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/redscreen.png");
   private static final ResourceLocation SOUND_ID = ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette.revil");
   private static final long DURATION_MILLIS = 14938L;
   private static final long FADE_MILLIS = 700L;
   private static final int DISTORT_STRIPS = 24;
   private static final float DISTORT_WAVE_SPEED = 9.0F;
   private static final float DISTORT_WAVE_FREQ = 0.9F;
   private static final float DISTORT_WAVE_AMPLITUDE = 6.0F;
   private static final float DISTORT_SHAKE_HZ = 18.0F;
   private static GifTexture gif;
   private static boolean loading;
   private static boolean loadAttempted;
   private static boolean pendingTrigger;
   private static long startTimeMillis;
   private static boolean active = false;
   private static SoundInstance currentSound;

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(RevilMomentPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         if (payload.active()) {
            trigger();
         } else {
            stop();
         }
      }));
      ClientPlayConnectionEvents.JOIN.register((Join)(handler, sender, client) -> preload(client));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> stop());
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "revil_moment"), (g, delta) -> render(g));
   }

   public static void preload(Minecraft mc) {
      if (gif == null && !loading && !loadAttempted) {
         loading = true;
         loadAttempted = true;
         GifTexture.loadAsync(mc, GIF_LOCATION).whenComplete((loaded, error) -> mc.execute(() -> {
            loading = false;
            gif = loaded == null ? null : (GifTexture)loaded.orElse(null);
            if (pendingTrigger) {
               pendingTrigger = false;
               if (mc.getConnection() != null) {
                  beginPresentation();
               }
            }
         }));
      }
   }

   public static void trigger() {
      Minecraft mc = Minecraft.getInstance();
      preload(mc);
      if (loading) {
         pendingTrigger = true;
      } else {
         beginPresentation();
      }
   }

   public static void stop() {
      active = false;
      pendingTrigger = false;
      if (currentSound != null) {
         Minecraft.getInstance().getSoundManager().stop(currentSound);
         currentSound = null;
      }
   }

   public static boolean isActive() {
      return active;
   }

   private static void beginPresentation() {
      Minecraft mc = Minecraft.getInstance();
      if (currentSound != null) {
         mc.getSoundManager().stop(currentSound);
         currentSound = null;
      }

      startTimeMillis = System.currentTimeMillis();
      active = true;
      SimpleSoundInstance sound = new SimpleSoundInstance(
         SOUND_ID, SoundSource.PLAYERS, 1.0F, 1.0F, RandomSource.create(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
      );
      currentSound = sound;
      mc.getSoundManager().play(sound);
   }

   private static void render(GuiGraphicsExtractor g) {
      if (active) {
         long elapsed = System.currentTimeMillis() - startTimeMillis;
         if (elapsed >= 14938L) {
            stop();
         } else {
            Minecraft mc = Minecraft.getInstance();
            if (gif == null) {
               preload(mc);
               if (gif == null) {
                  stop();
                  return;
               }
            }

            int screenW = g.guiWidth();
            int screenH = g.guiHeight();
            float alpha = 1.0F;
            long remaining = 14938L - elapsed;
            if (remaining < 700L) {
               alpha = Math.max(0.0F, (float)remaining / 700.0F);
            }

            float redAlpha = 0.45F * alpha;
            int redAlphaByte = (int)(Math.clamp(redAlpha, 0.0F, 1.0F) * 255.0F);
            int redColor = redAlphaByte << 24 | 16777215;
            g.blit(RenderPipelines.GUI_TEXTURED, RED_SCREEN_LOCATION, 0, 0, 0.0F, 0.0F, screenW, screenH, screenW, screenH, redColor);
            ResourceLocation frame = gif.getFrameAt(elapsed);
            if (frame != null) {
               int drawSize = Math.max(1, Math.round(screenH * 0.7F));
               if (drawSize > screenW) {
                  drawSize = screenW;
               }

               int drawW = drawSize;
               int drawH = drawSize;
               int x = (screenW - drawW) / 2;
               int y = (screenH - drawH) / 2;
               float time = (float)System.nanoTime() / 1.0E9F;
               long shakeSeed = (long)(time * 18.0F);
               Random shakeRnd = new Random(shakeSeed * 1000003L + 17L);
               int shakeX = shakeRnd.nextInt(9) - 4;
               int shakeY = shakeRnd.nextInt(7) - 3;
               int strips = Math.max(1, Math.min(24, drawH));
               int baseStripH = drawH / strips;
               int srcY = 0;
               int charAlphaByte = (int)(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F);
               int charColor = charAlphaByte << 24 | 16777215;

               for (int i = 0; i < strips; i++) {
                  int h = i == strips - 1 ? drawH - srcY : baseStripH;
                  if (h <= 0) {
                     break;
                  }

                  int waveOffset = Math.round((float)Math.sin(time * 9.0F + i * 0.9F) * 6.0F);
                  g.blit(RenderPipelines.GUI_TEXTURED, frame, x + waveOffset + shakeX, y + srcY + shakeY, 0.0F, srcY, drawW, h, drawW, drawH, charColor);
                  srcY += h;
               }
            }
         }
      }
   }

   private RevilMomentHud() {
   }
}
