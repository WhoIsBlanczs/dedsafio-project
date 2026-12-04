package dev.qumara.client.mixin;

import dev.qumara.QumaraMod;
import dev.qumara.cinematic.QumaraCameraEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Hud.class})
public abstract class QumaraCinematicHudMixin {
   private static final Identifier TITLE_ART = QumaraMod.id("textures/gui/qumara_title.png");
   private static final Identifier SHOCKWAVE_ART = QumaraMod.id("textures/gui/qumara_shockwave.png");
   private static final Identifier ROAR_VISION_ART = QumaraMod.id("textures/gui/qumara_roar_vision.png");
   private static final Identifier CINEMATIC_LENS_ART = QumaraMod.id("textures/gui/qumara_cinematic_lens.png");
   private static final Identifier IMPACT_BURST_ART = QumaraMod.id("textures/gui/qumara_impact_burst.png");
   private static final QumaraCinematicHudMixin.ScreenBeat[] IMPACT_BEATS = new QumaraCinematicHudMixin.ScreenBeat[]{
      new QumaraCinematicHudMixin.ScreenBeat(124.0, 13.0, 0.48F, 1.0F, 0.58F, 0.86F),
      new QumaraCinematicHudMixin.ScreenBeat(196.0, 11.0, 0.32F, 0.92F, 0.62F, 0.78F),
      new QumaraCinematicHudMixin.ScreenBeat(210.0, 17.0, 0.62F, 1.0F, 0.72F, 0.39F),
      new QumaraCinematicHudMixin.ScreenBeat(214.0, 12.0, 0.36F, 0.73F, 0.55F, 1.0F),
      new QumaraCinematicHudMixin.ScreenBeat(371.0, 20.0, 0.74F, 1.0F, 0.72F, 0.4F),
      new QumaraCinematicHudMixin.ScreenBeat(387.0, 18.0, 0.66F, 0.83F, 0.55F, 1.0F),
      new QumaraCinematicHudMixin.ScreenBeat(397.0, 16.0, 0.58F, 1.0F, 0.54F, 0.83F)
   };

   @Inject(
      method = {"extractRenderState"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void qumara$hideHud(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      if (qumara$isPresentationCamera()) {
         qumara$referenceFade(context, tickCounter, ci);
         ci.cancel();
      }
   }

   private void qumara$referenceFade(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      Minecraft client = Minecraft.getInstance();
      if (client.getCameraEntity() instanceof QumaraCameraEntity camera) {
         double tick = camera.tickCount + tickCounter.getGameTimeDeltaPartialTick(false);
         double fadeIn = Mth.clamp((tick - 18.0) / 5.0, 0.0, 1.0);
         double fadeOut = Mth.clamp((36.0 - tick) / 5.0, 0.0, 1.0);
         double alpha = Math.min(fadeIn, fadeOut);
         if (alpha > 0.0) {
            int color = (int)Math.round(alpha * 255.0) << 24;
            context.fill(0, 0, context.guiWidth(), context.guiHeight(), color);
         }

         qumara$drawCinematicVignette(context, tick);
         qumara$drawImpactRipples(context, tick);
         qumara$drawShockwaves(context, tick);
         qumara$drawRoarVision(context, tick);
         qumara$drawCinematicBars(context, tick);
         double titleIn = Mth.clamp((tick - 350.0) / 8.0, 0.0, 1.0);
         double titleOut = Mth.clamp((394.0 - tick) / 12.0, 0.0, 1.0);
         float titleAlpha = (float)Math.min(titleIn, titleOut);
         if (!(titleAlpha <= 0.0F)) {
            int width = Math.min(240, Math.round(context.guiWidth() * 0.19F));
            int height = Math.round(width * 394.0F / 567.0F);
            int x = Math.round(context.guiWidth() * 0.045F);
            int y = Math.round(context.guiHeight() * 0.12F);
            dev.qumara.client.compat.Pintura.color(context, 1.0F, 1.0F, 1.0F, titleAlpha);
            dev.qumara.client.compat.Pintura.blit(context, TITLE_ART, x, y, width, height, 0.0F, 0.0F, 567, 394, 567, 394);
            dev.qumara.client.compat.Pintura.color(context, 1.0F, 1.0F, 1.0F, 1.0F);
         }
      }
   }

   private static void qumara$drawCinematicVignette(GuiGraphicsExtractor context, double tick) {
      double enter = smoothWindow(tick, 0.0, 10.0);
      double exit = Mth.clamp((400.0 - tick) / 8.0, 0.0, 1.0);
      float alpha = (float)(enter * exit * (0.44 + qumara$impactPulse(tick) * 0.18));
      if (!(alpha <= 0.0F)) {
         dev.qumara.client.compat.Pintura.color(context, 1.0F, 1.0F, 1.0F, alpha);
         dev.qumara.client.compat.Pintura.blit(context, CINEMATIC_LENS_ART, 0, 0, context.guiWidth(), context.guiHeight(), 0.0F, 0.0F, 512, 512, 512, 512);
         dev.qumara.client.compat.Pintura.color(context, 1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   private static void qumara$drawImpactRipples(GuiGraphicsExtractor context, double tick) {
      int screenWidth = context.guiWidth();
      int screenHeight = context.guiHeight();
      float maxDimension = Math.max(screenWidth, screenHeight);
      boolean drawing = false;
      double flash = 0.0;

      for (QumaraCinematicHudMixin.ScreenBeat beat : IMPACT_BEATS) {
         double progress = (tick - beat.tick()) / beat.duration();
         double pulse = beat.strength() * Math.exp(-square((tick - beat.tick()) / 0.95));
         flash = Math.max(flash, pulse);
         if (!(progress < 0.0) && !(progress >= 1.0)) {
            float eased = (float)(progress * (2.0 - progress));
            float size = maxDimension * (0.3F + eased * 1.12F);
            float alpha = (float)((1.0 - progress) * beat.strength() * 0.62);
            if (!drawing) {
               drawing = true;
            }

            dev.qumara.client.compat.Pintura.color(context, beat.red(), beat.green(), beat.blue(), alpha);
            int width = Math.round(size * 1.18F);
            int height = Math.round(size * 0.8F);
            dev.qumara.client.compat.Pintura.blit(context, SHOCKWAVE_ART, (screenWidth - width) / 2, (screenHeight - height) / 2, width, height, 0.0F, 0.0F, 512, 512, 512, 512);
            int burstSize = Math.round(maxDimension * (0.82F + eased * 0.95F));
            dev.qumara.client.compat.Pintura.color(context, beat.red(), beat.green(), beat.blue(), alpha * 0.76F);
            dev.qumara.client.compat.Pintura.blit(context, IMPACT_BURST_ART, (screenWidth - burstSize) / 2, (screenHeight - burstSize) / 2, burstSize, burstSize, 0.0F, 0.0F, 512, 512, 512, 512
            );
         }
      }

      if (drawing) {
         dev.qumara.client.compat.Pintura.color(context, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      int flashAlpha = Math.round((float)Math.min(1.0, flash) * 46.0F);
      if (flashAlpha > 0) {
         context.fill(0, 0, screenWidth, screenHeight, flashAlpha << 24 | 16574463);
      }
   }

   private static void qumara$drawCinematicBars(GuiGraphicsExtractor context, double tick) {
      int width = context.guiWidth();
      int height = context.guiHeight();
      double enter = smoothWindow(tick, 0.0, 10.0);
      double exit = Mth.clamp((400.0 - tick) / 8.0, 0.0, 1.0);
      double roarLife = smoothWindow(tick, 300.0, 304.0) * (1.0 - smoothWindow(tick, 392.0, 400.0));
      double roar = roarLife * (0.58 + 0.42 * Math.abs(Math.sin((tick - 300.0) * Math.PI / 8.0)));
      double impact = qumara$impactPulse(tick);
      int barHeight = Math.round((float)(height * (0.048 + roar * 0.032 + impact * 0.012) * enter * exit));
      if (barHeight > 0) {
         context.fill(0, 0, width, barHeight, -402653184);
         context.fill(0, height - barHeight, width, height, -402653184);
      }
   }

   private static double qumara$impactPulse(double tick) {
      double intensity = 0.0;

      for (QumaraCinematicHudMixin.ScreenBeat beat : IMPACT_BEATS) {
         intensity = Math.max(intensity, beat.strength() * Math.exp(-square((tick - beat.tick()) / 0.95)));
      }

      return Mth.clamp(intensity, 0.0, 1.0);
   }

   private static double smoothWindow(double tick, double start, double end) {
      double t = Mth.clamp((tick - start) / (end - start), 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static void qumara$drawShockwaves(GuiGraphicsExtractor context, double tick) {
      int screenWidth = context.guiWidth();
      int screenHeight = context.guiHeight();
      float maxDimension = Math.max(screenWidth, screenHeight);
      boolean drawing = false;

      for (int pulse = 0; pulse < 8; pulse++) {
         double progress = (tick - (300.0 + pulse * 14.0)) / 20.0;
         if (!(progress < 0.0) && !(progress >= 1.0)) {
            float eased = (float)(progress * (2.0 - progress));
            float size = maxDimension * (0.48F + eased * 1.1F);
            float alpha = (float)((1.0 - progress) * 0.58);
            if (!drawing) {
               drawing = true;
            }

            dev.qumara.client.compat.Pintura.color(context, 0.78F, 0.68F, 1.0F, alpha);
            int width = Math.round(size * 1.18F);
            int height = Math.round(size * 0.8F);
            dev.qumara.client.compat.Pintura.blit(context, SHOCKWAVE_ART, (screenWidth - width) / 2, (screenHeight - height) / 2, width, height, 0.0F, 0.0F, 512, 512, 512, 512);
         }
      }

      if (drawing) {
         dev.qumara.client.compat.Pintura.color(context, 1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   private static void qumara$drawRoarVision(GuiGraphicsExtractor context, double tick) {
      double progress = (tick - 300.0) / 100.0;
      if (!(progress < 0.0) && !(progress >= 1.0)) {
         int frame = Math.min(7, (int)(progress * 8.0));
         int width = context.guiWidth();
         int height = context.guiHeight();
         double fadeIn = Mth.clamp((tick - 300.0) / 1.4, 0.0, 1.0);
         double fadeOut = Mth.clamp((400.0 - tick) / 8.0, 0.0, 1.0);
         double pulse = 0.58 + 0.42 * Math.abs(Math.sin((tick - 300.0) * Math.PI / 8.0));
         float distortion = (float)Mth.clamp(fadeIn * fadeOut * pulse, 0.0, 1.0);
         float alpha = distortion * 0.82F;
         dev.qumara.client.compat.Pintura.color(context, 1.0F, 1.0F, 1.0F, alpha);
         int slices = 9;
         float pixelScale = Math.max(1.0F, width / 1280.0F);

         for (int band = 0; band < slices; band++) {
            double phase = tick * 2.7 + band * 1.83;
            int xOffset = Math.round((float)Math.sin(phase) * distortion * 18.0F * pixelScale);
            int yOffset = Math.round((float)Math.cos(phase * 0.73) * distortion * 3.0F * pixelScale);
            int top = band * height / slices;
            int bottom = (band + 1) * height / slices;
            dev.qumara.client.compat.Pintura.blit(context, ROAR_VISION_ART, xOffset, top + yOffset, width, bottom - top, 0.0F, frame * 540 + band * 60, 960, 60, 960, 4320);
         }

         dev.qumara.client.compat.Pintura.color(context, 1.0F, 1.0F, 1.0F, 1.0F);
         int tintAlpha = Math.round(distortion * 34.0F);
         if (tintAlpha > 0) {
            context.fill(0, 0, width, height, tintAlpha << 24 | 5380723);
         }

         for (int band = 0; band < 8; band++) {
            double phase = tick * 4.1 + band * 2.37;
            int bandHeight = 1 + Math.round(distortion * (2 + band % 3) * pixelScale);
            int y = Math.round((band + 0.5F) * height / 8.0F + (float)Math.sin(phase) * distortion * height * 0.018F);
            int shift = Math.round((float)Math.sin(phase * 1.31) * distortion * width * 0.025F);
            int tearAlpha = (int)Math.round(distortion * (18.0 + 14.0 * (0.5 + 0.5 * Math.sin(phase))) * 0.55);
            int left = Math.max(0, shift);
            int right = Math.min(width, width + shift);
            if (right > left && tearAlpha > 0) {
               context.fill(left, y, right, y + bandHeight, tearAlpha << 24 | (band % 2 == 0 ? 15023272 : 8084456));
            }
         }

         double flash = 0.0;

         for (int burst = 0; burst < 7; burst++) {
            double center = 300.0 + burst * 16.0 + 1.0;
            flash = Math.max(flash, (1.0 - burst * 0.045) * Math.exp(-square((tick - center) / 0.8)));
         }

         int flashAlpha = Math.round((float)(flash * distortion * 52.0));
         if (flashAlpha > 0) {
            context.fill(0, 0, width, height, flashAlpha << 24 | 16771583);
         }
      }
   }

   private static double square(double value) {
      return value * value;
   }

   private static boolean qumara$isPresentationCamera() {
      Minecraft client = Minecraft.getInstance();
      return client.getCameraEntity() instanceof QumaraCameraEntity;
   }

   private record ScreenBeat(double tick, double duration, float strength, float red, float green, float blue) {
   }
}
