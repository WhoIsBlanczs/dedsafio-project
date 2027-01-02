package ar.hombrosafio;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class DeathAnimationHud {
   private static final ResourceLocation GIF_LOCATION = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/death/animation.gif");
   private static final ResourceLocation SOUND_ID = ResourceLocation.fromNamespaceAndPath("hombrosafio", "death");
   private static final long DURATION_MILLIS = 6153L;
   private static final long FADE_MILLIS = 700L;
   private static final int BASE_SIZE = 326;
   private static GifTexture gif;
   private static boolean loading;
   private static boolean loadAttempted;
   private static DeathAnimationPayload pendingPayload;
   private static DeathAnimationPayload currentPayload;
   private static long startTimeMillis;
   private static boolean active = false;

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(DeathAnimationPayload.TYPE, (payload, context) -> context.client().execute(() -> trigger(payload)));
      ClientPlayConnectionEvents.JOIN.register((Join)(handler, sender, client) -> preload(client));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         active = false;
         pendingPayload = null;
         currentPayload = null;
      });
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "death_overlay"), (g, delta) -> render(g));
   }

   public static void preload(Minecraft mc) {
      if (gif == null && !loading && !loadAttempted) {
         loading = true;
         loadAttempted = true;
         GifTexture.loadAsync(mc, GIF_LOCATION).whenComplete((loaded, error) -> mc.execute(() -> {
            loading = false;
            gif = loaded == null ? null : (GifTexture)loaded.orElse(null);
            if (pendingPayload != null) {
               DeathAnimationPayload pending = pendingPayload;
               pendingPayload = null;
               if (mc.getConnection() != null) {
                  beginAnimation(pending);
               }
            }
         }));
      }
   }

   public static void trigger(DeathAnimationPayload payload) {
      Minecraft mc = Minecraft.getInstance();
      preload(mc);
      if (loading) {
         pendingPayload = payload;
      } else {
         beginAnimation(payload);
      }
   }

   private static void beginAnimation(DeathAnimationPayload payload) {
      currentPayload = payload;
      startTimeMillis = System.currentTimeMillis();
      active = true;
      Minecraft mc = Minecraft.getInstance();
      SimpleSoundInstance sound = new SimpleSoundInstance(
         SOUND_ID, SoundSource.PLAYERS, 1.0F, 1.0F, RandomSource.create(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
      );
      mc.getSoundManager().play(sound);
   }

   private static void render(GuiGraphicsExtractor g) {
      if (active) {
         long elapsed = System.currentTimeMillis() - startTimeMillis;
         if (elapsed >= 6153L) {
            active = false;
         } else {
            Minecraft mc = Minecraft.getInstance();
            if (gif == null) {
               preload(mc);
               if (gif == null) {
                  active = false;
                  return;
               }
            }

            ResourceLocation frame = gif.getFrameAt(elapsed);
            if (frame != null) {
               int screenW = g.guiWidth();
               int screenH = g.guiHeight();
               float screenAspect = (float)screenW / Math.max(1, screenH);
               float gifAspect = (float)gif.getWidth() / Math.max(1, gif.getHeight());
               int drawW;
               int drawH;
               if (screenAspect > gifAspect) {
                  drawW = screenW;
                  drawH = Math.round(screenW / gifAspect);
               } else {
                  drawH = screenH;
                  drawW = Math.round(screenH * gifAspect);
               }

               int x = (screenW - drawW) / 2;
               int y = (screenH - drawH) / 2;
               float alpha = 1.0F;
               long remaining = 6153L - elapsed;
               if (remaining < 700L) {
                  alpha = Math.max(0.0F, (float)remaining / 700.0F);
               }

               int alphaByte = (int)(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F);
               int color = alphaByte << 24 | 16777215;
               g.blit(RenderPipelines.GUI_TEXTURED, frame, x, y, 0.0F, 0.0F, drawW, drawH, drawW, drawH, color);
               if (currentPayload != null && currentPayload.deathMessage() != null && !currentPayload.deathMessage().isBlank()) {
                  int textY = y + Math.round(drawH * 0.78F);
                  int textColor = alphaByte << 24 | 16733525;
                  g.centeredText(mc.font, currentPayload.deathMessage(), screenW / 2, textY, textColor);
               }
            }
         }
      }
   }

   private DeathAnimationHud() {
   }
}
