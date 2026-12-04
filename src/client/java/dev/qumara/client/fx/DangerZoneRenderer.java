package dev.qumara.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import java.util.HashMap;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.joml.Matrix4f;

public final class DangerZoneRenderer {
   private static final float LIFT = 0.06F;
   private static final HashMap<Long, Integer> TOP_CACHE = new HashMap<>();

   public static void render(LevelRenderContext ctx) {
      if (!ClientDangerZones.ZONES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            double now = (float)mc.level.getGameTime() + pt;
            TOP_CACHE.clear();
            Vec3 cam = mc.gameRenderer.mainCamera().position();
            PoseStack ms = ctx.poseStack();
            ms.pushPose();
            ms.translate(-cam.x, -cam.y, -cam.z);
            Matrix4f m = ms.last().pose();
            dev.qumara.client.compat.Grabadora grab = new dev.qumara.client.compat.Grabadora(ctx.submitNodeCollector());
            VertexConsumer bb = grab.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.debugQuads());
            boolean any = false;

            for (ClientDangerZones.Entry e : ClientDangerZones.ZONES.values()) {
               double age = now - e.clientStart;
               double appear = Mth.clamp(age / 5.0, 0.0, 1.0);
               double fade = 1.0;
               double endAt = e.removedAt >= 0L ? Math.min(e.removedAt, e.clientEnd()) : e.clientEnd();
               if (now > endAt) {
                  fade = Mth.clamp(1.0 - (now - endAt) / 6.0, 0.0, 1.0);
               }

               if (!(appear <= 0.0) && !(fade <= 0.0)) {
                  any = true;
                  draw(bb, m, mc, e, age, appear, fade);
               }
            }

            if (any) {
               grab.enviar();
            }
            ms.popPose();
         }
      }
   }

   private static void draw(VertexConsumer bb, Matrix4f m, Minecraft mc, ClientDangerZones.Entry e, double age, double appear, double fade) {
      DangerZone z = e.zone;
      double dur = Math.max(1, z.duration());
      double prog = Mth.clamp(age / dur, 0.0, 1.0);
      boolean impacted = age >= dur;
      boolean outlineOnly = z.style() == 6;
      double pulse = 0.5 + 0.5 * Math.sin(age * (0.45 + prog * 1.6));
      float base = (float)(appear * fade);
      float fillA = outlineOnly ? 0.0F : (float)((0.16 + 0.12 * pulse + 0.2 * prog) * base);
      float edgeA = (float)((outlineOnly ? 0.55 : 0.85) * base);
      float r = 0.95F;
      float g = (float)(0.05 + 0.1 * pulse + (impacted ? 0.25 : 0.0));
      float b = 0.05F;
      if (z.style() == 8) {
         fillA *= 0.7F;
         g += 0.08F;
      }

      if (z.style() == 10) {
         // barrido: remolino dorado brillante en el suelo
         r = 1.0F;
         g = (float)(0.72 + 0.12 * pulse);
         b = (float)(0.18 + 0.1 * pulse);
         fillA *= 0.55F;
         if (z.shape() instanceof DangerShape.Arc a0) {
            DangerShape.Circle c0 = new DangerShape.Circle(a0.x(), a0.z(), a0.rOut());
            float grow0 = (float)(0.65 + 0.35 * easeOut(appear));
            circle(bb, m, mc, z, c0, g, b, r, fillA, edgeA, (float)(0.16 + 0.06 * pulse), grow0, prog, age, base, false);
            return;
         }
      }

      float grow = (float)(0.65 + 0.35 * easeOut(appear));
      float edgeW = (float)(0.16 + 0.06 * pulse);
      switch (z.shape()) {
         case DangerShape.Circle c:
            circle(bb, m, mc, z, c, g, b, r, fillA, edgeA, edgeW, grow, prog, age, base, outlineOnly);
            break;
         case DangerShape.Arc a:
            arc(bb, m, mc, z, a, g, b, r, fillA, edgeA, edgeW, grow, prog, age, base);
            break;
         case DangerShape.Strip s:
            strip(bb, m, mc, z, s, g, b, r, fillA, edgeA, edgeW, grow, prog, age, base);
            break;
         default:
            throw new MatchException(null, null);
      }
   }

   private static double easeOut(double x) {
      return 1.0 - (1.0 - x) * (1.0 - x);
   }

   private static float gy(Minecraft mc, double x, double z, double ref) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      long key = (long)bx << 32 ^ bz & 4294967295L;
      Integer top = TOP_CACHE.get(key);
      if (top == null) {
         top = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
         TOP_CACHE.put(key, top);
      }

      return (float)(Math.abs(top.intValue() - ref) > 3.0 ? ref : top.intValue()) + 0.06F;
   }

   private static void v(VertexConsumer bb, Matrix4f m, float x, float y, float zz, float r, float g, float b, float a) {
      bb.addVertex(m, x, y, zz).setColor(r, g, b, a);
   }

   private static void tri(VertexConsumer bb, Matrix4f m, float[] p0, float[] p1, float[] p2, float r, float g, float b, float a) {
      v(bb, m, p0[0], p0[1], p0[2], r, g, b, a);
      v(bb, m, p1[0], p1[1], p1[2], r, g, b, a);
      v(bb, m, p2[0], p2[1], p2[2], r, g, b, a);
      v(bb, m, p2[0], p2[1], p2[2], r, g, b, a);
   }

   private static void quad(VertexConsumer bb, Matrix4f m, float[] a, float[] b2, float[] c, float[] d, float r, float g, float b, float al) {
      tri(bb, m, a, b2, c, r, g, b, al);
      tri(bb, m, a, c, d, r, g, b, al);
   }

   private static float[] pt(Minecraft mc, double x, double z, double refY) {
      return new float[]{(float)x, gy(mc, x, z, refY), (float)z};
   }

   private static void circle(
      VertexConsumer bb,
      Matrix4f m,
      Minecraft mc,
      DangerZone z,
      DangerShape.Circle c,
      float g,
      float b,
      float r,
      float fillA,
      float edgeA,
      float edgeW,
      float grow,
      double prog,
      double age,
      float base,
      boolean outlineOnly
   ) {
      int N = 40;
      double R = c.radius() * grow;
      double refY = z.y();
      if (!outlineOnly) {
         double Rp = R * (0.12 + 0.88 * prog);
         float[] ctr = pt(mc, c.x(), c.z(), refY);

         for (int i = 0; i < N; i++) {
            double a0 = (Math.PI * 2) * i / N;
            double a1 = (Math.PI * 2) * (i + 1) / N;
            tri(
               bb,
               m,
               ctr,
               pt(mc, c.x() + Math.cos(a0) * R, c.z() + Math.sin(a0) * R, refY),
               pt(mc, c.x() + Math.cos(a1) * R, c.z() + Math.sin(a1) * R, refY),
               r,
               g,
               b,
               fillA * 0.55F
            );
            tri(
               bb,
               m,
               ctr,
               pt(mc, c.x() + Math.cos(a0) * Rp, c.z() + Math.sin(a0) * Rp, refY),
               pt(mc, c.x() + Math.cos(a1) * Rp, c.z() + Math.sin(a1) * Rp, refY),
               r,
               g,
               b,
               fillA * 0.9F
            );
         }
      }

      ring(bb, m, mc, c.x(), c.z(), R - edgeW, R, refY, N, r, g, b, edgeA);
      if (!outlineOnly) {
         double Rp = R * (0.12 + 0.88 * prog);
         ring(bb, m, mc, c.x(), c.z(), Math.max(0.05, Rp - 0.1), Rp, refY, N, 1.0F, 0.35F, 0.25F, edgeA * 0.7F);
         pattern(bb, m, mc, z, c, R, age, prog, base, r, g, b);
      }
   }

   private static void ring(
      VertexConsumer bb, Matrix4f m, Minecraft mc, double cx, double cz, double r0, double r1, double refY, int N, float r, float g, float b, float a
   ) {
      for (int i = 0; i < N; i++) {
         double a0 = (Math.PI * 2) * i / N;
         double a1 = (Math.PI * 2) * (i + 1) / N;
         quad(
            bb,
            m,
            pt(mc, cx + Math.cos(a0) * r0, cz + Math.sin(a0) * r0, refY),
            pt(mc, cx + Math.cos(a0) * r1, cz + Math.sin(a0) * r1, refY),
            pt(mc, cx + Math.cos(a1) * r1, cz + Math.sin(a1) * r1, refY),
            pt(mc, cx + Math.cos(a1) * r0, cz + Math.sin(a1) * r0, refY),
            r,
            g,
            b,
            a
         );
      }
   }

   private static void pattern(
      VertexConsumer bb, Matrix4f m, Minecraft mc, DangerZone z, DangerShape.Circle c, double R, double age, double prog, float base, float r, float g, float b
   ) {
      double rot = age * (0.04 + prog * 0.1);
      float a = (float)(0.55 * base);
      switch (z.style()) {
         case 0:
         case 9:
            int n = 8;

            for (int i = 0; i < n; i++) {
               wedge(bb, m, mc, c, z.y(), (Math.PI * 2) * i / n + 0.2, 0.05, R * (0.2 + 0.8 * prog), 0.07, r, g, b, a);
            }
            break;
         case 1:
         case 2:
         case 6:
         case 8:
         default:
            for (int i = 0; i < 6; i++) {
               wedge(bb, m, mc, c, z.y(), rot + (Math.PI * 2) * i / 6.0, 0.06, R * 0.8, 0.05, r, g, b, a * 0.7F);
            }
            break;
         case 3:
            for (int k = 0; k < 3; k++) {
               spiral(bb, m, mc, c, z.y(), R, rot + k * Math.PI * 2.0 / 3.0, 0.9, 0.06, r, g, b, a);
            }
            break;
         case 4:
         case 7:
            int n2 = z.style() == 4 ? 6 : 8;

            for (int i = 0; i < n2; i++) {
               wedge(bb, m, mc, c, z.y(), rot + (Math.PI * 2) * i / n2, 0.16, R * 0.9, 0.0, r, g, b, a * 0.8F);
            }
            break;
         case 10:
            // remolino de 8 brazos curvos que gira en el sentido del barrido
            for (int k = 0; k < 8; k++) {
               spiral(bb, m, mc, c, z.y(), R, -rot * 2.5 + k * Math.PI / 4.0, 0.55, 0.09, r, g, b, Math.min(1.0F, a * 1.6F));
            }
            for (int k = 0; k < 8; k++) {
               spiral(bb, m, mc, c, z.y(), R * 0.6, -rot * 2.5 + k * Math.PI / 4.0 + Math.PI / 8.0, 0.4, 0.06, r, g, b, a * 1.2F);
            }
            break;
         case 5:
            for (int k = 0; k < 2; k++) {
               spiral(bb, m, mc, c, z.y(), R, -rot * 1.4 + k * Math.PI, 1.6, 0.07, r, g, b, a);
            }
      }
   }

   private static void wedge(
      VertexConsumer bb,
      Matrix4f m,
      Minecraft mc,
      DangerShape.Circle c,
      double refY,
      double ang,
      double halfAng,
      double len,
      double w,
      float r,
      float g,
      float b,
      float a
   ) {
      double r0 = len * 0.12;
      double hw = w > 0.0 ? w : 0.0;
      double a0 = ang - halfAng;
      double a1 = ang + halfAng;
      float[] p0 = pt(mc, c.x() + Math.cos(a0) * r0, c.z() + Math.sin(a0) * r0, refY);
      float[] p1 = pt(mc, c.x() + Math.cos(a1) * r0, c.z() + Math.sin(a1) * r0, refY);
      float[] p2 = pt(mc, c.x() + Math.cos(ang) * len + Math.cos(ang + 1.5708) * hw, c.z() + Math.sin(ang) * len + Math.sin(ang + 1.5708) * hw, refY);
      tri(bb, m, p0, p1, p2, r, g, b, a);
   }

   private static void spiral(
      VertexConsumer bb,
      Matrix4f m,
      Minecraft mc,
      DangerShape.Circle c,
      double refY,
      double R,
      double phase,
      double turns,
      double w,
      float r,
      float g,
      float b,
      float a
   ) {
      int N = 26;

      for (int i = 0; i < N; i++) {
         double t0 = (double)i / N;
         double t1 = (double)(i + 1) / N;
         double a0 = phase + t0 * turns * Math.PI * 2.0;
         double a1 = phase + t1 * turns * Math.PI * 2.0;
         double r0 = R * 0.12 + R * 0.78 * t0;
         double r1 = R * 0.12 + R * 0.78 * t1;
         quad(
            bb,
            m,
            pt(mc, c.x() + Math.cos(a0) * r0, c.z() + Math.sin(a0) * r0, refY),
            pt(mc, c.x() + Math.cos(a0) * (r0 + w), c.z() + Math.sin(a0) * (r0 + w), refY),
            pt(mc, c.x() + Math.cos(a1) * (r1 + w), c.z() + Math.sin(a1) * (r1 + w), refY),
            pt(mc, c.x() + Math.cos(a1) * r1, c.z() + Math.sin(a1) * r1, refY),
            r,
            g,
            b,
            a
         );
      }
   }

   private static void arc(
      VertexConsumer bb,
      Matrix4f m,
      Minecraft mc,
      DangerZone z,
      DangerShape.Arc A,
      float g,
      float b,
      float r,
      float fillA,
      float edgeA,
      float edgeW,
      float grow,
      double prog,
      double age,
      float base
   ) {
      int N = 36;
      double refY = z.y();
      double rIn = A.rIn();
      double rOut = A.rOut();
      double mid = (rIn + rOut) / 2.0;
      double half = (rOut - rIn) / 2.0 * grow;
      rIn = mid - half;
      rOut = mid + half;

      for (int i = 0; i < N; i++) {
         double a0 = A.start() + A.sweep() * i / N;
         double a1 = A.start() + A.sweep() * (i + 1) / N;
         float[] p0 = pt(mc, A.x() + Math.cos(a0) * rIn, A.z() + Math.sin(a0) * rIn, refY);
         float[] p1 = pt(mc, A.x() + Math.cos(a0) * rOut, A.z() + Math.sin(a0) * rOut, refY);
         float[] p2 = pt(mc, A.x() + Math.cos(a1) * rOut, A.z() + Math.sin(a1) * rOut, refY);
         float[] p3 = pt(mc, A.x() + Math.cos(a1) * rIn, A.z() + Math.sin(a1) * rIn, refY);
         double frac = (i + 0.5) / N;
         float lit = (float)Mth.clamp(prog * 1.15 - frac * 0.5, 0.0, 1.0);
         quad(bb, m, p0, p1, p2, p3, r, g, b, fillA * (0.6F + 0.8F * lit));
         quad(
            bb,
            m,
            p0,
            pt(mc, A.x() + Math.cos(a0) * (rIn + edgeW), A.z() + Math.sin(a0) * (rIn + edgeW), refY),
            pt(mc, A.x() + Math.cos(a1) * (rIn + edgeW), A.z() + Math.sin(a1) * (rIn + edgeW), refY),
            p3,
            r,
            g,
            b,
            edgeA
         );
         quad(
            bb,
            m,
            pt(mc, A.x() + Math.cos(a0) * (rOut - edgeW), A.z() + Math.sin(a0) * (rOut - edgeW), refY),
            p1,
            p2,
            pt(mc, A.x() + Math.cos(a1) * (rOut - edgeW), A.z() + Math.sin(a1) * (rOut - edgeW), refY),
            r,
            g,
            b,
            edgeA
         );
      }

      for (int k = 0; k < 2; k++) {
         double ang = A.start() + (k == 0 ? 0.0F : A.sweep());
         quad(
            bb,
            m,
            pt(mc, A.x() + Math.cos(ang) * rIn, A.z() + Math.sin(ang) * rIn, refY),
            pt(mc, A.x() + Math.cos(ang) * rOut, A.z() + Math.sin(ang) * rOut, refY),
            pt(mc, A.x() + Math.cos(ang + 0.03 * Math.signum(A.sweep())) * rOut, A.z() + Math.sin(ang + 0.03 * Math.signum(A.sweep())) * rOut, refY),
            pt(mc, A.x() + Math.cos(ang + 0.03 * Math.signum(A.sweep())) * rIn, A.z() + Math.sin(ang + 0.03 * Math.signum(A.sweep())) * rIn, refY),
            r,
            g,
            b,
            edgeA
         );
      }

      int chev = 6;

      for (int i = 0; i < chev; i++) {
         double f = (age * 0.045 + (double)i / chev) % 1.0;
         double ang = A.start() + A.sweep() * f;
         double tx = -Math.sin(ang) * Math.signum(A.sweep());
         double tz = Math.cos(ang) * Math.signum(A.sweep());
         double cx = A.x() + Math.cos(ang) * mid;
         double cz = A.z() + Math.sin(ang) * mid;
         double span = (rOut - rIn) * 0.42;
         double len = 0.55;
         float[] tip = pt(mc, cx + tx * len, cz + tz * len, refY);
         float[] l = pt(mc, cx + Math.cos(ang) * span, cz + Math.sin(ang) * span, refY);
         float[] rr = pt(mc, cx - Math.cos(ang) * span, cz - Math.sin(ang) * span, refY);
         float[] l2 = pt(mc, l[0] + (float)(tx * 0.18) - (float)(Math.cos(ang) * 0.22), l[2] + (float)(tz * 0.18) - (float)(Math.sin(ang) * 0.22), refY);
         float[] r2 = pt(mc, rr[0] + (float)(tx * 0.18) + (float)(Math.cos(ang) * 0.22), rr[2] + (float)(tz * 0.18) + (float)(Math.sin(ang) * 0.22), refY);
         float ca = (float)(0.85 * base);
         quad(bb, m, l, tip, pt(mc, tip[0] - (float)(tx * 0.2), tip[2] - (float)(tz * 0.2), refY), l2, 1.0F, 0.3F, 0.2F, ca);
         quad(bb, m, rr, tip, pt(mc, tip[0] - (float)(tx * 0.2), tip[2] - (float)(tz * 0.2), refY), r2, 1.0F, 0.3F, 0.2F, ca);
      }
   }

   private static void strip(
      VertexConsumer bb,
      Matrix4f m,
      Minecraft mc,
      DangerZone z,
      DangerShape.Strip S,
      float g,
      float b,
      float r,
      float fillA,
      float edgeA,
      float edgeW,
      float grow,
      double prog,
      double age,
      float base
   ) {
      double refY = z.y();
      double hw = S.halfWidth() * grow;
      double L = S.length();
      double rx = -S.dz();
      double rz = S.dx();
      int seg = 14;

      for (int i = 0; i < seg; i++) {
         double a0 = L * i / seg;
         double a1 = L * (i + 1) / seg;
         float[] p0 = pt(mc, S.x() + S.dx() * a0 + rx * hw, S.z() + S.dz() * a0 + rz * hw, refY);
         float[] p1 = pt(mc, S.x() + S.dx() * a0 - rx * hw, S.z() + S.dz() * a0 - rz * hw, refY);
         float[] p2 = pt(mc, S.x() + S.dx() * a1 - rx * hw, S.z() + S.dz() * a1 - rz * hw, refY);
         float[] p3 = pt(mc, S.x() + S.dx() * a1 + rx * hw, S.z() + S.dz() * a1 + rz * hw, refY);
         double lit = Mth.clamp(prog * 1.3 - (double)i / seg * 0.4, 0.0, 1.0);
         quad(bb, m, p0, p1, p2, p3, r, g, b, fillA * (0.6F + 0.9F * (float)lit));
      }

      for (int s = -1; s <= 1; s += 2) {
         double o1 = hw - edgeW;
         quad(
            bb,
            m,
            pt(mc, S.x() + rx * hw * s, S.z() + rz * hw * s, refY),
            pt(mc, S.x() + rx * o1 * s, S.z() + rz * o1 * s, refY),
            pt(mc, S.x() + S.dx() * L + rx * o1 * s, S.z() + S.dz() * L + rz * o1 * s, refY),
            pt(mc, S.x() + S.dx() * L + rx * hw * s, S.z() + S.dz() * L + rz * hw * s, refY),
            r,
            g,
            b,
            edgeA
         );
      }

      quad(
         bb,
         m,
         pt(mc, S.x() + S.dx() * (L - edgeW) + rx * hw, S.z() + S.dz() * (L - edgeW) + rz * hw, refY),
         pt(mc, S.x() + S.dx() * (L - edgeW) - rx * hw, S.z() + S.dz() * (L - edgeW) - rz * hw, refY),
         pt(mc, S.x() + S.dx() * L - rx * hw, S.z() + S.dz() * L - rz * hw, refY),
         pt(mc, S.x() + S.dx() * L + rx * hw, S.z() + S.dz() * L + rz * hw, refY),
         r,
         g,
         b,
         edgeA
      );
      int n = 5;

      for (int i = 0; i < n; i++) {
         double f = (age * (0.05 + prog * 0.06) + (double)i / n) % 1.0 * L;
         double cx = S.x() + S.dx() * f;
         double cz = S.z() + S.dz() * f;
         float[] tip = pt(mc, cx + S.dx() * 0.6, cz + S.dz() * 0.6, refY);
         float[] l = pt(mc, cx + rx * hw * 0.75, cz + rz * hw * 0.75, refY);
         float[] rr = pt(mc, cx - rx * hw * 0.75, cz - rz * hw * 0.75, refY);
         float[] l2 = pt(mc, cx + rx * hw * 0.75 - S.dx() * 0.25, cz + rz * hw * 0.75 - S.dz() * 0.25, refY);
         float[] r2 = pt(mc, cx - rx * hw * 0.75 - S.dx() * 0.25, cz - rz * hw * 0.75 - S.dz() * 0.25, refY);
         float ca = (float)(0.85 * base);
         tri(bb, m, l, tip, l2, 1.0F, 0.3F, 0.2F, ca);
         tri(bb, m, rr, tip, r2, 1.0F, 0.3F, 0.2F, ca);
      }
   }

   private DangerZoneRenderer() {
   }
}
