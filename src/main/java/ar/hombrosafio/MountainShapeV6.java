package ar.hombrosafio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class MountainShapeV6 {
   public static final int RADIUS = 100;
   public static final int HEIGHT = 99;
   public static final int SUMMIT = 52;
   public static final int WIDTH = 201;
   public static final int TRAIL_START = 98;
   public static final int TRAIL_TAPER = 46;
   public static final int CLEARING_HEIGHT = 94;
   private static final int[] HEIGHTS = new int[40401];
   private static final boolean[] TRAIL = new boolean[40401];
   private static final List<MountainShapeV6.TreePosition> TREES;

   private MountainShapeV6() {
   }

   private static double clamp(double n) {
      return Math.max(0.0, Math.min(1.0, n));
   }

   private static int ramp(double t) {
      return Math.min(99, (int)Math.round(t * 102.0));
   }

   private static int index(int x, int z) {
      return (z + 100) * 201 + x + 100;
   }

   private static double summitEdge(double a) {
      return 55.0 + 6.0 * Math.cos(a - 0.8) + 3.0 * Math.sin(2.0 * a + 0.4) + 2.0 * Math.sin(5.0 * a + 0.5) + 1.2 * Math.sin(9.0 * a + 1.3);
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

   public static List<MountainShapeV6.TreePosition> trees() {
      return TREES;
   }

   private static List<MountainShapeV6.TreePosition> makeTrees() {
      Random random = new Random(20260929L);
      ArrayList<MountainShapeV6.TreePosition> trees = new ArrayList();

      for (int attempt = 0; attempt < 3000 && trees.size() < 39; attempt++) {
         double a = random.nextDouble() * Math.PI * 2.0;
         double r = summitEdge(a) - 10.0 + random.nextDouble() * 8.0;
         int x = (int)Math.round(Math.cos(a) * r);
         int z = (int)Math.round(Math.sin(a) * r);
         if (!(Math.hypot(x, z) < 35.0) && (x >= -36 || Math.abs(z) >= 18) && !trees.stream().anyMatch(p -> Math.hypot(p.x - x, p.z - z) < 8.0)) {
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
               trees.add(new MountainShapeV6.TreePosition(x, z));
            }
         }
      }

      return List.copyOf(trees);
   }

   static {
      double[] nearest = new double[HEIGHTS.length];
      Arrays.fill(nearest, Double.POSITIVE_INFINITY);
      int[] trailHeight = new int[HEIGHTS.length];

      for (int i = 0; i <= 2600; i++) {
         double t = Math.min(1.0, i / 2500.0);
         double a = (Math.PI / 2) + t * Math.PI * 4.5;
         double r = 98.0 - 46.0 * t - (i > 2500 ? (i - 2500) * 0.05 : 0.0);
         double x = Math.cos(a) * r;
         double z = Math.sin(a) * r;

         for (int dx = (int)Math.floor(x) - 3; dx <= (int)Math.ceil(x) + 3; dx++) {
            for (int dz = (int)Math.floor(z) - 3; dz <= (int)Math.ceil(z) + 3; dz++) {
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
            double angle = Math.atan2(z, x);
            double edge = summitEdge(angle);
            double warp = 2.3 * Math.sin(x * 0.12 + z * 0.04) * Math.cos(z * 0.085)
               + 1.6 * Math.sin(x * 0.047 - z * 0.105)
               + 0.8 * Math.sin(x * 0.31 + z * 0.27)
               + 2.2 * Math.sin(angle * 3.0 + 0.7);
            double rise = clamp((r - 22.0) / (edge - 22.0));
            double peak = 3.0 * Math.exp(-((x - 35) * (x - 35) + (z + 27) * (z + 27)) / 288.0);
            int h = r <= edge ? 94 + (int)Math.round(3.0 * rise + peak) : (int)Math.round(97.0 * clamp((100.0 - r - warp) / (100.0 - edge)));
            if (nearest[index] <= 2.05) {
               h = trailHeight[index];
               TRAIL[index] = true;
            }

            HEIGHTS[index] = Math.max(0, Math.min(99, h));
         }
      }

      TREES = makeTrees();
   }

   public record TreePosition(int x, int z) {
   }
}
