package ar.hombrosafio.oil;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class OilPumpRenderer implements BlockEntityRenderer<OilPumpEntity, OilPumpRenderer.State> {
   private static final ResourceLocation METAL = tex("oil_metal");
   private static final ResourceLocation BRASS = tex("oil_brass");
   private static final List<OilPumpRenderer.Mesh> FRAME = frame();
   private static final List<OilPumpRenderer.Mesh> BOOM = boom();
   private static final List<OilPumpRenderer.Mesh> CRANK = crank();
   private static final OilPumpRenderer.Mesh ROD = new OilPumpRenderer.Mesh(METAL, box(-0.025F, 0.0F, -0.025F, 0.025F, 1.0F, 0.025F));

   public OilPumpRenderer(Context context) {
   }

   public OilPumpRenderer.State createRenderState() {
      return new OilPumpRenderer.State();
   }

   public boolean shouldRenderOffScreen() {
      return true;
   }

   public int getViewDistance() {
      return 96;
   }

   public void extractRenderState(OilPumpEntity e, OilPumpRenderer.State s, float partial, Vec3 camera, CrumblingOverlay overlay) {
      super.extractRenderState(e, s, partial, camera, overlay);
      s.facing = (Direction)e.getBlockState().getValue(OilPumpBlock.FACING);
      s.running = (Boolean)e.getBlockState().getValue(OilPumpBlock.RUNNING);
      s.time = (float)e.getLevel().getGameTime() + partial;
   }

   public void submit(OilPumpRenderer.State s, PoseStack p, SubmitNodeCollector nodes, CameraRenderState camera) {
      if (camera.cullFrustum == null || camera.cullFrustum.isVisible(new AABB(s.blockPos).inflate(3.0))) {
         p.pushPose();
         p.translate(0.5, 0.0, 0.5);

         p.rotateDegrees(Axis.YP, switch (s.facing) {
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
         });
         render(FRAME, p, nodes, s.lightCoords);
         float phase = s.running ? s.time * 0.075F : 0.0F;
         float angle = s.running ? (float)Math.sin(phase) * 0.18F : 0.0F;
         p.pushPose();
         p.translate(1.05, 2.35, 0.5);
         p.rotate(Axis.ZP, angle);
         render(BOOM, p, nodes, s.lightCoords);
         p.popPose();
         p.pushPose();
         p.translate(2.0, 0.9, 1.2);
         p.rotate(Axis.ZP, phase);
         render(CRANK, p, nodes, s.lightCoords);
         p.popPose();
         double headX = 1.05 - 1.27 * Math.cos(angle);
         double headY = 2.35 - 1.27 * Math.sin(angle) - 0.25;
         link(p, nodes, s.lightCoords, headX, 0.3, headX, headY, 0.5);
         double beamX = 1.05 + Math.cos(angle);
         double beamY = 2.35 + Math.sin(angle);
         double crankX = 2.0 + 0.33 * Math.cos(phase);
         double crankY = 0.9 + 0.33 * Math.sin(phase);

         for (double z : new double[]{1.2}) {
            link(p, nodes, s.lightCoords, crankX, crankY, beamX, beamY, z);
         }

         p.popPose();
      }
   }

   private static void link(PoseStack p, SubmitNodeCollector n, int light, double x, double y, double X, double Y, double z) {
      double dx = X - x;
      double dy = Y - y;
      float length = (float)Math.hypot(dx, dy);
      p.pushPose();
      p.translate(x, y, z);
      p.rotate(Axis.ZP, (float)Math.atan2(-dx, dy));
      p.scale(1.0F, length, 1.0F);
      render(List.of(ROD), p, n, light);
      p.popPose();
   }

   private static void render(List<OilPumpRenderer.Mesh> meshes, PoseStack p, SubmitNodeCollector n, int light) {
      for (OilPumpRenderer.Mesh mesh : meshes) {
         n.submitCustomGeometry(
            p,
            RenderTypes.entityCutout(mesh.texture),
            (transform, v) -> {
               for (OilPumpRenderer.Face face : mesh.faces) {
                  for (int i = 0; i < 4; i++) {
                     float[] q = face.xyz[i];
                     v.addVertex(transform, q[0], q[1], q[2])
                        .setColor(-1)
                        .setUv(i < 2 ? 0.0F : 1.0F, i != 0 && i != 3 ? 1.0F : 0.0F)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(transform, face.normal[0], face.normal[1], face.normal[2]);
                  }
               }
            }
         );
      }
   }

   private static ResourceLocation tex(String name) {
      return OilMachine.id("textures/block/" + name + ".png");
   }

   private static List<OilPumpRenderer.Mesh> frame() {
      ArrayList<OilPumpRenderer.Face> dark = new ArrayList();
      ArrayList<OilPumpRenderer.Face> brass = new ArrayList();

      for (float z : new float[]{-0.25F, 1.05F}) {
         add(dark, -0.4F, 0.06F, z, 2.4F, 0.22F, z + 0.18F);
      }

      for (float x : new float[]{-0.3F, 0.95F, 2.2F}) {
         add(dark, x, 0.0F, -0.35F, x + 0.18F, 0.12F, 1.35F);
      }

      add(dark, 1.65F, 0.22F, 0.08F, 2.35F, 0.82F, 0.92F);
      add(brass, 1.62F, 0.33F, 0.05F, 2.38F, 0.43F, 0.95F);

      for (float x = 1.72F; x < 2.3F; x += 0.12F) {
         add(dark, x, 0.48F, 0.03F, x + 0.045F, 0.72F, 0.97F);
      }

      for (float z : new float[]{0.03F, 0.83F}) {
         strut(dark, 0.25F, 0.22F, 1.05F, 2.35F, z, 0.14F, 0.14F);
         strut(dark, 1.85F, 0.22F, 1.05F, 2.35F, z, 0.14F, 0.14F);
         add(brass, 0.65F, 1.22F, z - 0.015F, 1.45F, 1.34F, z + 0.16F);
      }

      add(brass, 0.88F, 2.24F, -0.02F, 1.22F, 2.48F, 1.02F);
      add(dark, -0.3F, 0.22F, 0.3F, 0.1F, 0.42F, 0.7F);
      add(brass, -0.22F, 0.42F, 0.38F, 0.02F, 0.56F, 0.62F);

      for (float y = 0.35F; y < 1.8F; y += 0.25F) {
         add(brass, 1.6F, y, 0.97F, 1.88F, y + 0.05F, 1.02F);
      }

      strut(dark, 1.85F, 0.25F, 1.45F, 1.9F, 1.02F, 0.045F, 0.045F);
      strut(dark, 2.05F, 0.25F, 1.65F, 1.9F, 1.02F, 0.045F, 0.045F);
      add(brass, 1.75F, 0.5F, -0.01F, 2.0F, 0.7F, 0.035F);
      add(dark, 1.91F, 0.81F, 0.9F, 2.09F, 0.99F, 1.2F);
      return List.of(new OilPumpRenderer.Mesh(METAL, List.copyOf(dark)), new OilPumpRenderer.Mesh(BRASS, List.copyOf(brass)));
   }

   private static List<OilPumpRenderer.Mesh> boom() {
      ArrayList<OilPumpRenderer.Face> dark = new ArrayList();
      ArrayList<OilPumpRenderer.Face> brass = new ArrayList();
      add(dark, -1.12F, -0.075F, -0.13F, 1.25F, 0.075F, 0.13F);
      add(dark, -1.3F, -0.35F, -0.22F, -1.1F, 0.28F, 0.22F);
      add(dark, -1.4F, -0.25F, -0.22F, -1.3F, 0.22F, 0.22F);
      add(dark, -1.45F, -0.12F, -0.22F, -1.4F, 0.12F, 0.22F);
      add(brass, -1.4F, 0.12F, -0.23F, -1.12F, 0.2F, 0.23F);
      add(brass, 0.93F, -0.13F, -0.2F, 1.08F, 0.13F, 0.2F);
      add(dark, 0.95F, -0.06F, 0.13F, 1.05F, 0.06F, 0.76F);
      return List.of(new OilPumpRenderer.Mesh(METAL, List.copyOf(dark)), new OilPumpRenderer.Mesh(BRASS, List.copyOf(brass)));
   }

   private static List<OilPumpRenderer.Mesh> crank() {
      ArrayList<OilPumpRenderer.Face> dark = new ArrayList();
      ArrayList<OilPumpRenderer.Face> brass = new ArrayList();
      add(dark, -0.05F, -0.055F, -0.07F, 0.45F, 0.055F, 0.07F);
      add(brass, 0.27F, -0.22F, -0.08F, 0.62F, 0.22F, 0.08F);
      add(dark, -0.13F, -0.13F, -0.08F, 0.13F, 0.13F, 0.08F);
      return List.of(new OilPumpRenderer.Mesh(METAL, List.copyOf(dark)), new OilPumpRenderer.Mesh(BRASS, List.copyOf(brass)));
   }

   private static void strut(List<OilPumpRenderer.Face> out, float x, float y, float X, float Y, float z, float w, float depth) {
      float dx = X - x;
      float dy = Y - y;
      float len = (float)Math.hypot(dx, dy);
      float a = (float)Math.atan2(-dx, dy);

      for (OilPumpRenderer.Face f : box(-w / 2.0F, 0.0F, 0.0F, w / 2.0F, len, depth)) {
         float[][] xyz = new float[4][3];

         for (int i = 0; i < 4; i++) {
            float[] q = f.xyz[i];
            xyz[i] = new float[]{
               x + q[0] * (float)Math.cos(a) - q[1] * (float)Math.sin(a), y + q[0] * (float)Math.sin(a) + q[1] * (float)Math.cos(a), z + q[2]
            };
         }

         float[] n = f.normal;
         out.add(
            new OilPumpRenderer.Face(
               xyz, new float[]{n[0] * (float)Math.cos(a) - n[1] * (float)Math.sin(a), n[0] * (float)Math.sin(a) + n[1] * (float)Math.cos(a), n[2]}
            )
         );
      }
   }

   private static void add(List<OilPumpRenderer.Face> out, float x, float y, float z, float X, float Y, float Z) {
      out.addAll(box(x, y, z, X, Y, Z));
   }

   private static List<OilPumpRenderer.Face> box(float x, float y, float z, float X, float Y, float Z) {
      return List.of(
         new OilPumpRenderer.Face(new float[][]{{X, Y, z}, {X, y, z}, {x, y, z}, {x, Y, z}}, new float[]{0.0F, 0.0F, -1.0F}),
         new OilPumpRenderer.Face(new float[][]{{x, Y, Z}, {x, y, Z}, {X, y, Z}, {X, Y, Z}}, new float[]{0.0F, 0.0F, 1.0F}),
         new OilPumpRenderer.Face(new float[][]{{x, Y, z}, {x, y, z}, {x, y, Z}, {x, Y, Z}}, new float[]{-1.0F, 0.0F, 0.0F}),
         new OilPumpRenderer.Face(new float[][]{{X, Y, Z}, {X, y, Z}, {X, y, z}, {X, Y, z}}, new float[]{1.0F, 0.0F, 0.0F}),
         new OilPumpRenderer.Face(new float[][]{{x, Y, Z}, {X, Y, Z}, {X, Y, z}, {x, Y, z}}, new float[]{0.0F, 1.0F, 0.0F}),
         new OilPumpRenderer.Face(new float[][]{{x, y, z}, {X, y, z}, {X, y, Z}, {x, y, Z}}, new float[]{0.0F, -1.0F, 0.0F})
      );
   }

   private record Face(float[][] xyz, float[] normal) {
   }

   private record Mesh(ResourceLocation texture, List<OilPumpRenderer.Face> faces) {
   }

   public static final class State extends BlockEntityRenderState {
      Direction facing;
      float time;
      boolean running;
   }
}
