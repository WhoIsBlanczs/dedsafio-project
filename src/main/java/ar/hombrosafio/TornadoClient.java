package ar.hombrosafio;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

public final class TornadoClient {
   private static final Snippet VORTEX_SNIPPET = RenderPipeline.builder(new Snippet[]{RenderPipelines.MATRICES_FOG_SNIPPET})
      .withVertexShader(id("core/tornado_vortex"))
      .withFragmentShader(id("core/tornado_vortex"))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .buildSnippet();
   public static final RenderPipeline VORTEX_PIPELINE = RenderPipeline.builder(new Snippet[]{VORTEX_SNIPPET})
      .withLocation(id("pipeline/tornado_vortex"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final OitPipelineSet OIT_VORTEX = OitPipelineSet.builder("hombrosafio_tornado_vortex", RenderPipeline.builder(new Snippet[]{VORTEX_SNIPPET}))
      .build();
   public static final RenderType VORTEX_TYPE = RenderType.create(
      "hombrosafio_tornado_vortex", RenderSetup.builder(VORTEX_PIPELINE).setOitPipelines(OIT_VORTEX).createRenderSetup()
   );

   private TornadoClient() {
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static void register() {
      EntityRendererRegistry.register(TornadoEvent.TYPE, TornadoClient.TornadoRenderer::new);
   }

   private static final class TornadoRenderer extends EntityRenderer<TornadoEntity, TornadoClient.TornadoState> {
      private static final int INNER_RINGS = 12;
      private static final int OUTER_RINGS = 10;
      private static final int SKIRT_RINGS = 4;
      private static final int SIDES = 18;
      private static final int DEBRIS_COUNT = 18;
      private static final double[] COS = new double[19];
      private static final double[] SIN = new double[19];

      TornadoRenderer(Context ctx) {
         super(ctx);
      }

      public TornadoClient.TornadoState createRenderState() {
         return new TornadoClient.TornadoState();
      }

      protected AABB getBoundingBoxForCulling(TornadoEntity entity, float partial) {
         return entity.getBoundingBox().inflate(120.0, 80.0, 120.0);
      }

      public void extractRenderState(TornadoEntity entity, TornadoClient.TornadoState state, float partial) {
         super.extractRenderState(entity, state, partial);
         state.scale = entity.tornadoScale();
         state.seed = entity.seed();
         state.intensity = entity.intensity();
         state.age = entity.tickCount + partial;
      }

      public void submit(TornadoClient.TornadoState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
         float scale = state.scale;
         float intensity = state.intensity;
         float seedFrac = state.seed % 100.0F * 0.01F;
         float radiusScale = scale * (0.55F + 0.45F * intensity);
         float heightScale = scale * (0.7F + 0.3F * intensity);
         float height = 64.0F * heightScale;
         collector.submitCustomGeometry(poseStack, TornadoClient.VORTEX_TYPE, (pose, vc) -> {
            emitConeShell(pose, vc, 12, height, radiusScale * 0.78F, 0.12F, intensity, seedFrac, 0.94F);
            emitConeShell(pose, vc, 10, height * 1.02F, radiusScale * 1.22F, 0.45F, intensity, seedFrac, 0.68F);
            emitSkirtShell(pose, vc, radiusScale, 0.72F, intensity, seedFrac, 0.8F);
            emitDebris(pose, vc, state.age, state.seed, seedFrac, intensity, heightScale, radiusScale);
         });
         super.submit(state, poseStack, collector, camera);
      }

      private static float funnelProfile(float h) {
         return 3.2F + 16.5F * (float)Math.pow(h, 1.75);
      }

      private static void emitConeShell(
         Pose pose, VertexConsumer vc, int rings, float height, float radiusMul, float mode, float intensity, float seedFrac, float alpha
      ) {
         for (int y = 0; y < rings; y++) {
            float h0 = (float)y / rings;
            float h1 = (float)(y + 1) / rings;
            float py0 = h0 * height;
            float py1 = h1 * height;
            float r0 = funnelProfile(h0) * radiusMul;
            float r1 = funnelProfile(h1) * radiusMul;

            for (int x = 0; x < 18; x++) {
               float u0 = x / 18.0F;
               float u1 = (x + 1) / 18.0F;
               double c0 = COS[x];
               double s0 = SIN[x];
               double c1 = COS[x + 1];
               double s1 = SIN[x + 1];
               vortexVertex(pose, vc, (float)(c0 * r0), py0, (float)(s0 * r0), u0, h0, mode, intensity, seedFrac, alpha);
               vortexVertex(pose, vc, (float)(c1 * r0), py0, (float)(s1 * r0), u1, h0, mode, intensity, seedFrac, alpha);
               vortexVertex(pose, vc, (float)(c1 * r1), py1, (float)(s1 * r1), u1, h1, mode, intensity, seedFrac, alpha);
               vortexVertex(pose, vc, (float)(c0 * r1), py1, (float)(s0 * r1), u0, h1, mode, intensity, seedFrac, alpha);
            }
         }
      }

      private static void emitSkirtShell(Pose pose, VertexConsumer vc, float radiusMul, float mode, float intensity, float seedFrac, float alpha) {
         for (int y = 0; y < 4; y++) {
            float h0 = y / 4.0F;
            float h1 = (y + 1) / 4.0F;
            float py0 = 0.18F + h0 * 5.4F;
            float py1 = 0.18F + h1 * 5.4F;
            float r0 = (12.0F - 8.6F * (float)Math.pow(h0, 0.72)) * radiusMul;
            float r1 = (12.0F - 8.6F * (float)Math.pow(h1, 0.72)) * radiusMul;

            for (int x = 0; x < 18; x++) {
               float u0 = x / 18.0F;
               float u1 = (x + 1) / 18.0F;
               double c0 = COS[x];
               double s0 = SIN[x];
               double c1 = COS[x + 1];
               double s1 = SIN[x + 1];
               vortexVertex(pose, vc, (float)(c0 * r0), py0, (float)(s0 * r0), u0, h0, mode, intensity, seedFrac, alpha);
               vortexVertex(pose, vc, (float)(c1 * r0), py0, (float)(s1 * r0), u1, h0, mode, intensity, seedFrac, alpha);
               vortexVertex(pose, vc, (float)(c1 * r1), py1, (float)(s1 * r1), u1, h1, mode, intensity, seedFrac, alpha);
               vortexVertex(pose, vc, (float)(c0 * r1), py1, (float)(s0 * r1), u0, h1, mode, intensity, seedFrac, alpha);
            }
         }
      }

      private static void emitDebris(Pose pose, VertexConsumer vc, float age, float seed, float seedFrac, float intensity, float heightScale, float radiusScale) {
         for (int i = 0; i < 18; i++) {
            float frac = i / 18.0F;
            float h = 0.04F + (frac + age * 0.0085F + seed * 0.13F) % 0.68F;
            double orbitAng = i * 2.399963 + age * (0.26 - h * 0.11) + seed * 1.7;
            double radius = (funnelProfile(h) * 1.05F + i % 3 * 0.95F) * radiusScale;
            double cx = Math.cos(orbitAng) * radius;
            double cy = h * 64.0F * heightScale;
            double cz = Math.sin(orbitAng) * radius;
            double spin = age * 0.35 + i;
            double cs = Math.cos(spin);
            double sn = Math.sin(spin);
            double tx = -Math.sin(orbitAng);
            double tz = Math.cos(orbitAng);
            float half = (0.48F + i % 3 * 0.24F) * radiusScale;
            float wx = (float)(tx * cs * half);
            float wy = (float)(sn * half);
            float wz = (float)(tz * cs * half);
            float vx = (float)(-tx * sn * half + Math.cos(orbitAng) * half * 0.35);
            float vy = (float)(cs * half);
            float vz = (float)(-tz * sn * half + Math.sin(orbitAng) * half * 0.35);
            float pSeed = (seedFrac + i * 0.07F) % 1.0F;
            vortexVertex(pose, vc, (float)cx - wx - vx, (float)cy - wy - vy, (float)cz - wz - vz, 0.0F, 0.0F, 0.95F, intensity, pSeed, 0.95F);
            vortexVertex(pose, vc, (float)cx + wx - vx, (float)cy + wy - vy, (float)cz + wz - vz, 1.0F, 0.0F, 0.95F, intensity, pSeed, 0.95F);
            vortexVertex(pose, vc, (float)cx + wx + vx, (float)cy + wy + vy, (float)cz + wz + vz, 1.0F, 1.0F, 0.95F, intensity, pSeed, 0.95F);
            vortexVertex(pose, vc, (float)cx - wx + vx, (float)cy - wy + vy, (float)cz - wz + vz, 0.0F, 1.0F, 0.95F, intensity, pSeed, 0.95F);
         }
      }

      private static void vortexVertex(
         Pose pose, VertexConsumer vc, float x, float y, float z, float u, float v, float mode, float intensity, float seedFrac, float alpha
      ) {
         vc.addVertex(pose, x, y, z).setUv(u, v).setColor(mode, intensity, seedFrac, alpha);
      }

      static {
         for (int x = 0; x <= 18; x++) {
            double ang = (Math.PI * 2) * x / 18.0;
            COS[x] = Math.cos(ang);
            SIN[x] = Math.sin(ang);
         }
      }
   }

   private static final class TornadoState extends EntityRenderState {
      float scale = 1.0F;
      float seed;
      float intensity = 1.0F;
      float age;
   }
}
