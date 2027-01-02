package ar.hombrosafio.limbo.leviatan;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

final class LeviatanMesh {
   static final double TAU = Math.PI * 2;
   private final Pose pose;
   private final VertexConsumer v;
   private final int light;

   LeviatanMesh(Pose pose, VertexConsumer v, int light) {
      this.pose = pose;
      this.v = v;
      this.light = light;
   }

   static int argb(int rgb, float alpha) {
      return Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 16777215;
   }

   private void vertex(Vec3 p, float u, float w, int color, Vec3 n) {
      this.v
         .addVertex(this.pose, (float)p.x, (float)p.y, (float)p.z)
         .setColor(color)
         .setUv(u, w)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(this.light)
         .setNormal(this.pose, (float)n.x, (float)n.y, (float)n.z);
   }

   void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, int ca, int cb, int cc, int cd, Vec3 na, Vec3 nb, Vec3 nc, Vec3 nd) {
      this.vertex(a, u0, v0, ca, na);
      this.vertex(b, u0, v1, cb, nb);
      this.vertex(c, u1, v1, cc, nc);
      this.vertex(d, u1, v0, cd, nd);
      this.vertex(d, u1, v0, cd, nd.scale(-1.0));
      this.vertex(c, u1, v1, cc, nc.scale(-1.0));
      this.vertex(b, u0, v1, cb, nb.scale(-1.0));
      this.vertex(a, u0, v0, ca, na.scale(-1.0));
   }

   void flat(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, int color) {
      Vec3 n = b.subtract(a).cross(d.subtract(a));
      n = n.lengthSqr() < 1.0E-9 ? new Vec3(0.0, 1.0, 0.0) : n.normalize();
      this.quad(a, b, c, d, u0, v0, u1, v1, color, color, color, color, n, n, n, n);
   }

   static Vec3[] frame(Vec3 dir) {
      Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0));
      if (side.lengthSqr() < 1.0E-5) {
         side = dir.cross(new Vec3(1.0, 0.0, 0.0));
      }

      side = side.normalize();
      Vec3 up = side.cross(dir).normalize();
      return new Vec3[]{up, side};
   }

   void tube(Vec3[] points, float[] radii, int sides, int color, float along, float scroll) {
      int n = points.length;
      if (n >= 2) {
         Vec3[] ups = new Vec3[n];
         Vec3[] sideways = new Vec3[n];
         float[] dist = new float[n];

         for (int i = 0; i < n; i++) {
            Vec3 dir = i == n - 1 ? points[i].subtract(points[i - 1]) : points[i + 1].subtract(points[i == 0 ? 0 : i - 1]);
            if (dir.lengthSqr() < 1.0E-8) {
               dir = i > 0 && ups[i - 1] != null ? ups[i - 1].cross(sideways[i - 1]) : new Vec3(0.0, 0.0, 1.0);
            }

            Vec3[] f = frame(dir.normalize());
            ups[i] = f[0];
            sideways[i] = f[1];
            if (i > 0) {
               dist[i] = dist[i - 1] + (float)points[i].distanceTo(points[i - 1]);
            }
         }

         for (int i = 0; i < n - 1; i++) {
            for (int s = 0; s < sides; s++) {
               double p = (Math.PI * 2) * s / sides;
               double q = (Math.PI * 2) * (s + 1) / sides;
               Vec3 na = ring(ups[i], sideways[i], p);
               Vec3 nb = ring(ups[i + 1], sideways[i + 1], p);
               Vec3 nc = ring(ups[i + 1], sideways[i + 1], q);
               Vec3 nd = ring(ups[i], sideways[i], q);
               this.quad(
                  points[i].add(na.scale(radii[i])),
                  points[i + 1].add(nb.scale(radii[i + 1])),
                  points[i + 1].add(nc.scale(radii[i + 1])),
                  points[i].add(nd.scale(radii[i])),
                  (float)s / sides,
                  dist[i] * along + scroll,
                  (float)(s + 1) / sides,
                  dist[i + 1] * along + scroll,
                  color,
                  color,
                  color,
                  color,
                  na,
                  nb,
                  nc,
                  nd
               );
            }
         }
      }
   }

   private static Vec3 ring(Vec3 up, Vec3 side, double angle) {
      return up.scale(Math.cos(angle)).add(side.scale(Math.sin(angle)));
   }

   void sphere(Vec3 c, float r, int rows, int columns, int color) {
      for (int y = 0; y < rows; y++) {
         for (int x = 0; x < columns; x++) {
            double t0 = Math.PI * y / rows;
            double t1 = Math.PI * (y + 1) / rows;
            double p0 = (Math.PI * 2) * x / columns;
            double p1 = (Math.PI * 2) * (x + 1) / columns;
            Vec3 a = ball(t0, p0);
            Vec3 b = ball(t1, p0);
            Vec3 cc = ball(t1, p1);
            Vec3 d = ball(t0, p1);
            this.quad(
               c.add(a.scale(r)),
               c.add(b.scale(r)),
               c.add(cc.scale(r)),
               c.add(d.scale(r)),
               (float)x / columns,
               (float)y / rows,
               (float)(x + 1) / columns,
               (float)(y + 1) / rows,
               color,
               color,
               color,
               color,
               a,
               b,
               cc,
               d
            );
         }
      }
   }

   void ellipsoid(Vec3 c, Vec3 ax, Vec3 ay, Vec3 az, int rows, int columns, int color) {
      for (int y = 0; y < rows; y++) {
         for (int x = 0; x < columns; x++) {
            double t0 = Math.PI * y / rows;
            double t1 = Math.PI * (y + 1) / rows;
            double p0 = (Math.PI * 2) * x / columns;
            double p1 = (Math.PI * 2) * (x + 1) / columns;
            Vec3 a = ball(t0, p0);
            Vec3 b = ball(t1, p0);
            Vec3 cc = ball(t1, p1);
            Vec3 d = ball(t0, p1);
            this.quad(
               stretch(c, ax, ay, az, a),
               stretch(c, ax, ay, az, b),
               stretch(c, ax, ay, az, cc),
               stretch(c, ax, ay, az, d),
               0.06F + 0.28F * x / columns,
               (float)y / rows,
               0.06F + 0.28F * (x + 1) / columns,
               (float)(y + 1) / rows,
               color,
               color,
               color,
               color,
               normal(ax, ay, az, a),
               normal(ax, ay, az, b),
               normal(ax, ay, az, cc),
               normal(ax, ay, az, d)
            );
         }
      }
   }

   private static Vec3 stretch(Vec3 c, Vec3 ax, Vec3 ay, Vec3 az, Vec3 unit) {
      return c.add(ax.scale(unit.x)).add(ay.scale(unit.y)).add(az.scale(unit.z));
   }

   private static Vec3 normal(Vec3 ax, Vec3 ay, Vec3 az, Vec3 unit) {
      Vec3 n = ax.scale(unit.x / Math.max(1.0E-6, ax.lengthSqr()))
         .add(ay.scale(unit.y / Math.max(1.0E-6, ay.lengthSqr())))
         .add(az.scale(unit.z / Math.max(1.0E-6, az.lengthSqr())));
      return n.lengthSqr() < 1.0E-12 ? new Vec3(0.0, 1.0, 0.0) : n.normalize();
   }

   private static Vec3 ball(double t, double p) {
      return new Vec3(Math.sin(t) * Math.cos(p), Math.cos(t), Math.sin(t) * Math.sin(p));
   }

   void cone(Vec3 base, Vec3 tip, float r, int sides, int color) {
      this.tube(new Vec3[]{base, tip}, new float[]{r, 0.01F}, sides, color, 0.3F, 0.0F);
   }

   void fin(Vec3 a, Vec3 b, Vec3 tip, int base, int top) {
      Vec3 n = b.subtract(a).cross(tip.subtract(a));
      n = n.lengthSqr() < 1.0E-9 ? new Vec3(0.0, 1.0, 0.0) : n.normalize();
      this.quad(a, tip, tip, b, 0.0F, 1.0F, 1.0F, 0.0F, base, top, top, base, n, n, n, n);
   }

   void annulus(double r0, double r1, double a0, double a1, int segments, float y, int inner, int outer) {
      if (!(r1 <= r0)) {
         Vec3 up = new Vec3(0.0, 1.0, 0.0);

         for (int i = 0; i < segments; i++) {
            double p = a0 + (a1 - a0) * i / segments;
            double q = a0 + (a1 - a0) * (i + 1) / segments;
            this.quad(
               new Vec3(Math.cos(p) * r0, y, Math.sin(p) * r0),
               new Vec3(Math.cos(p) * r1, y, Math.sin(p) * r1),
               new Vec3(Math.cos(q) * r1, y, Math.sin(q) * r1),
               new Vec3(Math.cos(q) * r0, y, Math.sin(q) * r0),
               (float)i / segments,
               0.0F,
               (float)(i + 1) / segments,
               1.0F,
               inner,
               outer,
               outer,
               inner,
               up,
               up,
               up,
               up
            );
         }
      }
   }
}
