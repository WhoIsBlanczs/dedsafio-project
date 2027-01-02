package com.alvaro842.remake;

public final class RiftTimeline {
   public static final float TICKS_PER_SECOND = 20.0F;
   public static final float SPREAD_SECONDS = 8.0F;
   public static final float SWEEP_SECONDS = 3.0F;
   public static final float LINE_START_SECONDS = 11.0F;
   public static final float LINE_SECONDS = 2.5F;
   public static final float OPEN_START_SECONDS = 13.5F;
   public static final float OPEN_SECONDS = 8.0F;
   public static final float OPEN_END_SECONDS = 21.5F;

   private RiftTimeline() {
   }

   public static float phase(float seconds) {
      return Math.max(0.0F, Math.min(seconds, 21.5F));
   }

   public static float phase(long now, long start, long stop, float partial) {
      return phase(now, start, stop, partial, 21.5F);
   }

   public static float phase(long now, long start, long stop, float partial, float maximum) {
      if (stop < 0L) {
         return Math.clamp(((float)(now - start) + partial) / 20.0F, 0.0F, maximum);
      }

      float atStop = Math.clamp((float)(stop - start) / 20.0F, 0.0F, maximum);
      return Math.max(0.0F, atStop - Math.max(0.0F, (float)(now - stop) + partial) / 20.0F);
   }

   public static float spread(float phase) {
      return easeInOut(clamp01(phase / 8.0F));
   }

   public static float sweep(float phase) {
      return clamp01((phase - 8.0F) / 3.0F);
   }

   public static float line(float phase) {
      float x = clamp01((phase - 11.0F) / 2.5F);
      return 1.0F - (1.0F - x) * (1.0F - x);
   }

   public static float open(float phase) {
      float x = easeInOut(clamp01((phase - 13.5F) / 8.0F));
      return clamp01(x + 0.03F * (float)Math.sin(x * 25.0F) * (1.0F - x) * x);
   }

   public static boolean isRunning(long now, long start, long stop) {
      return start >= 0L && stop < 0L;
   }

   public static boolean isVisible(long now, long start, long stop) {
      return start < 0L ? false : stop < 0L || (float)(now - stop) < phase((float)(stop - start) / 20.0F) * 20.0F;
   }

   private static float clamp01(float value) {
      return Math.clamp(value, 0.0F, 1.0F);
   }

   private static float easeInOut(float x) {
      return x * x * (3.0F - 2.0F * x);
   }
}
