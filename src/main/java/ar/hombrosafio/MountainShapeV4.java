package ar.hombrosafio;

import java.util.Arrays;

public final class MountainShapeV4 {
   public static final int RADIUS = 100;
   public static final int HEIGHT = 94;
   public static final int SUMMIT = 38;
   public static final int WIDTH = 201;
   public static final int TRAIL_START = 96;
   public static final int TRAIL_TAPER = 59;
   private static final int[] HEIGHTS = new int[40401];
   private static final boolean[] TRAIL = new boolean[40401];

   private MountainShapeV4() {
   }

   private static int ramp(double t) {
      return Math.min(94, (int)Math.round(t * 97.0));
   }

   private static int index(int x, int z) {
      return (z + 100) * 201 + x + 100;
   }

   public static int height(int x, int z) {
      return HEIGHTS[index(x, z)];
   }

   public static boolean trail(int x, int z) {
      return TRAIL[index(x, z)];
   }

   static {
      double[] nearest = new double[HEIGHTS.length];
      Arrays.fill(nearest, Double.POSITIVE_INFINITY);
      int[] trailHeight = new int[HEIGHTS.length];

      for (int i = 0; i <= 2600; i++) {
         double t = Math.min(1.0, i / 2500.0);
         double a = (Math.PI / 2) + t * Math.PI * 4.5;
         double r = 96.0 - 59.0 * t - (i > 2500 ? (i - 2500) * 0.05 : 0.0);
         double x = Math.cos(a) * r;
         double z = Math.sin(a) * r;

         for (int dx = (int)Math.floor(x) - 4; dx <= (int)Math.ceil(x) + 4; dx++) {
            for (int dz = (int)Math.floor(z) - 4; dz <= (int)Math.ceil(z) + 4; dz++) {
               if (Math.abs(dx) <= 100 && Math.abs(dz) <= 100) {
                  int index = index(dx, dz);
                  double d = Math.hypot(dx - x, dz - z);
                  if (d < nearest[index]) {
                     nearest[index] = d;
                     trailHeight[index] = ramp(t);
                  }
               }
            }
         }
      }

      for (int x = -100; x <= 100; x++) {
         for (int z = -100; z <= 100; z++) {
            int index = index(x, z);
            double r = Math.hypot(x, z);
            int h = 0;
            if (r <= 38.0) {
               h = 94;
            } else {
               double angle = Math.atan2(z, x) - (Math.PI / 2);
               if (angle < 0.0) {
                  angle += Math.PI * 2;
               }

               for (int turn = 0; turn < 3; turn++) {
                  double t = (angle + turn * Math.PI * 2.0) / (Math.PI * 9.0 / 2.0);
                  if (!(t > 1.0)) {
                     double edge = 96.0 - 59.0 * t + 3.25;
                     if (r < edge) {
                        h = Math.max(h, ramp(t));
                     }
                  }
               }

               if (h > 2 && nearest[index] > 5.0) {
                  h = Math.max(0, h + (int)Math.round(Math.sin(x * 0.52 + z * 0.17) * Math.sin(z * 0.34) * 1.4));
               }
            }

            if (nearest[index] <= 3.4) {
               h = trailHeight[index];
               TRAIL[index] = true;
            }

            if (r <= 38.0) {
               h = 94;
            }

            HEIGHTS[index] = Math.max(0, Math.min(94, h));
         }
      }
   }
}
