package dev.qumara.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.qumara.QumaraMod;
import dev.qumara.net.NubePayload;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

/** Niebla morada espesa de la nube de veneno de Qumara (bocanadas que miran a la cámara). */
public final class NubesVeneno {
   private static final Identifier TEX = QumaraMod.id("textures/fx/nube.png");
   private static final int[] COLORES = {0x9A1FF0, 0xB43CFF, 0x8414D8, 0xC050FF, 0x7010C0};
   private static final List<Nube> NUBES = new ArrayList<>();

   private NubesVeneno() {
   }

   private record Bocanada(double ang, double dist, double alto, float tam, float giro, int color, double fase) {
   }

   private static final class Nube {
      final NubePayload p;
      final long inicio;
      final List<Bocanada> bocanadas = new ArrayList<>();

      Nube(NubePayload p, long inicio) {
         this.p = p;
         this.inicio = inicio;
         Random r = new Random(Double.doubleToLongBits(p.x() * 31 + p.z()));
         int n = (int)Math.min(480, 60 + p.rMax() * p.rMax() * 1.4);
         for (int i = 0; i < n; i++) {
            double alto = Math.pow(r.nextDouble(), 1.4) * 9.0;
            this.bocanadas.add(new Bocanada(r.nextDouble() * Math.PI * 2, Math.pow(r.nextDouble(), 0.4), alto,
               10.0F + r.nextFloat() * 9.0F, (r.nextFloat() - 0.5F) * 0.6F, COLORES[r.nextInt(COLORES.length)], r.nextDouble() * 100));
         }
      }

      int fin() {
         return this.p.grow() + this.p.life();
      }

      double radio(double t) {
         double u = Math.min(1.0, t / Math.max(1, this.p.grow()));
         return this.p.r0() + (this.p.rMax() - this.p.r0()) * (1.0 - (1.0 - u) * (1.0 - u));
      }

      float opacidad(double t) {
         float entrada = (float)Math.min(1.0, t / 12.0);
         float salida = (float)Math.min(1.0, (this.fin() - t) / 30.0);
         return Math.max(0.0F, Math.min(entrada, salida));
      }
   }

   public static void agregar(NubePayload p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         NUBES.add(new Nube(p, mc.level.getGameTime()));
      }
   }

   public static void tick(Minecraft mc) {
      if (mc.level == null) {
         NUBES.clear();
         return;
      }
      long now = mc.level.getGameTime();
      NUBES.removeIf(n -> now - n.inicio > n.fin() || now < n.inicio);
   }

   private static double tiempo(Minecraft mc, Nube n) {
      return mc.level.getGameTime() - n.inicio + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
   }

   public static void render(LevelRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (NUBES.isEmpty() || mc.level == null) {
         return;
      }
      Camera cam = mc.gameRenderer.mainCamera();
      Vec3 c = cam.position();
      Vector3fc izq = cam.leftVector();
      Vector3fc arr = cam.upVector();
      // todas las bocanadas, de la más lejana a la más cercana
      List<float[]> quads = new ArrayList<>();
      for (Nube n : NUBES) {
         double t = tiempo(mc, n);
         double r = n.radio(t);
         float op = n.opacidad(t);
         if (op <= 0.0F) {
            continue;
         }
         for (Bocanada b : n.bocanadas) {
            double a = b.ang + t * 0.004 * (b.fase % 2 < 1 ? 1 : -1);
            double d = b.dist * r;
            double x = n.p.x() + Math.cos(a) * d - c.x;
            double y = n.p.y() + 0.6 + b.alto + Math.sin(t * 0.05 + b.fase) * 0.25 - c.y;
            double z = n.p.z() + Math.sin(a) * d - c.z;
            float tam = b.tam * (float)(0.7 + 0.3 * Math.min(1.0, t / Math.max(1, n.p.grow())));
            float alfa = op * 0.7F * (b.alto < 3.0 ? 1.0F : 0.85F);
            quads.add(new float[]{(float)x, (float)y, (float)z, tam, alfa, b.color, (float)(b.giro * t * 0.02 + b.fase)});
         }
      }
      quads.sort((p, q) -> Float.compare(q[0] * q[0] + q[1] * q[1] + q[2] * q[2], p[0] * p[0] + p[1] * p[1] + p[2] * p[2]));
      PoseStack ms = ctx.poseStack();
      ctx.submitNodeCollector().submitCustomGeometry(ms, RenderTypes.entityTranslucent(TEX), (pose, vc) -> {
         Matrix4f m = pose.pose();
         for (float[] q : quads) {
            bocanada(vc, pose, m, q, izq, arr);
         }
      });
   }

   private static void bocanada(VertexConsumer vc, PoseStack.Pose pose, Matrix4f m, float[] q, Vector3fc izq, Vector3fc arr) {
      float h = q[3] * 0.5F;
      float cs = (float)Math.cos(q[6]) * h;
      float sn = (float)Math.sin(q[6]) * h;
      // ejes girados en el plano de la pantalla
      float ax = izq.x() * cs + arr.x() * sn, ay = izq.y() * cs + arr.y() * sn, az = izq.z() * cs + arr.z() * sn;
      float bx = -izq.x() * sn + arr.x() * cs, by = -izq.y() * sn + arr.y() * cs, bz = -izq.z() * sn + arr.z() * cs;
      int col = (int)q[5];
      int r = col >> 16 & 255, g = col >> 8 & 255, b = col & 255, a = (int)(q[4] * 255);
      float[][] esq = {{-1, -1, 0, 1}, {-1, 1, 0, 0}, {1, 1, 1, 0}, {1, -1, 1, 1}};
      for (float[] e : esq) {
         vc.addVertex(m, q[0] + ax * e[0] + bx * e[1], q[1] + ay * e[0] + by * e[1], q[2] + az * e[0] + bz * e[1])
            .setColor(r, g, b, a)
            .setUv(e[2], e[3])
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(pose, 0.0F, 1.0F, 0.0F);
      }
   }

   /** Tinte morado en pantalla cuando el jugador está dentro de la nube. */
   public static void hud(GuiGraphicsExtractor g, DeltaTracker dt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || NUBES.isEmpty()) {
         return;
      }
      float max = 0.0F;
      for (Nube n : NUBES) {
         double t = tiempo(mc, n);
         double dx = mc.player.getX() - n.p.x();
         double dz = mc.player.getZ() - n.p.z();
         double dy = mc.player.getEyeY() - n.p.y();
         double r = n.radio(t);
         if (dy < 5.0 && dy > -1.0 && dx * dx + dz * dz < r * r) {
            float borde = (float)Math.min(1.0, (r - Math.sqrt(dx * dx + dz * dz)) / 3.0);
            max = Math.max(max, n.opacidad(t) * borde);
         }
      }
      if (max > 0.01F) {
         int a = (int)(max * 0.38F * 255);
         g.fill(0, 0, g.guiWidth(), g.guiHeight(), a << 24 | 0x7A1AC8);
      }
   }
}
