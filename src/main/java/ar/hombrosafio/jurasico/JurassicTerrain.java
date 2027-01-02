package ar.hombrosafio.jurasico;

import java.util.ArrayList;
import java.util.List;

public final class JurassicTerrain {
   public static final int SEA_LEVEL = 66;
   public static final int CAVE_CELL = 224;

   private JurassicTerrain() {
   }

   public static long hash(long seed, int x, int z) {
      long n = seed ^ x * 341873128712L ^ z * 132897987541L;
      n = (n ^ n >>> 30) * -4658895280553007687L;
      n = (n ^ n >>> 27) * -7723592293110705685L;
      return n ^ n >>> 31;
   }

   public static double unit(long h) {
      return (h >>> 11) * 1.110223E-16F;
   }

   public static double noise(long seed, double x, double z, int cell) {
      int ix = (int)Math.floor(x / cell);
      int iz = (int)Math.floor(z / cell);
      double fx = smooth(x / cell - ix);
      double fz = smooth(z / cell - iz);
      double a = unit(hash(seed, ix, iz));
      double b = unit(hash(seed, ix + 1, iz));
      double c = unit(hash(seed, ix, iz + 1));
      double d = unit(hash(seed, ix + 1, iz + 1));
      return lerp(lerp(a, b, fx), lerp(c, d, fx), fz);
   }

   public static int arenaX(long seed) {
      return 320 + (int)(unit(hash(seed, 41, 73)) * 1100.0);
   }

   public static int arenaZ(long seed) {
      return -320 - (int)(unit(hash(seed, 91, 17)) * 1100.0);
   }

   public static double arenaDistance(long seed, double x, double z) {
      return Math.hypot(x - arenaX(seed), z - arenaZ(seed));
   }

   public static boolean protectedArea(long seed, double x, double z) {
      return Math.hypot(x, z) < 48.0 || arenaDistance(seed, x, z) < 98.0;
   }

   private static double clamp(double n) {
      return Math.max(0.0, Math.min(1.0, n));
   }

   private static double smooth(double t) {
      t = clamp(t);
      return t * t * (3.0 - 2.0 * t);
   }

   private static double band(double a, double b, double n) {
      return smooth((n - a) / (b - a));
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   public static JurassicTerrain.Column column(long seed, int x, int z) {
      double moisture = noise(seed + 1701L, x, z, 420);
      double relief = noise(seed + 1703L, x, z, 360);
      double canopy = noise(seed + 1709L, x, z, 240);
      double resin = noise(seed + 1721L, x, z, 300);
      double highland = band(0.52, 0.77, relief);
      double wet = band(0.58, 0.78, moisture) * (1.0 - highland);
      JurassicTerrain.Region region = relief > 0.65
         ? JurassicTerrain.Region.ROCKY_HIGHLAND
         : (
            moisture > 0.63
               ? JurassicTerrain.Region.WETLAND
               : (
                  resin > 0.57
                     ? JurassicTerrain.Region.AMBER_GROVE
                     : (canopy < 0.4 ? JurassicTerrain.Region.FERN_CLEARING : JurassicTerrain.Region.DENSE_FOREST)
               )
         );
      double ridge = 1.0 - Math.abs(noise(seed + 1733L, x, z, 100) * 2.0 - 1.0);
      double height = 75.0 + noise(seed, x, z, 210) * 30.0 + noise(seed + 7L, x, z, 52) * 14.0;
      height += highland * (18.0 + ridge * 32.0);
      height = lerp(height, 62.0 + noise(seed + 1741L, x, z, 48) * 9.0, wet);
      double terrace = Math.floor(height / 8.0) * 8.0 + band(0.65, 1.0, height % 8.0 / 8.0) * 8.0;
      height = lerp(height, terrace, highland * 0.85);
      double wx = x + (noise(seed + 1801L, x, z, 150) - 0.5) * 100.0;
      double wz = z + (noise(seed + 1807L, x, z, 150) - 0.5) * 100.0;
      double riverDistance = Math.abs(noise(seed + 1811L, wx, wz, 180) - 0.5);
      double river = 1.0 - band(0.018, 0.07, riverDistance);
      int riverLevel = 66 + Math.min(3, (int)(noise(seed + 1823L, x, z, 400) * 4.0)) * 5;
      height = lerp(height, riverLevel + 3, river * 0.65);
      height = lerp(height, riverLevel - 4 + noise(seed + 1829L, x, z, 18) * 2.0, band(0.45, 0.9, river));
      double fault = Math.abs(noise(seed + 1831L, wx, wz, 85) - 0.5);
      height -= 17.0 * (1.0 - band(0.014, 0.06, fault)) * highland * (1.0 - river);
      height += (noise(seed + 1847L, x, z, 13) - 0.5) * (1.0 + highland * 4.0);
      double boss = arenaDistance(seed, x, z);
      double origin = Math.hypot(x, z);
      height = lerp(height, 82.0, 1.0 - band(70.0, 100.0, boss));
      height = lerp(height, 54.0, 1.0 - band(24.0, 48.0, origin));
      int floor = (int)Math.max(50.0, Math.min(172.0, height));
      int water = river > 0.5 ? riverLevel : 66;
      if (boss < 98.0) {
         water = 0;
      }

      if (origin < 24.0) {
         water = 66;
      }

      boolean safe = protectedArea(seed, x, z);
      int roof = 278 + (int)(noise(seed + 123L, x, z, 130) * 25.0) + (int)(noise(seed + 125L, x, z, 36) * 7.0);
      double forest = 0.25 + canopy * 0.65;
      if (region == JurassicTerrain.Region.FERN_CLEARING) {
         forest *= 0.24;
      }

      if (region == JurassicTerrain.Region.WETLAND) {
         forest *= 0.55;
      }

      if (region == JurassicTerrain.Region.ROCKY_HIGHLAND) {
         forest *= 0.45;
      }

      if (region == JurassicTerrain.Region.AMBER_GROVE) {
         forest = Math.min(0.94, forest + 0.2);
      }

      double grass = region == JurassicTerrain.Region.FERN_CLEARING ? 0.36 : (region == JurassicTerrain.Region.WETLAND ? 0.22 : 0.16);
      double rock = highland * (0.5 + noise(seed + 1853L, x, z, 23) * 0.5);
      JurassicTerrain.Pillar pillar = null;
      if (!safe) {
         int cx = Math.floorDiv(x, 192);
         int cz = Math.floorDiv(z, 192);
         long h = hash(seed + 450L, cx, cz);
         if (unit(hash(h, 3, 8)) > 0.22) {
            int px = cx * 192 + 42 + (int)(unit(h) * 108.0);
            int pz = cz * 192 + 42 + (int)(unit(hash(h, 1, 2)) * 108.0);
            double dx = x - px;
            double dz = z - pz;
            double radius = 10.0 + unit(hash(h, 2, 3)) * 9.0;
            if (dx * dx + dz * dz < (radius + 4.0) * (radius + 4.0)) {
               pillar = new JurassicTerrain.Pillar(dx, dz, radius, unit(hash(h, 4, 1)) * 6.28, floor, roof);
            }
         }
      }

      int pendant = 0;
      if (!safe) {
         int cx = Math.floorDiv(x, 36);
         int cz = Math.floorDiv(z, 36);
         long h = hash(seed + 1901L, cx, cz);
         double px = cx * 36 + 9 + unit(h) * 18.0;
         double pz = cz * 36 + 9 + unit(hash(h, 2, 5)) * 18.0;
         double radius = 3.0 + unit(hash(h, 3, 5)) * 5.0;
         double d = Math.hypot(x - px, z - pz);
         if (d < radius && unit(hash(h, 7, 1)) > 0.38) {
            pendant = (int)((9.0 + unit(hash(h, 5, 1)) * 22.0) * (1.0 - d / radius));
         }
      }

      return new JurassicTerrain.Column(floor, roof, water, region, forest, grass, rock, river, safe, pillar, pendant);
   }

   public static int floor(long seed, int x, int z) {
      return column(seed, x, z).floor();
   }

   public static boolean soilPatch(long seed, int x, int z) {
      if (arenaDistance(seed, x, z) < 10.0) {
         return false;
      }

      double p = noise(seed + 991L, x, z, 30) * 0.54 + noise(seed + 993L, x, z, 12) * 0.3 + noise(seed + 997L, x, z, 5) * 0.16;
      return p + (noise(seed + 1003L, x, z, 96) - 0.5) * 0.14 > 0.555;
   }

   public static JurassicTerrain.Ore ore(long seed, int x, int y, int z, JurassicTerrain.Column column) {
      int depth = column.floor() - y;
      if (depth < 5) {
         return JurassicTerrain.Ore.NONE;
      } else {
         int cx = Math.floorDiv(x, 8);
         int cy = Math.floorDiv(y, 8);
         int cz = Math.floorDiv(z, 8);
         long h = hash(seed + cy * 131L, cx, cz);
         double chance = unit(h);
         double px = cx * 8 + 3 + unit(hash(h, 1, 1)) * 2.0;
         double py = cy * 8 + 3 + unit(hash(h, 2, 1)) * 2.0;
         double pz = cz * 8 + 3 + unit(hash(h, 3, 1)) * 2.0;
         double dx = x - px;
         double dy = y - py;
         double dz = z - pz;
         if (dx * dx + dy * dy + dz * dz > 5.8) {
            return JurassicTerrain.Ore.NONE;
         } else if (depth >= 22 && chance < 0.035) {
            return JurassicTerrain.Ore.CRYSTAL;
         } else if (depth < 46 && chance > (column.region() == JurassicTerrain.Region.AMBER_GROVE ? 0.9175 : 0.9625)) {
            return JurassicTerrain.Ore.AMBER;
         } else {
            return chance > 0.42 && chance < 0.51 ? JurassicTerrain.Ore.FOSSIL : JurassicTerrain.Ore.NONE;
         }
      }
   }

   public static JurassicTerrain.Point node(long seed, int cx, int cz) {
      long h = hash(seed + 2501L, cx, cz);
      return new JurassicTerrain.Point(cx * 224 + 42 + unit(h) * 140.0, 22.0 + unit(hash(h, 2, 9)) * 18.0, cz * 224 + 42 + unit(hash(h, 3, 9)) * 140.0);
   }

   public static JurassicTerrain.Point entrance(long seed, int cx, int cz) {
      JurassicTerrain.Point p = node(seed, cx, cz);
      long h = hash(seed + 2513L, cx, cz);
      double angle = unit(h) * Math.PI * 2.0;
      double distance = 118.0 + unit(hash(h, 5, 9)) * 24.0;
      JurassicTerrain.Point fallback = null;

      for (int attempt = 0; attempt < 12; attempt++) {
         double a = angle + attempt * (float) (Math.PI / 6);
         int x = (int)Math.round(p.x() + Math.cos(a) * distance);
         int z = (int)Math.round(p.z() + Math.sin(a) * distance);
         JurassicTerrain.Column c = column(seed, x, z);
         JurassicTerrain.Point entry = new JurassicTerrain.Point(x, c.floor() + 2, z);
         if (fallback == null) {
            fallback = entry;
         }

         if (c.floor() > c.water() + 2 && !c.protectedArea() && (c.pillar() == null || !c.pillar().solid(c.floor() + 1))) {
            return entry;
         }
      }

      return fallback;
   }

   public static List<JurassicTerrain.Landmark> landmarks(long seed, int minX, int minZ, int maxX, int maxZ) {
      List<JurassicTerrain.Landmark> result = new ArrayList();

      for (int cx = Math.floorDiv(minX - 20, 128); cx <= Math.floorDiv(maxX + 20, 128); cx++) {
         for (int cz = Math.floorDiv(minZ - 20, 128); cz <= Math.floorDiv(maxZ + 20, 128); cz++) {
            long h = hash(seed + 3301L, cx, cz);
            if (!(unit(h) > 0.52)) {
               int x = cx * 128 + 24 + (int)(unit(hash(h, 1, 8)) * 80.0);
               int z = cz * 128 + 24 + (int)(unit(hash(h, 2, 8)) * 80.0);
               if (x + 20 >= minX
                  && x - 20 <= maxX
                  && z + 20 >= minZ
                  && z - 20 <= maxZ
                  && !(Math.hypot(x, z) < 72.0)
                  && !(arenaDistance(seed, x, z) < 122.0)
                  && !JurassicZiggurat.near(seed, x, z, 80)) {
                  JurassicTerrain.Column c = column(seed, x, z);
                  if (c.floor() > c.water() + 1 && c.pillar() == null) {
                     int roll = Math.floorMod(h, 12);
                     JurassicTerrain.LandmarkKind kind = roll < 5
                        ? JurassicTerrain.LandmarkKind.FALLEN_LOG
                        : (
                           roll < 7
                              ? JurassicTerrain.LandmarkKind.FOSSIL
                              : (
                                 roll < 9
                                    ? JurassicTerrain.LandmarkKind.NEST
                                    : (roll == 9 ? JurassicTerrain.LandmarkKind.MINING_CAMP : JurassicTerrain.LandmarkKind.ARCH)
                              )
                        );
                     if (kind != JurassicTerrain.LandmarkKind.ARCH || c.region() == JurassicTerrain.Region.ROCKY_HIGHLAND) {
                        int low = c.floor();
                        int high = low;

                        for (int dx : new int[]{-7, 7}) {
                           for (int dz : new int[]{-7, 7}) {
                              int f = floor(seed, x + dx, z + dz);
                              low = Math.min(low, f);
                              high = Math.max(high, f);
                           }
                        }

                        if (high - low <= (kind == JurassicTerrain.LandmarkKind.FALLEN_LOG ? 8 : 4)) {
                           JurassicTerrain.Caves caves = new JurassicTerrain.Caves(seed, x - 8, z - 8, x + 8, z + 8);
                           boolean hollow = false;

                           for (int dx = -6; dx <= 6; dx += 6) {
                              for (int dz = -6; dz <= 6; dz += 6) {
                                 hollow |= open(caves.openings(x + dx, z + dz), floor(seed, x + dx, z + dz));
                              }
                           }

                           if (!hollow) {
                              int y = kind != JurassicTerrain.LandmarkKind.MINING_CAMP
                                    && kind != JurassicTerrain.LandmarkKind.NEST
                                    && kind != JurassicTerrain.LandmarkKind.ARCH
                                 ? c.floor()
                                 : high;
                              result.add(new JurassicTerrain.Landmark(h, x, z, y, kind, Math.floorMod(hash(h, 3, 8), 4)));
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return result;
   }

   public static boolean treeClearing(long seed, int x, int z) {
      int cx = Math.floorDiv(x, 128);
      int cz = Math.floorDiv(z, 128);
      long h = hash(seed + 3301L, cx, cz);
      if (unit(h) > 0.52) {
         return false;
      }

      int px = cx * 128 + 24 + (int)(unit(hash(h, 1, 8)) * 80.0);
      int pz = cz * 128 + 24 + (int)(unit(hash(h, 2, 8)) * 80.0);
      return Math.hypot(x - px, z - pz) < 15.0;
   }

   public static boolean open(List<JurassicTerrain.Opening> openings, int y) {
      for (JurassicTerrain.Opening o : openings) {
         if (o.contains(y)) {
            return true;
         }
      }

      return false;
   }

   public static JurassicTerrain.CaveKind kind(List<JurassicTerrain.Opening> openings, int y) {
      for (JurassicTerrain.Opening o : openings) {
         if (o.contains(y)) {
            return o.kind();
         }
      }

      return JurassicTerrain.CaveKind.ROOTS;
   }

   public enum CaveKind {
      ROOTS,
      CRYSTAL,
      FOSSIL;
   }

   public static final class Caves {
      private final long seed;
      private final List<JurassicTerrain.Shape> shapes = new ArrayList();
      private final int minX;
      private final int minZ;
      private final int maxX;
      private final int maxZ;

      public Caves(long seed, int minX, int minZ, int maxX, int maxZ) {
         this.seed = seed;
         this.minX = minX;
         this.minZ = minZ;
         this.maxX = maxX;
         this.maxZ = maxZ;

         for (int cx = Math.floorDiv(minX - 360, 224); cx <= Math.floorDiv(maxX + 360, 224); cx++) {
            for (int cz = Math.floorDiv(minZ - 360, 224); cz <= Math.floorDiv(maxZ + 360, 224); cz++) {
               this.build(cx, cz);
            }
         }
      }

      private void add(JurassicTerrain.Point a, JurassicTerrain.Point b, double radius, double vertical, JurassicTerrain.CaveKind kind) {
         JurassicTerrain.Shape s = new JurassicTerrain.Shape(a, b, radius, vertical, kind);
         if (s.intersects(this.minX, this.minZ, this.maxX, this.maxZ)) {
            this.shapes.add(s);
         }
      }

      private void path(JurassicTerrain.Point a, JurassicTerrain.Point b, long h, double radius, JurassicTerrain.CaveKind kind) {
         double dx = b.x() - a.x();
         double dz = b.z() - a.z();
         double length = Math.hypot(dx, dz);
         JurassicTerrain.Point previous = a;

         for (int n = 1; n <= 5; n++) {
            double t = n / 5.0;
            double envelope = Math.sin(t * Math.PI);
            double bend = (JurassicTerrain.unit(JurassicTerrain.hash(h, n, 4)) - 0.5) * Math.min(66.0, length * 0.45) * envelope;
            JurassicTerrain.Point next = n == 5
               ? b
               : new JurassicTerrain.Point(
                  JurassicTerrain.lerp(a.x(), b.x(), t) - dz / length * bend,
                  JurassicTerrain.lerp(a.y(), b.y(), t) + (JurassicTerrain.unit(JurassicTerrain.hash(h, n, 5)) - 0.5) * 6.0 * envelope,
                  JurassicTerrain.lerp(a.z(), b.z(), t) + dx / length * bend
               );
            this.add(previous, next, radius, radius * 0.88, kind);
            previous = next;
         }
      }

      private void build(int cx, int cz) {
         JurassicTerrain.Point p = JurassicTerrain.node(this.seed, cx, cz);
         long h = JurassicTerrain.hash(this.seed + 2609L, cx, cz);
         JurassicTerrain.CaveKind kind = JurassicTerrain.CaveKind.values()[Math.floorMod(h, 3)];
         this.add(p, p, 11.0 + JurassicTerrain.unit(h) * 7.0, 6.0 + JurassicTerrain.unit(JurassicTerrain.hash(h, 1, 1)) * 4.0, kind);
         this.path(
            p,
            JurassicTerrain.node(this.seed, cx + 1, cz),
            JurassicTerrain.hash(h, 2, 3),
            3.5 + JurassicTerrain.unit(JurassicTerrain.hash(h, 4, 5)) * 1.6,
            kind
         );
         if (JurassicTerrain.unit(JurassicTerrain.hash(h, 3, 7)) > 0.22) {
            this.path(
               p,
               JurassicTerrain.node(this.seed, cx, cz + 1),
               JurassicTerrain.hash(h, 3, 3),
               3.5 + JurassicTerrain.unit(JurassicTerrain.hash(h, 5, 5)) * 1.6,
               kind
            );
         }

         if (JurassicTerrain.unit(JurassicTerrain.hash(h, 3, 8)) > 0.67) {
            this.path(p, JurassicTerrain.node(this.seed, cx + 1, cz + 1), JurassicTerrain.hash(h, 3, 9), 3.8, kind);
         }

         JurassicTerrain.Point side = new JurassicTerrain.Point(p.x() - 23.0, p.y() + 7.0, p.z() + 23.0);
         this.path(p, side, JurassicTerrain.hash(h, 6, 3), 3.8, kind);
         this.add(side, side, 8.0, 5.5, kind);
         JurassicTerrain.Point entry = JurassicTerrain.entrance(this.seed, cx, cz);
         JurassicTerrain.Point landing = new JurassicTerrain.Point(
            JurassicTerrain.lerp(p.x(), entry.x(), 0.64), JurassicTerrain.lerp(p.y(), entry.y(), 0.58), JurassicTerrain.lerp(p.z(), entry.z(), 0.64)
         );
         this.path(p, landing, JurassicTerrain.hash(h, 7, 3), 4.4, JurassicTerrain.CaveKind.ROOTS);
         this.path(landing, entry, JurassicTerrain.hash(h, 8, 3), 5.2, JurassicTerrain.CaveKind.ROOTS);
         this.add(landing, landing, 8.0, 5.0, JurassicTerrain.CaveKind.ROOTS);
         this.add(entry, entry, 6.0, 4.5, JurassicTerrain.CaveKind.ROOTS);
      }

      public List<JurassicTerrain.Opening> openings(int x, int z) {
         if (JurassicTerrain.protectedArea(this.seed, x, z)) {
            return List.of();
         }

         List<JurassicTerrain.Opening> result = new ArrayList();

         for (JurassicTerrain.Shape shape : this.shapes) {
            JurassicTerrain.Opening o = shape.opening(x, z);
            if (o != null) {
               result.add(o);
            }
         }

         return result;
      }

      public int shapeCount() {
         return this.shapes.size();
      }
   }

   public record Column(
      int floor,
      int roof,
      int water,
      JurassicTerrain.Region region,
      double forest,
      double grass,
      double rock,
      double river,
      boolean protectedArea,
      JurassicTerrain.Pillar pillar,
      int pendant
   ) {
   }

   public record Landmark(long key, int x, int z, int y, JurassicTerrain.LandmarkKind kind, int rotation) {
   }

   public enum LandmarkKind {
      FALLEN_LOG,
      FOSSIL,
      NEST,
      MINING_CAMP,
      ARCH;
   }

   public record Opening(double low, double high, JurassicTerrain.CaveKind kind) {
      public boolean contains(int y) {
         return y > this.low && y < this.high;
      }
   }

   public enum Ore {
      NONE,
      AMBER,
      CRYSTAL,
      FOSSIL;
   }

   public record Pillar(double dx, double dz, double radius, double phase, int floor, int roof) {
      public boolean solid(int y) {
         if (y >= this.floor - 3 && y < this.roof) {
            double t = JurassicTerrain.clamp((double)(y - this.floor) / (this.roof - this.floor));
            double bend = Math.sin(t * Math.PI) * 3.0;
            double x = this.dx - bend * Math.cos(this.phase);
            double z = this.dz - bend * Math.sin(this.phase);
            double width = this.radius * (0.66 + 0.34 * Math.pow(Math.abs(2.0 * t - 1.0), 3.0)) + Math.sin(t * 17.0 + this.phase) * 0.8;
            return x * x + z * z < width * width;
         } else {
            return false;
         }
      }
   }

   public record Point(double x, double y, double z) {
   }

   public enum Region {
      DENSE_FOREST,
      FERN_CLEARING,
      AMBER_GROVE,
      WETLAND,
      ROCKY_HIGHLAND;
   }

   private record Shape(JurassicTerrain.Point a, JurassicTerrain.Point b, double radius, double vertical, JurassicTerrain.CaveKind kind) {
      boolean intersects(int minX, int minZ, int maxX, int maxZ) {
         return Math.min(this.a.x(), this.b.x()) - this.radius <= maxX
            && Math.max(this.a.x(), this.b.x()) + this.radius >= minX
            && Math.min(this.a.z(), this.b.z()) - this.radius <= maxZ
            && Math.max(this.a.z(), this.b.z()) + this.radius >= minZ;
      }

      JurassicTerrain.Opening opening(int x, int z) {
         double vx = this.b.x() - this.a.x();
         double vz = this.b.z() - this.a.z();
         double len = vx * vx + vz * vz;
         double t = len == 0.0 ? 0.0 : JurassicTerrain.clamp(((x - this.a.x()) * vx + (z - this.a.z()) * vz) / len);
         double dx = x - JurassicTerrain.lerp(this.a.x(), this.b.x(), t);
         double dz = z - JurassicTerrain.lerp(this.a.z(), this.b.z(), t);
         double distance = (dx * dx + dz * dz) / (this.radius * this.radius);
         if (distance >= 1.0) {
            return null;
         }

         double y = JurassicTerrain.lerp(this.a.y(), this.b.y(), t);
         double span = this.vertical * Math.sqrt(1.0 - distance);
         return new JurassicTerrain.Opening(Math.max(4.0, y - span), y + span, this.kind);
      }
   }
}
