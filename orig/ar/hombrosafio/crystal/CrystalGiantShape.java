package ar.hombrosafio.crystal;

import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public record CrystalGiantShape(float[] radii, float apexX, float apexZ, float spin) {
   public static final float BASE = -6.0F;
   public static final float SHOULDER = 17.0F;
   public static final float APEX = 27.0F;
   public static final float RADIUS = 4.8F;
   public static final float SHOULDER_SCALE = 0.9F;

   public static CrystalGiantShape of(int seed) {
      RandomSource random = RandomSource.create(seed);
      float[] radii = new float[6];

      for (int i = 0; i < 6; i++) {
         radii[i] = 4.8F * (0.86F + random.nextFloat() * 0.26F);
      }

      return new CrystalGiantShape(radii, (random.nextFloat() - 0.5F) * 1.4F, (random.nextFloat() - 0.5F) * 1.4F, random.nextFloat() * 60.0F);
   }

   public Vector3f corner(int i, float y, float scale) {
      double a = Math.toRadians(this.spin + i * 60);
      float r = this.radii[(i % 6 + 6) % 6] * scale;
      return new Vector3f((float)Math.cos(a) * r, y, (float)Math.sin(a) * r);
   }

   public static Quaternionf rotation(float yaw, float lean) {
      return new Quaternionf().rotateY((float)Math.toRadians(-yaw)).rotateX((float)Math.toRadians(lean));
   }

   public boolean contains(Quaternionf rotation, float x, float y, float z) {
      Vector3f p = new Quaternionf(rotation).conjugate().transform(new Vector3f(x, y, z));
      if (!(p.y < -6.0F) && !(p.y > 27.0F)) {
         float[] xs = new float[6];
         float[] zs = new float[6];
         if (p.y <= 17.0F) {
            float t = (p.y - -6.0F) / 23.0F;
            float scale = 1.0F + -0.100000024F * t;

            for (int i = 0; i < 6; i++) {
               Vector3f c = this.corner(i, p.y, scale);
               xs[i] = c.x;
               zs[i] = c.z;
            }
         } else {
            float s = (27.0F - p.y) / 10.0F;

            for (int i = 0; i < 6; i++) {
               Vector3f c = this.corner(i, 17.0F, 0.9F);
               xs[i] = this.apexX + (c.x - this.apexX) * s;
               zs[i] = this.apexZ + (c.z - this.apexZ) * s;
            }
         }

         boolean inside = false;
         int i = 0;

         for (int j = 5; i < 6; j = i++) {
            if (zs[i] > p.z != zs[j] > p.z && p.x < (xs[j] - xs[i]) * (p.z - zs[i]) / (zs[j] - zs[i]) + xs[i]) {
               inside = !inside;
            }
         }

         return inside;
      } else {
         return false;
      }
   }
}
