package ar.hombrosafio.limbo;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class LimboOcean {
   public static final int SEA = 35;
   private static final int[][] SHORES = new int[][]{{360, 110}, {480, 365}, {860, -365}, {1220, 250}};
   private final long seed;
   private final ThreadLocal<LimboOcean.Column> last = new ThreadLocal();

   public LimboOcean(long seed) {
      this.seed = seed;
   }

   public int height(int x, int z) {
      LimboOcean.Column old = (LimboOcean.Column)this.last.get();
      if (old != null && old.x == x && old.z == z) {
         return old.height;
      }

      double base = 12.0 + this.noise(x, z, 105, 1) * 5.0 + this.noise(x, z, 28, 2) * 3.0 + this.noise(x, z, 9, 3) * 1.7;
      double height = base;
      int cx = Math.floorDiv(x, 180);
      int cz = Math.floorDiv(z, 180);

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            int gx = cx + dx;
            int gz = cz + dz;
            long h = this.hash(gx, gz, 91);
            if (!(unit(h) > 0.58)) {
               double px = gx * 180.0 + 45.0 + unit(mix(h + 1L)) * 90.0;
               double pz = gz * 180.0 + 45.0 + unit(mix(h + 2L)) * 90.0;
               double rx = 26.0 + unit(mix(h + 3L)) * 32.0;
               double rz = 24.0 + unit(mix(h + 4L)) * 32.0;
               height = Math.max(height, this.mound(x, z, px, pz, rx, rz, 32.0 + unit(mix(h + 5L)) * 45.0, base));
            }
         }
      }

      for (int i = 0; i < SHORES.length; i++) {
         long h = this.hash(i, 0, 271);
         double px = 8192 + SHORES[i][0] + unit(h) * 20.0 - 10.0;
         double pz = -143 + SHORES[i][1] + unit(mix(h + 1L)) * 20.0 - 10.0;
         height = Math.max(
            height, this.mound(x, z, px, pz, 37.0 + unit(mix(h + 2L)) * 10.0, 33.0 + unit(mix(h + 3L)) * 12.0, 52.0 + unit(mix(h + 4L)) * 17.0, base)
         );
      }

      int result = Math.clamp((int)Math.floor(height), 4, 92);
      this.last.set(new LimboOcean.Column(x, z, result));
      return result;
   }

   private double mound(int x, int z, double cx, double cz, double rx, double rz, double rise, double base) {
      if (!(Math.abs(x - cx) > rx + 10.0) && !(Math.abs(z - cz) > rz + 10.0)) {
         double xx = (x - cx + this.noise(x, z, 34, 31) * 6.0) / rx;
         double zz = (z - cz + this.noise(x, z, 31, 32) * 6.0) / rz;
         double t = Math.max(0.0, 1.0 - xx * xx - zz * zz);
         return base + rise * Math.pow(t, 1.35) + this.noise(x, z, 8, 33) * 2.0 * t;
      } else {
         return base;
      }
   }

   private double noise(int x, int z, int scale, int salt) {
      int gx = Math.floorDiv(x, scale);
      int gz = Math.floorDiv(z, scale);
      double tx = (double)Math.floorMod(x, scale) / scale;
      double tz = (double)Math.floorMod(z, scale) / scale;
      tx = tx * tx * (3.0 - 2.0 * tx);
      tz = tz * tz * (3.0 - 2.0 * tz);
      double a = unit(this.hash(gx, gz, salt));
      double b = unit(this.hash(gx + 1, gz, salt));
      double c = unit(this.hash(gx, gz + 1, salt));
      double d = unit(this.hash(gx + 1, gz + 1, salt));
      return ((a + (b - a) * tx) * (1.0 - tz) + (c + (d - c) * tx) * tz) * 2.0 - 1.0;
   }

   private long hash(int x, int z, int salt) {
      return mix(this.seed ^ x * -7046029254386353131L ^ z * -4417276706812531889L ^ salt * 1609587929392839161L);
   }

   private static long mix(long v) {
      v = (v ^ v >>> 30) * -4658895280553007687L;
      v = (v ^ v >>> 27) * -7723592293110705685L;
      return v ^ v >>> 31;
   }

   private static double unit(long h) {
      return (h >>> 11) * 1.110223E-16F;
   }

   public BlockState state(int x, int y, int z) {
      if (y < 0 || y >= 160) {
         return Blocks.AIR.defaultBlockState();
      } else if (y == 0) {
         return Blocks.BEDROCK.defaultBlockState();
      } else if (y <= this.height(x, z)) {
         return LimboAsh.BLOCK.defaultBlockState();
      } else {
         return y <= 35 ? LimboWater.BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
      }
   }

   private record Column(int x, int z, int height) {
   }
}
