package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.cliente.C;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import ar.hombrosafio.compat.cliente.SubmitNodeCollector;
import ar.hombrosafio.compat.cliente.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import ar.hombrosafio.compat.cliente.RenderTypes;
import ar.hombrosafio.compat.cliente.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class GulagRaceClient {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/entity/gulag_race_ship.png");
   private static final float[][] BOXES = new float[][]{
      {0.0F, 0.0F, -4.0F, 0.0F, -9.0F, 8.0F, 4.0F, 16.0F},
      {0.0F, 32.0F, -2.5F, 4.0F, -5.0F, 5.0F, 3.0F, 6.0F},
      {0.0F, 20.0F, 4.0F, 1.0F, -2.0F, 9.0F, 2.0F, 8.0F},
      {0.0F, 20.0F, -13.0F, 1.0F, -2.0F, 9.0F, 2.0F, 8.0F},
      {40.0F, 20.0F, 11.0F, 3.0F, 3.0F, 1.0F, 5.0F, 4.0F},
      {40.0F, 20.0F, -12.0F, 3.0F, 3.0F, 1.0F, 5.0F, 4.0F},
      {48.0F, 0.0F, 3.0F, 0.5F, 7.0F, 3.0F, 3.0F, 4.0F},
      {48.0F, 0.0F, -6.0F, 0.5F, 7.0F, 3.0F, 3.0F, 4.0F},
      {48.0F, 10.0F, -1.0F, 1.0F, -12.0F, 2.0F, 2.0F, 3.0F}
   };

   public static void register() {
      EntityRendererRegistry.register(GulagRaceShip.TYPE, GulagRaceClient.Renderer::new);
   }

   private static void box(Pose pose, VertexConsumer vc, int light, float[] b, int tint) {
      float u = b[0];
      float v = b[1];
      float x0 = b[2] / 16.0F;
      float y0 = b[3] / 16.0F;
      float z0 = b[4] / 16.0F;
      float w = b[5];
      float h = b[6];
      float d = b[7];
      float x1 = x0 + w / 16.0F;
      float y1 = y0 + h / 16.0F;
      float z1 = z0 + d / 16.0F;
      float[][][] faces = new float[][][]{
         {{x1, y1, z1}, {x0, y1, z1}, {x0, y1, z0}, {x1, y1, z0}, {u + d, v, u + d + w, v + d}, {0.0F, 1.0F, 0.0F}},
         {{x1, y0, z0}, {x0, y0, z0}, {x0, y0, z1}, {x1, y0, z1}, {u + d + w, v, u + d + w + w, v + d}, {0.0F, -1.0F, 0.0F}},
         {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}, {u, v + d, u + d, v + d + h}, {-1.0F, 0.0F, 0.0F}},
         {{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}, {u + d, v + d, u + d + w, v + d + h}, {0.0F, 0.0F, -1.0F}},
         {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}, {u + d + w, v + d, u + d + w + d, v + d + h}, {1.0F, 0.0F, 0.0F}},
         {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}, {u + d + w + d, v + d, u + 2.0F * d + 2.0F * w, v + d + h}, {0.0F, 0.0F, 1.0F}}
      };

      for (float[][] f : faces) {
         float[] r = f[4];
         float[][] uv = new float[][]{{r[2], r[1]}, {r[0], r[1]}, {r[0], r[3]}, {r[2], r[3]}};

         for (int k = 0; k < 4; k++) {
            vc.addVertex(pose, f[k][0], f[k][1], f[k][2])
               .setColor(tint)
               .setUv(uv[k][0] / 64.0F, uv[k][1] / 64.0F)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(pose, f[5][0], f[5][1], f[5][2]);
         }
      }
   }

   private GulagRaceClient() {
   }

   private static final class Renderer extends EntityRenderer<GulagRaceShip, GulagRaceClient.State> {
      Renderer(Context c) {
         super(c);
         this.shadowRadius = 0.6F;
      }

      public GulagRaceClient.State createRenderState() {
         return new GulagRaceClient.State();
      }

      public void extractRenderState(GulagRaceShip e, GulagRaceClient.State s, float partial) {
         super.extractRenderState(e, s, partial);
         s.color = e.color();
         s.yaw = C.getYRot(e, partial);
         s.pitch = C.getXRot(e, partial);
         s.boost = e.boost() > 0;
      }

      public void submit(GulagRaceClient.State s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
         p.pushPose();
         p.translate(0.0, 0.05, 0.0);
         C.rotateDegrees(p, Axis.YP, 180.0F - s.yaw);
         C.rotateDegrees(p, Axis.XP, -s.pitch * 0.6F);
         int tint = 0xFF000000 | s.color;
         int light = s.lightCoords;
         n.submitCustomGeometry(p, RenderTypes.entityCutout(GulagRaceClient.TEXTURE), (pose, vc) -> {
            for (float[] b : GulagRaceClient.BOXES) {
               GulagRaceClient.box(pose, vc, light, b, tint);
            }
         });
         p.popPose();
         super.submit(s, p, n, camera);
      }
   }

   private static final class State extends EntityRenderState {
      int color;
      float yaw;
      float pitch;
      boolean boost;
   }
}
