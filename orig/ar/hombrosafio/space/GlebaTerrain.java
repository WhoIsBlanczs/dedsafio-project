package ar.hombrosafio.space;

import ar.hombrosafio.jurasico.JurassicTerrain;

public final class GlebaTerrain {
   public static final int SEA = 42;
   public static final int DEPTH = 320;
   public static final int CELL = 144;

   public static GlebaTerrain.Tree tree(long seed, int gx, int gz) {
      long h = JurassicTerrain.hash(seed + 201L, gx, gz);
      int x = gx * 24 + 3 + (int)(JurassicTerrain.unit(h) * 18.0);
      int z = gz * 24 + 3 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 1, 2)) * 18.0);
      int y = surface(seed, x, z);
      if (y < 47 || Math.abs(x) < 11 && Math.abs(z) < 11 || JurassicTerrain.unit(JurassicTerrain.hash(h, 2, 2)) > 0.58) {
         return null;
      } else {
         return Math.abs(surface(seed, x + 4, z) - y) <= 4
               && Math.abs(surface(seed, x - 4, z) - y) <= 4
               && Math.abs(surface(seed, x, z + 4) - y) <= 4
               && Math.abs(surface(seed, x, z - 4) - y) <= 4
            ? new GlebaTerrain.Tree(h, x, y, z, JurassicTerrain.unit(JurassicTerrain.hash(h, 3, 2)) >= 0.64)
            : null;
      }
   }

   public static GlebaTerrain.Column column(long seed, int x, int z) {
      double wx = x + (JurassicTerrain.noise(seed + 1L, x, z, 75) - 0.5) * 42.0 + (JurassicTerrain.noise(seed + 2L, x, z, 23) - 0.5) * 12.0;
      double wz = z + (JurassicTerrain.noise(seed + 3L, x, z, 75) - 0.5) * 42.0 + (JurassicTerrain.noise(seed + 4L, x, z, 23) - 0.5) * 12.0;
      double rough = (JurassicTerrain.noise(seed + 6L, x, z, 25) - 0.5) * 0.24 + (JurassicTerrain.noise(seed + 7L, x, z, 8) - 0.5) * 0.07;
      int bed = 24 + (int)(JurassicTerrain.noise(seed + 10L, x, z, 80) * 8.0);
      int floor = bed;
      int islandBottom = 0;
      int islandTop = 0;
      double bestEdge = 0.0;
      int gx = Math.floorDiv(x, 144);
      int gz = Math.floorDiv(z, 144);

      for (int cx = gx - 1; cx <= gx + 1; cx++) {
         for (int cz = gz - 1; cz <= gz + 1; cz++) {
            long h = JurassicTerrain.hash(seed + 5041L, cx, cz);
            boolean center = cx == 0 && cz == 0;
            double kind = center ? 0.48 : JurassicTerrain.unit(JurassicTerrain.hash(h, 6, 1));
            if (center || !(JurassicTerrain.unit(JurassicTerrain.hash(h, 7, 1)) < 0.07)) {
               double px = center ? 0.0 : cx * 144 + (JurassicTerrain.unit(h) - 0.5) * 70.0;
               double pz = center ? 0.0 : cz * 144 + (JurassicTerrain.unit(JurassicTerrain.hash(h, 1, 1)) - 0.5) * 70.0;
               double rx = center ? 92.0 : 52.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 2, 1)) * 60.0;
               double rz = center ? 88.0 : 48.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 3, 1)) * 64.0;
               double angle = JurassicTerrain.unit(JurassicTerrain.hash(h, 4, 1)) * Math.PI;
               double dx = wx - px;
               double dz = wz - pz;
               double ax = (dx * Math.cos(angle) + dz * Math.sin(angle)) / rx;
               double az = (-dx * Math.sin(angle) + dz * Math.cos(angle)) / rz;
               double theta = Math.atan2(az, ax);
               double lobes = 1.0
                  + 0.18 * Math.sin(theta * 3.0 + JurassicTerrain.unit(h) * 6.0)
                  + 0.09 * Math.cos(theta * 5.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 8, 1)) * 6.0);
               double distance = Math.sqrt(ax * ax + az * az) / lobes + rough;
               if (!(distance >= 1.05)) {
                  double edge = smooth((1.0 - distance) / (0.16 + JurassicTerrain.unit(JurassicTerrain.hash(h, 9, 1)) * 0.21));
                  double profile = Math.pow(edge, 0.55);
                  double top;
                  if (kind > 0.96) {
                     profile *= smooth((distance - 0.49) / 0.17);
                     top = 58.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 5, 1)) * 28.0;
                     double isletDistance = Math.sqrt(ax * ax * 1.25 + az * az * 1.4);
                     if (JurassicTerrain.unit(JurassicTerrain.hash(h, 12, 1)) > 0.3 && isletDistance < 0.27) {
                        int crown = (int)Math.round(
                           87.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 13, 1)) * 26.0 + (JurassicTerrain.noise(seed + 29L, x, z, 18) - 0.5) * 5.0
                        );
                        int bottom = crown - 17 - (int)((1.0 - isletDistance / 0.27) * 15.0);
                        if (crown > islandTop) {
                           islandTop = crown;
                           islandBottom = bottom;
                        }
                     }
                  } else if (kind > 0.72) {
                     double summit = Math.pow(Math.max(0.0, 1.0 - distance), 0.85);
                     double ridges = 1.0 - Math.abs(JurassicTerrain.noise(seed + 22L, x, z, 39) * 2.0 - 1.0);
                     top = 105.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 5, 1)) * 34.0 + summit * (51.0 + ridges * 39.0);
                     profile = Math.pow(edge, 1.0);
                  } else if (kind < 0.26) {
                     top = 48.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 5, 1)) * 31.0 + (JurassicTerrain.noise(seed + 21L, x, z, 34) - 0.5) * 9.0;
                     profile = Math.pow(edge, 0.8);
                  } else {
                     top = (center ? 120.0 : 90.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 5, 1)) * 68.0)
                        + (JurassicTerrain.noise(seed + 8L, x, z, 43) - 0.5) * 16.0
                        + (JurassicTerrain.noise(seed + 9L, x, z, 95) - 0.5) * 14.0;
                  }

                  int height = (int)Math.round(bed + (top - bed) * profile);
                  if (height > floor) {
                     floor = height;
                     bestEdge = edge;
                  }
               }
            }
         }
      }

      if (islandBottom <= floor + 5) {
         islandBottom = 0;
         islandTop = 0;
      }

      return new GlebaTerrain.Column(floor, Math.max(floor, islandTop) >= 46, bestEdge, islandBottom, islandTop);
   }

   public static int floor(long seed, int x, int z) {
      return column(seed, x, z).floor;
   }

   public static int surface(long seed, int x, int z) {
      return column(seed, x, z).surface();
   }

   public static boolean patch(long seed, int x, int z) {
      return JurassicTerrain.noise(seed + 71L, x, z, 9) > 0.69 || Math.floorMod(JurassicTerrain.hash(seed + 72L, x, z), 79) == 0;
   }

   private static double smooth(double v) {
      v = Math.clamp(v, 0.0, 1.0);
      return v * v * (3.0 - 2.0 * v);
   }

   private GlebaTerrain() {
   }

   public record Column(int floor, boolean plateau, double edge, int islandBottom, int islandTop) {
      public int surface() {
         return Math.max(this.floor, this.islandTop);
      }
   }

   public record Tree(long key, int x, int y, int z, boolean weeping) {
   }
}
