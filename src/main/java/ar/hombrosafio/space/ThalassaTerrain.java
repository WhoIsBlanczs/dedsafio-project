package ar.hombrosafio.space;

import ar.hombrosafio.jurasico.JurassicTerrain;

public final class ThalassaTerrain {
   public static final int SEA = 96;
   public static final int DEPTH = 200;
   public static final int LAGOON = 58;
   public static final int ATOLL_IN = 66;
   public static final int ATOLL_OUT = 96;
   public static final int RUIN_CELL = 176;
   public static final int RUIN_HALF = 6;

   public static double land(long seed, int x, int z) {
      double broad = JurassicTerrain.noise(seed + 7101L, x, z, 230);
      double mid = JurassicTerrain.noise(seed + 7102L, x, z, 72);
      double small = JurassicTerrain.noise(seed + 7103L, x, z, 23);
      double n = broad * 0.5 + mid * 0.35 + small * 0.15;
      double d = Math.hypot(x, z);
      if (d < 58.0) {
         n = Math.min(n, 0.5);
      } else if (d < 66.0) {
         n = Math.min(n, 0.5 + 0.24 * (d - 58.0) / 8.0);
      } else if (d < 96.0) {
         double ring = 1.0 - Math.abs(d - 81.0) / 15.0;
         n = Math.max(n, 0.7 + 0.12 * ring + (small - 0.5) * 0.1);
      }

      return n;
   }

   public static ThalassaTerrain.Column column(long seed, int x, int z) {
      double n = land(seed, x, z);
      double deep = JurassicTerrain.noise(seed + 7111L, x, z, 140) * 0.7 + JurassicTerrain.noise(seed + 7112L, x, z, 41) * 0.3;
      int floor = (int)Math.round(62.0 - deep * 44.0);
      if (JurassicTerrain.noise(seed + 7113L, x, z, 310) > 0.78) {
         floor -= (int)((JurassicTerrain.noise(seed + 7113L, x, z, 310) - 0.78) / 0.22 * 30.0);
      }

      double shelf = smooth((n - 0.52) / 0.2);
      floor = (int)Math.round(floor + (93 - floor) * shelf);
      if (Math.hypot(x, z) < 58.0) {
         floor = Math.min(floor, 84);
      }

      boolean island = n > 0.72;
      if (island) {
         double h = smooth((n - 0.72) / 0.16);
         floor = 97 + (int)Math.round(h * h * 15.0 + JurassicTerrain.noise(seed + 7114L, x, z, 9) * 2.0 * h);
      }

      return new ThalassaTerrain.Column(Math.max(6, floor), island, shelf);
   }

   public static int surface(long seed, int x, int z) {
      return column(seed, x, z).floor();
   }

   private static double smooth(double v) {
      double t = Math.max(0.0, Math.min(1.0, v));
      return t * t * (3.0 - 2.0 * t);
   }

   public static ThalassaTerrain.Palm palm(long seed, int gx, int gz) {
      long h = JurassicTerrain.hash(seed + 7201L, gx, gz);
      if (JurassicTerrain.unit(h) > 0.34) {
         return null;
      }

      int x = gx * 9 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 1, 1)) * 7.0);
      int z = gz * 9 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 2, 2)) * 7.0);
      ThalassaTerrain.Column c = column(seed, x, z);
      return c.island() && c.floor() >= 98 ? new ThalassaTerrain.Palm(x, c.floor(), z, h) : null;
   }

   public static ThalassaTerrain.Ruin ruin(long seed, int cx, int cz) {
      long h = JurassicTerrain.hash(seed + 7401L, cx, cz);
      if (JurassicTerrain.unit(h) > 0.55) {
         return null;
      }

      int x = cx * 176 + 24 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 1, 1)) * 128.0);
      int z = cz * 176 + 24 + (int)(JurassicTerrain.unit(JurassicTerrain.hash(h, 2, 2)) * 128.0);
      if (Math.hypot(x, z) < 150.0) {
         return null;
      }

      ThalassaTerrain.Column c = column(seed, x, z);
      return !c.island() && c.floor() <= 82 && c.floor() >= 36 ? new ThalassaTerrain.Ruin(x, c.floor(), z, h) : null;
   }

   public static boolean aquamarine(long seed, int x, int y, int z, ThalassaTerrain.Column c) {
      return !c.island() && c.floor() < 60 && y < c.floor() && y >= c.floor() - 4 && Math.floorMod(JurassicTerrain.hash(seed + 7501L + y * 13, x, z), 46) == 0;
   }

   private ThalassaTerrain() {
   }

   public record Column(int floor, boolean island, double shore) {
   }

   public record Palm(int x, int y, int z, long key) {
   }

   public record Ruin(int x, int floor, int z, long key) {
   }
}
