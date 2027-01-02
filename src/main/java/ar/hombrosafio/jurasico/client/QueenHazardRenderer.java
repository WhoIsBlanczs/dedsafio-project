package ar.hombrosafio.jurasico.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.jurasico.JurassicContent;
import ar.hombrosafio.jurasico.QueenHazard;
import com.mojang.blaze3d.vertex.PoseStack;
import ar.hombrosafio.compat.cliente.SubmitNodeCollector;
import ar.hombrosafio.compat.cliente.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import ar.hombrosafio.compat.cliente.RenderTypes;
import ar.hombrosafio.compat.cliente.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class QueenHazardRenderer extends EntityRenderer<QueenHazard, QueenHazardRenderer.State> {
   public QueenHazardRenderer(Context c) {
      super(c);
      this.shadowRadius = 0.0F;
   }

   public QueenHazardRenderer.State createRenderState() {
      return new QueenHazardRenderer.State();
   }

   protected AABB getBoundingBoxForCulling(QueenHazard e, float partial) {
      return e.getBoundingBox().inflate(80.0);
   }

   public void extractRenderState(QueenHazard e, QueenHazardRenderer.State s, float partial) {
      super.extractRenderState(e, s, partial);
      s.kind = e.kind();
      s.age = e.age() + partial;
      if (s.kind == 0 && s.age < 24.0F) {
         double t = Math.clamp(s.age / 24.0F, 0.0F, 1.0F);
         s.seed = e.origin().lerp(e.position(), t).add(0.0, Math.sin(t * Math.PI) * 24.0, 0.0).subtract(e.position());
      }

      if (s.kind != 2 && (s.kind != 0 || !(s.age >= 24.0F))) {
         double r = s.kind == 1 ? Math.min(72.0, s.age) : 4.0;
         s.floor = new double[65];

         for (int i = 0; i <= 64; i++) {
            double a = i * Math.PI / 32.0;
            double x = e.getX() + Math.cos(a) * r;
            double z = e.getZ() + Math.sin(a) * r;
            double y = QueenHazard.ground(e.level(), x, e.getY(), z) - e.getY();
            s.floor[i] = Math.clamp(y, -3.0, 3.0);
         }
      } else {
         s.floor = null;
      }
   }

   public void submit(QueenHazardRenderer.State s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
      if (s.kind == 0 && s.age < 24.0F) {
         p.pushPose();
         p.translate(s.seed.x, s.seed.y, s.seed.z);
         p.scale(0.22F, 0.32F, 0.22F);
         n.submitCustomGeometry(
            p,
            RenderTypes.eyes(JurassicContent.id("textures/gui/queen_white.png")),
            (pose, v) -> {
               float[][] points = new float[][]{
                  {0.0F, 1.0F, 0.0F}, {1.0F, 0.0F, 0.0F}, {0.0F, 0.0F, 1.0F}, {-1.0F, 0.0F, 0.0F}, {0.0F, 0.0F, -1.0F}, {0.0F, -1.0F, 0.0F}
               };

               for (int j = 0; j < 4; j++) {
                  for (int top : new int[]{0, 5}) {
                     int[] order = top == 0 ? new int[]{top, j + 1, (j + 1) % 4 + 1, top} : new int[]{top, (j + 1) % 4 + 1, j + 1, top};

                     for (int k : order) {
                        float[] a = points[k];
                        v.addVertex(pose, a[0], a[1], a[2])
                           .setColor(-4558113)
                           .setUv(0.5F, 0.5F)
                           .setOverlay(OverlayTexture.NO_OVERLAY)
                           .setLight(15728880)
                           .setNormal(pose, 0.0F, 1.0F, 0.0F);
                     }
                  }
               }
            }
         );
         p.popPose();
      }

      if (s.kind == 0 && s.age >= 24.0F) {
         int alpha = Math.round(115.0F * Math.clamp((124.0F - s.age) / 20.0F, 0.0F, 1.0F));

         for (int i = 0; i < 8; i++) {
            double a = i * 2.399963;
            double r = i == 0 ? 0.0 : 2.1;
            p.pushPose();
            p.translate(Math.cos(a) * r, 0.9 + Math.sin(i * 1.7 + s.age * 0.015) * 0.15, Math.sin(a) * r);
            C.rotate(p, camera.orientation);
            float halfWidth = 1.65F + i % 3 * 0.1F;
            int color = alpha << 24 | 10500559;
            n.submitCustomGeometry(
               p,
               RenderTypes.entityTranslucent(JurassicContent.id("textures/gui/queen_poison_puff.png")),
               (pose, v) -> {
                  float[][] q = new float[][]{
                     {-halfWidth, -0.8F, 0.0F, 0.0F, 1.0F},
                     {halfWidth, -0.8F, 0.0F, 1.0F, 1.0F},
                     {halfWidth, 0.8F, 0.0F, 1.0F, 0.0F},
                     {-halfWidth, 0.8F, 0.0F, 0.0F, 0.0F}
                  };

                  for (int side = 0; side < 2; side++) {
                     for (int k = 0; k < 4; k++) {
                        float[] x = q[side == 0 ? k : 3 - k];
                        v.addVertex(pose, x[0], x[1], x[2])
                           .setColor(color)
                           .setUv(x[3], x[4])
                           .setOverlay(OverlayTexture.NO_OVERLAY)
                           .setLight(15728880)
                           .setNormal(pose, 0.0F, 0.0F, 1.0F);
                     }
                  }
               }
            );
            p.popPose();
         }
      }

      if (s.kind == 2) {
         n.submitCustomGeometry(
            p,
            RenderTypes.eyes(JurassicContent.id("textures/gui/queen_white.png")),
            (pose, v) -> {
               for (int strand = 0; strand < 5; strand++) {
                  for (int j = 0; j < 8; j++) {
                     double a = strand * Math.PI * 2.0 / 5.0 + j * 0.22;
                     double b = a + 0.22;
                     float x = (float)Math.cos(a) * 0.39F;
                     float z = (float)Math.sin(a) * 0.39F;
                     float X = (float)Math.cos(b) * 0.39F;
                     float Z = (float)Math.sin(b) * 0.39F;
                     float y = j * 0.12F;

                     for (float[] q : new float[][]{{x - 0.045F, y, z}, {x + 0.045F, y, z}, {X + 0.045F, y + 0.14F, Z}, {X - 0.045F, y + 0.14F, Z}}) {
                        v.addVertex(pose, q[0], q[1], q[2])
                           .setColor(-10912981)
                           .setUv(0.5F, 0.5F)
                           .setOverlay(OverlayTexture.NO_OVERLAY)
                           .setLight(s.lightCoords)
                           .setNormal(pose, 0.0F, 1.0F, 0.0F);
                     }
                  }
               }
            }
         );
      }

      boolean marker = s.kind == 0 && s.age >= 0.0F && s.age < 24.0F;
      if (marker || s.kind == 1) {
         float r = s.kind == 1 ? (float)Math.min(72.0, s.age) : 4.0F;
         int color = s.kind == 1 ? -1395349 : -55256;
         n.submitCustomGeometry(
            p,
            RenderTypes.eyes(JurassicContent.id("textures/gui/queen_white.png")),
            (pose, v) -> {
               for (int i = 0; i < 64; i++) {
                  double a = i * Math.PI / 32.0;
                  double b = (i + 1) * Math.PI / 32.0;
                  float width = marker ? 0.065F : 0.25F;
                  double[][] q = new double[][]{
                     {Math.cos(a) * (r - width), s.floor[i] + 0.06, Math.sin(a) * (r - width)},
                     {Math.cos(a) * (r + width), s.floor[i] + 0.06, Math.sin(a) * (r + width)},
                     {Math.cos(b) * (r + width), s.floor[i + 1] + 0.06, Math.sin(b) * (r + width)},
                     {Math.cos(b) * (r - width), s.floor[i + 1] + 0.06, Math.sin(b) * (r - width)}
                  };

                  for (int side = 0; side < 2; side++) {
                     for (int k = 0; k < 4; k++) {
                        double[] x = q[side == 0 ? k : 3 - k];
                        v.addVertex(pose, (float)x[0], (float)x[1], (float)x[2])
                           .setColor(color)
                           .setUv(0.5F, 0.5F)
                           .setOverlay(OverlayTexture.NO_OVERLAY)
                           .setLight(15728880)
                           .setNormal(pose, 0.0F, 1.0F, 0.0F);
                     }
                  }
               }
            }
         );
      }

      super.submit(s, p, n, camera);
   }

   public static final class State extends EntityRenderState {
      int kind;
      float age;
      double[] floor;
      Vec3 seed = Vec3.ZERO;
   }
}
