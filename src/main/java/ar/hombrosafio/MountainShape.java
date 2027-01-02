package ar.hombrosafio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class MountainShape {
   public static final int RADIUS = 145;
   public static final int HEIGHT = 175;
   public static final int SUMMIT = 82;
   public static final int WIDTH = 291;
   public static final int TRAIL_START = 142;
   public static final int TRAIL_TAPER = 60;
   public static final int CLEARING_HEIGHT = 162;
   private static final int[] HEIGHTS = new int[84681];
   private static final boolean[] TRAIL = new boolean[84681];
   private static final List<MountainShape.TreePosition> TREES;

   private MountainShape() {
   }

   private static double clamp(double n) {
      return Math.max(0.0, Math.min(1.0, n));
   }

   private static int ramp(double t) {
      return Math.min(162, (int)Math.round(t * 162.0));
   }

   private static int index(int x, int z) {
      return (z + 145) * 291 + x + 145;
   }

   private static double summitEdge(double a) {
      return 86.5 + 8.0 * Math.cos(a - 0.8) + 4.5 * Math.sin(2.0 * a + 0.4) + 3.0 * Math.sin(5.0 * a + 0.5) + 1.6 * Math.sin(9.0 * a + 1.3);
   }

   public static int height(int x, int z) {
      return HEIGHTS[index(x, z)];
   }

   public static boolean trail(int x, int z) {
      return TRAIL[index(x, z)];
   }

   public static boolean rock(int x, int z) {
      return Math.hypot(x, z) > summitEdge(Math.atan2(z, x)) && height(x, z) > 3 && !trail(x, z);
   }

   public static List<MountainShape.TreePosition> trees() {
      return TREES;
   }

   private static List<MountainShape.TreePosition> makeTrees() {
      Random random = new Random(20260929L);
      ArrayList<MountainShape.TreePosition> trees = new ArrayList();

      for (int attempt = 0; attempt < 6000 && trees.size() < 55; attempt++) {
         double a = random.nextDouble() * Math.PI * 2.0;
         double r = summitEdge(a) - 12.0 + random.nextDouble() * 10.0;
         int x = (int)Math.round(Math.cos(a) * r);
         int z = (int)Math.round(Math.sin(a) * r);
         if (!(Math.hypot(x, z) < 55.0) && (x >= -50 || Math.abs(z) >= 26) && !trees.stream().anyMatch(p -> Math.hypot(p.x - x, p.z - z) < 8.0)) {
            boolean byTrail = false;

            for (int dx = -2; dx <= 2 && !byTrail; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  if (trail(x + dx, z + dz)) {
                     byTrail = true;
                     break;
                  }
               }
            }

            if (!byTrail) {
               trees.add(new MountainShape.TreePosition(x, z));
            }
         }
      }

      return List.copyOf(trees);
   }

   static {
      double[] nearest = new double[HEIGHTS.length];
      Arrays.fill(nearest, Double.POSITIVE_INFINITY);
      int[] trailHeight = new int[HEIGHTS.length];
      int trailSteps = 4400;

      for (int i = 0; i <= trailSteps + 800; i++) {
         double t = Math.min(1.0, (double)i / trailSteps);
         double a = (Math.PI / 2) + t * Math.PI * 4.5;
         double r = 142.0 - 60.0 * t - (i > trailSteps ? (i - trailSteps) * 0.06 : 0.0);
         double x = Math.cos(a) * r;
         double z = Math.sin(a) * r;

         for (int dx = (int)Math.floor(x) - 3; dx <= (int)Math.ceil(x) + 3; dx++) {
            for (int dz = (int)Math.floor(z) - 3; dz <= (int)Math.ceil(z) + 3; dz++) {
               if (Math.abs(dx) <= 145 && Math.abs(dz) <= 145) {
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

      for (int x = -145; x <= 145; x++) {
         for (int z = -145; z <= 145; z++) {
            int index = index(x, z);
            double r = Math.hypot(x, z);
            double angle = Math.atan2(z, x);
            double edge = summitEdge(angle);
            double spurs = 9.0 * Math.cos(3.0 * angle - 0.5) + 6.0 * Math.sin(5.0 * angle + 1.2) + 3.5 * Math.cos(7.0 * angle - 1.0);
            double n1 = 5.0 * Math.sin(x * 0.055 + z * 0.038) * Math.cos(z * 0.048 - x * 0.032);
            double n2 = 3.2 * Math.sin(x * 0.12 - z * 0.095 + 0.8) * Math.sin(z * 0.11 + x * 0.065);
            double n3 = 1.6 * Math.sin(x * 0.28 + z * 0.22) + 1.0 * Math.cos(x * 0.42 - z * 0.35);
            double totalWarp = spurs + n1 + n2 + n3;
            double rise = clamp((r - 48.0) / (edge - 48.0));
            double peakZone = clamp((r - 48.0) / 10.0);
            double mainPeak = 6.5 * Math.exp(-((x - 55.0) * (x - 55.0) + (z + 40.0) * (z + 40.0)) / 392.0) * peakZone;
            double subPeak = 4.2 * Math.exp(-((x + 50.0) * (x + 50.0) + (z - 38.0) * (z - 38.0)) / 242.0) * peakZone;
            double rimDetail = (2.5 * Math.sin(angle * 4.0 + 0.7) + 1.6 * Math.cos(angle * 6.0 - 0.4)) * peakZone;
            int h;
            if (r <= edge) {
               h = 162 + (int)Math.round(rise * (3.5 + rimDetail) + mainPeak + subPeak);
            } else {
               double normDist = clamp((145.0 - r + totalWarp * 0.65) / (145.0 - edge));
               double profile = Math.pow(normDist, 1.25);
               double terrace = 2.0 * Math.sin(profile * Math.PI * 5.0);
               double baseFade = clamp((145.0 - r) / 6.0);
               double slopeH = (162.0 * profile + terrace + (n1 + n2) * 0.45) * baseFade;
               h = (int)Math.round(slopeH);
            }

            if (nearest[index] <= 2.15) {
               h = trailHeight[index];
               TRAIL[index] = true;
            }

            HEIGHTS[index] = Math.max(0, Math.min(175, h));
         }
      }

      TREES = makeTrees();
   }

   public record TreePosition(int x, int z) {
   }
}
