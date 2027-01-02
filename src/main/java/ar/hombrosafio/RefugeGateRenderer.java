package ar.hombrosafio;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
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
import net.minecraft.world.phys.Vec3;

public final class RefugeGateRenderer implements BlockEntityRenderer<RefugeGateEntity, RefugeGateRenderer.State> {
   private static final List<RefugeGateRenderer.Mesh> LEAF = create();

   public RefugeGateRenderer(Context context) {
   }

   public RefugeGateRenderer.State createRenderState() {
      return new RefugeGateRenderer.State();
   }

   public boolean shouldRenderOffScreen() {
      return true;
   }

   public int getViewDistance() {
      return 256;
   }

   public void extractRenderState(RefugeGateEntity entity, RefugeGateRenderer.State state, float partial, Vec3 camera, CrumblingOverlay overlay) {
      super.extractRenderState(entity, state, partial, camera, overlay);
      state.closure = entity.closure(partial);
      state.yaw = entity.yaw();
   }

   public void submit(RefugeGateRenderer.State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
      pose.pushPose();
      pose.rotateDegrees(Axis.YP, state.yaw);
      int light = state.lightCoords;

      for (int side = 0; side < 2; side++) {
         pose.pushPose();
         pose.translate(side == 0 ? 1.0 : 17.0, 0.0, 0.5);
         pose.rotateDegrees(Axis.YP, (side == 0 ? 1 : -1) * 90 * (1.0F - state.closure));
         if (side == 1) {
            pose.scale(-1.0F, 1.0F, 1.0F);
         }

         for (RefugeGateRenderer.Mesh mesh : LEAF) {
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(mesh.texture()), (transform, v) -> draw(mesh.faces(), transform, v, light));
         }

         pose.popPose();
      }

      pose.popPose();
   }

   private static void draw(List<RefugeGateRenderer.Quad> faces, Pose pose, VertexConsumer v, int light) {
      for (RefugeGateRenderer.Quad q : faces) {
         for (int i = 0; i < 4; i++) {
            float[] p = q.xyz()[i];
            float u = i != 0 && i != 1 ? 1.0F : 0.0F;
            float w = i != 0 && i != 3 ? 1.0F : 0.0F;
            v.addVertex(pose, p[0], p[1], p[2])
               .setColor(-1)
               .setUv(u, w)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(pose, q.direction().getStepX(), q.direction().getStepY(), q.direction().getStepZ());
         }
      }
   }

   private static List<RefugeGateRenderer.Mesh> create() {
      ArrayList<RefugeGateRenderer.Quad> dark = new ArrayList();
      ArrayList<RefugeGateRenderer.Quad> iron = new ArrayList();
      ArrayList<RefugeGateRenderer.Quad> carving = new ArrayList();
      cube(dark, 0.03F, 0.03F, -0.34F, 7.97F, 17.97F, 0.34F);
      cube(iron, 0.05F, 0.0F, -0.48F, 0.4F, 18.0F, 0.48F);
      cube(iron, 7.6F, 0.0F, -0.48F, 7.95F, 18.0F, 0.48F);

      for (int y : new int[]{0, 4, 9, 14, 17}) {
         cube(iron, 0.4F, y, -0.46F, 7.6F, y + 0.45F, 0.46F);
      }

      for (int y : new int[]{1, 5, 10, 15}) {
         for (int x : new int[]{1, 4}) {
            cube(carving, x, y, -0.43F, x + 2.6F, Math.min(17.5F, y + 2.7F), -0.34F);
            cube(carving, x, y, 0.34F, x + 2.6F, Math.min(17.5F, y + 2.7F), 0.43F);
         }
      }

      for (int y = 1; y < 17; y += 3) {
         cube(iron, 0.55F, y, -0.6F, 1.05F, y + 0.45F, -0.46F);
         cube(iron, 0.55F, y, -0.6F, 0.8F, y + 1.3F, -0.46F);
         cube(iron, 6.9F, y + 1, -0.6F, 7.4F, y + 1.45F, -0.46F);
         cube(iron, 7.15F, y + 0.2F, -0.6F, 7.4F, y + 1.45F, -0.46F);
         cube(carving, -0.15F, y, -0.6F, 0.5F, y + 0.8F, 0.6F);
      }

      cube(iron, 6.75F, 7.6F, -0.8F, 7.15F, 10.4F, -0.5F);
      return List.of(
         new RefugeGateRenderer.Mesh(texture("polished_deepslate"), List.copyOf(dark)),
         new RefugeGateRenderer.Mesh(texture("iron_block"), List.copyOf(iron)),
         new RefugeGateRenderer.Mesh(texture("chiseled_stone_bricks"), List.copyOf(carving))
      );
   }

   private static ResourceLocation texture(String name) {
      return ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/" + name + ".png");
   }

   private static void cube(List<RefugeGateRenderer.Quad> out, float x, float y, float z, float X, float Y, float Z) {
      for (float a = x; a < X; a++) {
         for (float b = y; b < Y; b++) {
            float A = Math.min(X, a + 1.0F);
            float B = Math.min(Y, b + 1.0F);
            out.add(new RefugeGateRenderer.Quad(new float[][]{{A, B, z}, {A, b, z}, {a, b, z}, {a, B, z}}, Direction.NORTH));
            out.add(new RefugeGateRenderer.Quad(new float[][]{{a, B, Z}, {a, b, Z}, {A, b, Z}, {A, B, Z}}, Direction.SOUTH));
         }
      }

      out.add(new RefugeGateRenderer.Quad(new float[][]{{x, Y, z}, {x, y, z}, {x, y, Z}, {x, Y, Z}}, Direction.WEST));
      out.add(new RefugeGateRenderer.Quad(new float[][]{{X, Y, Z}, {X, y, Z}, {X, y, z}, {X, Y, z}}, Direction.EAST));
      out.add(new RefugeGateRenderer.Quad(new float[][]{{x, Y, Z}, {X, Y, Z}, {X, Y, z}, {x, Y, z}}, Direction.UP));
      out.add(new RefugeGateRenderer.Quad(new float[][]{{x, y, z}, {X, y, z}, {X, y, Z}, {x, y, Z}}, Direction.DOWN));
   }

   private record Mesh(ResourceLocation texture, List<RefugeGateRenderer.Quad> faces) {
   }

   private record Quad(float[][] xyz, Direction direction) {
   }

   public static final class State extends BlockEntityRenderState {
      float closure;
      float yaw;
   }
}
