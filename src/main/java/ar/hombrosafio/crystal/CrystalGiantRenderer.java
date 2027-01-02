package ar.hombrosafio.crystal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

public final class CrystalGiantRenderer extends EntityRenderer<CrystalGiant, CrystalGiantRenderer.State> {
   private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/entity/crystal_giant.png");
   private static final float BASE = -6.0F;
   private static final float SHOULDER = 17.0F;
   private static final float APEX = 27.0F;

   public CrystalGiantRenderer(Context c) {
      super(c);
      this.shadowRadius = 0.0F;
   }

   public CrystalGiantRenderer.State createRenderState() {
      return new CrystalGiantRenderer.State();
   }

   protected AABB getBoundingBoxForCulling(CrystalGiant e, float partial) {
      return e.getBoundingBox().inflate(12.0);
   }

   public void extractRenderState(CrystalGiant e, CrystalGiantRenderer.State s, float partial) {
      super.extractRenderState(e, s, partial);
      s.rgb = e.color().rgb;
      s.seed = e.seed();
      s.lean = e.lean();
      s.yaw = e.getYRot();
      s.age = e.tickCount + partial;
   }

   public void submit(CrystalGiantRenderer.State s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
      p.pushPose();
      p.rotate(CrystalGiantShape.rotation(s.yaw, s.lean));
      CrystalGiantRenderer.Shape shape = new CrystalGiantRenderer.Shape(CrystalGiantShape.of(s.seed));
      n.submitCustomGeometry(p, RenderTypes.entityTranslucentEmissive(SKIN), (pose, v) -> shape.draw(pose, v, 1.0F, s.rgb, 0.94F, true));
      p.popPose();
      super.submit(s, p, n, camera);
   }

   private record Shape(CrystalGiantShape g) {
      private Vector3f corner(int i, float y, float scale) {
         return this.g.corner(i, y, scale);
      }

      void draw(Pose pose, VertexConsumer v, float scale, int rgb, float alpha, boolean shaded) {
         Vector3f apex = new Vector3f(this.g.apexX() * scale, -6.0F + 33.0F * (scale < 1.0F ? 0.9F : 1.0F), this.g.apexZ() * scale);
         float shoulder = -6.0F + 23.0F * (scale < 1.0F ? 0.92F : 1.0F);

         for (int i = 0; i < 6; i++) {
            Vector3f b0 = this.corner(i, -6.0F, scale);
            Vector3f b1 = this.corner(i + 1, -6.0F, scale);
            Vector3f s0 = this.corner(i, shoulder, scale * 0.9F);
            Vector3f s1 = this.corner(i + 1, shoulder, scale * 0.9F);
            quad(pose, v, b0, b1, s1, s0, rgb, alpha, shaded, 0.0F, 0.7F);
            quad(pose, v, s0, s1, apex, apex, rgb, alpha, shaded, 0.7F, 1.0F);
         }
      }

      private static void quad(
         Pose pose, VertexConsumer v, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int rgb, float alpha, boolean shaded, float v0, float v1
      ) {
         Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(d.equals(c) ? c : d).sub(a));
         if (normal.lengthSquared() < 1.0E-6F) {
            normal = new Vector3f(c).sub(a).cross(new Vector3f(b).sub(a));
         }

         Vector3f out = new Vector3f(a).add(b).add(c).add(d).mul(0.25F);
         out.y = 0.0F;
         boolean flip = normal.dot(out) < 0.0F;
         if (flip) {
            normal.negate();
         }

         normal.normalize();
         float light = shaded ? Math.clamp(0.82F + 0.3F * normal.dot(new Vector3f(-0.55F, 0.45F, -0.7F).normalize()) + 0.15F * normal.y, 0.55F, 1.1F) : 1.0F;
         int alphaBits = Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24;
         int low = alphaBits | color(rgb, light * (v0 < 0.1F ? 0.72F : 1.0F));
         int high = alphaBits | color(rgb, light);
         if (flip) {
            vertex(pose, v, a, 0.0F, v1, low, normal);
            vertex(pose, v, d, 0.0F, v0, high, normal);
            vertex(pose, v, c, 1.0F, v0, high, normal);
            vertex(pose, v, b, 1.0F, v1, low, normal);
         } else {
            vertex(pose, v, a, 0.0F, v1, low, normal);
            vertex(pose, v, b, 1.0F, v1, low, normal);
            vertex(pose, v, c, 1.0F, v0, high, normal);
            vertex(pose, v, d, 0.0F, v0, high, normal);
         }
      }

      private static int color(int rgb, float k) {
         float r = (rgb >> 16 & 0xFF) * k;
         float g = (rgb >> 8 & 0xFF) * k;
         float b = (rgb & 0xFF) * k;
         float gray = (r + g + b) / 3.0F;
         return channel(r, gray) << 16 | channel(g, gray) << 8 | channel(b, gray);
      }

      private static int channel(float c, float gray) {
         return Math.clamp(Math.round(gray + (c - gray) * 1.5F), 0, 255);
      }

      private static void vertex(Pose pose, VertexConsumer v, Vector3f p, float u, float w, int color, Vector3f n) {
         v.addVertex(pose, p.x, p.y, p.z).setColor(color).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, n.x, n.y, n.z);
      }
   }

   public static final class State extends EntityRenderState {
      int rgb;
      int seed;
      float lean;
      float yaw;
      float age;
   }
}
