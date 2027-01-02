package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.C;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ar.hombrosafio.compat.cliente.BlendFunction;
import ar.hombrosafio.compat.cliente.ColorTargetState;
import ar.hombrosafio.compat.cliente.CompareOp;
import ar.hombrosafio.compat.cliente.DepthStencilState;
import ar.hombrosafio.compat.cliente.PrimitiveTopology;
import ar.hombrosafio.compat.cliente.RenderPipeline;
import ar.hombrosafio.compat.cliente.RenderPipeline.Snippet;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import ar.hombrosafio.compat.cliente.RenderPipelines;
import ar.hombrosafio.compat.cliente.SubmitNodeCollector;
import ar.hombrosafio.compat.cliente.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import ar.hombrosafio.compat.cliente.OitPipelineSet;
import ar.hombrosafio.compat.cliente.RenderSetup;
import net.minecraft.client.renderer.RenderType;
import ar.hombrosafio.compat.cliente.CameraRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MeteorClient {
   public static final RenderPipeline CORE_PIPELINE = RenderPipeline.builder(new Snippet[]{RenderPipelines.MATRICES_FOG_SNIPPET})
      .withLocation(id("pipeline/meteor_core"))
      .withVertexShader(id("core/meteor_core"))
      .withFragmentShader(id("core/meteor_core"))
      .withColorTargetState(ColorTargetState.DEFAULT)
      .withDepthStencilState(DepthStencilState.DEFAULT)
      .withCull(true)
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();
   private static final Snippet TRAIL_SNIPPET = RenderPipeline.builder(new Snippet[]{RenderPipelines.MATRICES_FOG_SNIPPET})
      .withVertexShader(id("core/meteor_trail"))
      .withFragmentShader(id("core/meteor_trail"))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .buildSnippet();
   public static final RenderPipeline TRAIL_PIPELINE = RenderPipeline.builder(new Snippet[]{TRAIL_SNIPPET})
      .withLocation(id("pipeline/meteor_trail"))
      .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
      .build();
   public static final OitPipelineSet OIT_TRAIL = OitPipelineSet.builder(
         "hombrosafio_meteor_trail", RenderPipeline.builder(new Snippet[]{TRAIL_SNIPPET}).withShaderDefine("OIT_ADDITIVE")
      )
      .build();
   public static final RenderType CORE_TYPE = ar.hombrosafio.compat.cliente.RenderTypes26.create("hombrosafio_meteor_core", RenderSetup.builder(CORE_PIPELINE).createRenderSetup());
   public static final RenderType TRAIL_TYPE = ar.hombrosafio.compat.cliente.RenderTypes26.create(
      "hombrosafio_meteor_trail", RenderSetup.builder(TRAIL_PIPELINE).setOitPipelines(OIT_TRAIL).createRenderSetup()
   );

   private MeteorClient() {
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static void register() {
      EntityRendererRegistry.register(MeteorShower.TYPE, MeteorClient.MeteorRenderer::new);
   }

   private static final class MeteorRenderer extends EntityRenderer<MeteorEntity, MeteorClient.MeteorState> {
      private static final int ROWS = 10;
      private static final int COLS = 14;
      private static final int DOME_ROWS = 8;
      private static final int DOME_COLS = 12;
      private static final Vec3[][] CORE_UNIT = buildSphereTable(10, 14, Math.PI);
      private static final Vec3[][] DOME_UNIT = buildSphereTable(8, 12, 1.727876F);
      private static final double[] TRAIL_COS = new double[3];
      private static final double[] TRAIL_SIN = new double[3];

      private static Vec3[][] buildSphereTable(int rows, int cols, double maxTheta) {
         Vec3[][] table = new Vec3[rows + 1][cols + 1];

         for (int y = 0; y <= rows; y++) {
            double theta = maxTheta * y / rows;
            double sinT = Math.sin(theta);
            double cosT = Math.cos(theta);

            for (int x = 0; x <= cols; x++) {
               double phi = (Math.PI * 2) * x / cols;
               table[y][x] = new Vec3(sinT * Math.cos(phi), cosT, sinT * Math.sin(phi));
            }
         }

         return table;
      }

      MeteorRenderer(Context context) {
         super(context);
         this.shadowRadius = 0.0F;
      }

      public MeteorClient.MeteorState createRenderState() {
         return new MeteorClient.MeteorState();
      }

      protected AABB getBoundingBoxForCulling(MeteorEntity entity, float partial) {
         return entity.getBoundingBox().inflate(140.0);
      }

      public void extractRenderState(MeteorEntity entity, MeteorClient.MeteorState state, float partial) {
         super.extractRenderState(entity, state, partial);
         state.flightDir = entity.flightDirection();
         state.targetOffset = entity.target().subtract(entity.getPosition(partial));
         state.progress = entity.flightProgress(partial);
         state.size = entity.meteorSize();
         state.seed = entity.seed();
         state.impactAge = entity.impactAge();
         state.age = entity.tickCount + partial;
         state.partial = partial;
      }

      public void submit(MeteorClient.MeteorState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
         if (state.impactAge < 0) {
            submitCore(state, poseStack, collector);
            submitFlightTrail(state, poseStack, collector, camera);
         } else {
            submitImpactShockwave(state, poseStack, collector);
         }

         super.submit(state, poseStack, collector, camera);
      }

      private static void submitCore(MeteorClient.MeteorState state, PoseStack poseStack, SubmitNodeCollector collector) {
         float size = state.size;
         float seed = state.seed;
         float spinY = state.age * 0.11F + seed * 3.1F;
         float spinX = state.age * 0.07F + seed * 1.7F;
         double cy = Math.cos(spinY);
         double sy = Math.sin(spinY);
         double cx = Math.cos(spinX);
         double sx = Math.sin(spinX);
         float spinPhase = (state.age * 0.02F % 1.0F + 1.0F) % 1.0F;
         float heat = 0.35F + 0.65F * state.progress;
         float sizeNorm = Mth.clamp(size / 2.5F, 0.0F, 1.0F);
         float seedUv = seed % 1000.0F * 0.001F;
         Vec3 flightDir = state.flightDir;
         int vRows = 11;
         int vCols = 15;
         float[] px = new float[vRows * vCols];
         float[] py = new float[vRows * vCols];
         float[] pz = new float[vRows * vCols];
         float[] nx = new float[vRows * vCols];
         float[] ny = new float[vRows * vCols];
         float[] nz = new float[vRows * vCols];
         float[] reentryArr = new float[vRows * vCols];

         for (int y = 0; y <= 10; y++) {
            for (int x = 0; x <= 14; x++) {
               Vec3 d = CORE_UNIT[y][x];
               double disp = rockDisplacement(d, seed);
               double x1 = d.x * cy + d.z * sy;
               double z1 = -d.x * sy + d.z * cy;
               double y2 = d.y * cx - z1 * sx;
               double z2 = d.y * sx + z1 * cx;
               double radius = 0.95 * size * disp;
               int idx = y * vCols + x;
               px[idx] = (float)(x1 * radius);
               py[idx] = (float)(y2 * radius);
               pz[idx] = (float)(z2 * radius);
               nx[idx] = (float)x1;
               ny[idx] = (float)y2;
               nz[idx] = (float)z2;
               reentryArr[idx] = (float)Mth.clamp(x1 * flightDir.x + y2 * flightDir.y + z2 * flightDir.z, -1.0, 1.0);
            }
         }

         collector.submitCustomGeometry(poseStack, MeteorClient.CORE_TYPE, (pose, vc) -> {
            for (int yx = 0; yx < 10; yx++) {
               int r0 = yx * vCols;
               int r1 = (yx + 1) * vCols;

               for (int xx = 0; xx < 14; xx++) {
                  int i00 = r0 + xx;
                  int i01 = r0 + xx + 1;
                  int i11 = r1 + xx + 1;
                  int i10 = r1 + xx;
                  emitCoreVertex(pose, vc, px[i00], py[i00], pz[i00], reentryArr[i00], seedUv, spinPhase, heat, sizeNorm, nx[i00], ny[i00], nz[i00]);
                  emitCoreVertex(pose, vc, px[i01], py[i01], pz[i01], reentryArr[i01], seedUv, spinPhase, heat, sizeNorm, nx[i01], ny[i01], nz[i01]);
                  emitCoreVertex(pose, vc, px[i11], py[i11], pz[i11], reentryArr[i11], seedUv, spinPhase, heat, sizeNorm, nx[i11], ny[i11], nz[i11]);
                  emitCoreVertex(pose, vc, px[i10], py[i10], pz[i10], reentryArr[i10], seedUv, spinPhase, heat, sizeNorm, nx[i10], ny[i10], nz[i10]);
               }
            }
         });
      }

      private static void emitCoreVertex(
         Pose pose,
         VertexConsumer vc,
         float x,
         float y,
         float z,
         float reentry,
         float seedUv,
         float spinPhase,
         float heat,
         float sizeNorm,
         float nx,
         float ny,
         float nz
      ) {
         vc.addVertex(pose, x, y, z).setUv(reentry, seedUv).setColor(spinPhase, heat, sizeNorm, 1.0F).setNormal(pose, nx, ny, nz);
      }

      private static double rockDisplacement(Vec3 d, float seed) {
         double n1 = Math.sin(d.x * 3.7 + seed * 1.13) * Math.cos(d.y * 4.1 - seed * 0.71) * Math.sin(d.z * 3.3 + seed * 1.91);
         double n2 = Math.sin(d.x * 7.9 - d.z * 6.3 + seed * 2.3) * Math.cos(d.y * 7.1 + d.x * 5.1);
         return 1.0 + 0.17 * n1 + 0.08 * n2;
      }

      private static void submitFlightTrail(MeteorClient.MeteorState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
         float size = state.size;
         float seedFrac = state.seed % 100.0F * 0.01F;
         Vec3 flightDir = state.flightDir;
         Vec3 back = flightDir.scale(-1.0);
         Vec3 side = back.cross(Math.abs(back.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 up = side.cross(back).normalize();
         Vec3 headPos = flightDir.scale(0.85 * size);
         Vec3 tailPos = back.scale(22.0 * size);
         double headHalf = 1.2 * size;
         double tailHalf = 0.25 * size;
         collector.submitCustomGeometry(
            poseStack,
            MeteorClient.TRAIL_TYPE,
            (pose, vc) -> {
               for (int k = 0; k < 3; k++) {
                  Vec3 radial = side.scale(TRAIL_COS[k]).add(up.scale(TRAIL_SIN[k]));
                  Vec3 hw = radial.scale(headHalf);
                  Vec3 tw = radial.scale(tailHalf);
                  trailQuad(pose, vc, headPos.subtract(hw), headPos.add(hw), tailPos.add(tw), tailPos.subtract(tw), 0.0F, state.progress, seedFrac, 0.95F);
               }

               double targetRadius = 4.5 * size;
               Vec3 center = state.targetOffset.add(0.0, 0.16, 0.0);
               trailQuad(
                  pose,
                  vc,
                  center.add(-targetRadius, 0.0, -targetRadius),
                  center.add(targetRadius, 0.0, -targetRadius),
                  center.add(targetRadius, 0.0, targetRadius),
                  center.add(-targetRadius, 0.0, targetRadius),
                  0.5F,
                  state.progress,
                  seedFrac,
                  0.9F
               );
            }
         );
         poseStack.pushPose();
         Vec3 comaCenter = flightDir.scale(0.35 * size);
         poseStack.translate(comaCenter.x, comaCenter.y, comaCenter.z);
         C.rotate(poseStack, camera.orientation);
         float haloHalf = 2.4F * size;
         collector.submitCustomGeometry(
            poseStack,
            MeteorClient.TRAIL_TYPE,
            (pose, vc) -> trailQuad(
               pose,
               vc,
               new Vec3(-haloHalf, -haloHalf, 0.0),
               new Vec3(-haloHalf, haloHalf, 0.0),
               new Vec3(haloHalf, haloHalf, 0.0),
               new Vec3(haloHalf, -haloHalf, 0.0),
               0.22F,
               state.progress,
               seedFrac,
               0.95F
            )
         );
         poseStack.popPose();
      }

      private static void submitImpactShockwave(MeteorClient.MeteorState state, PoseStack poseStack, SubmitNodeCollector collector) {
         float raw = Mth.clamp((state.impactAge + state.partial) / 24.0F, 0.0F, 1.0F);
         float eased = 1.0F - (float)Math.pow(1.0F - raw, 3.0);
         float size = state.size;
         float seedFrac = state.seed % 100.0F * 0.01F;
         float domeRadius = Mth.lerp(eased, 1.5F * size, 11.5F * size);
         double ringRadius = Mth.lerp(eased, 2.0 * size, 12.5 * size);
         float alpha = 1.0F - raw;
         collector.submitCustomGeometry(
            poseStack,
            MeteorClient.TRAIL_TYPE,
            (pose, vc) -> {
               trailQuad(
                  pose,
                  vc,
                  new Vec3(-ringRadius, 0.15, -ringRadius),
                  new Vec3(ringRadius, 0.15, -ringRadius),
                  new Vec3(ringRadius, 0.15, ringRadius),
                  new Vec3(-ringRadius, 0.15, ringRadius),
                  0.8F,
                  raw,
                  seedFrac,
                  alpha
               );

               for (int y = 0; y < 8; y++) {
                  float v0 = y / 8.0F;
                  float v1 = (y + 1) / 8.0F;

                  for (int x = 0; x < 12; x++) {
                     float u0 = x / 12.0F;
                     float u1 = (x + 1) / 12.0F;
                     Vec3 a = DOME_UNIT[y][x];
                     Vec3 b = DOME_UNIT[y][x + 1];
                     Vec3 c = DOME_UNIT[y + 1][x + 1];
                     Vec3 d = DOME_UNIT[y + 1][x];
                     vc.addVertex(pose, (float)(a.x * domeRadius), (float)(a.y * domeRadius), (float)(a.z * domeRadius))
                        .setUv(u0, v0)
                        .setColor(1.0F, raw, seedFrac, alpha);
                     vc.addVertex(pose, (float)(b.x * domeRadius), (float)(b.y * domeRadius), (float)(b.z * domeRadius))
                        .setUv(u1, v0)
                        .setColor(1.0F, raw, seedFrac, alpha);
                     vc.addVertex(pose, (float)(c.x * domeRadius), (float)(c.y * domeRadius), (float)(c.z * domeRadius))
                        .setUv(u1, v1)
                        .setColor(1.0F, raw, seedFrac, alpha);
                     vc.addVertex(pose, (float)(d.x * domeRadius), (float)(d.y * domeRadius), (float)(d.z * domeRadius))
                        .setUv(u0, v1)
                        .setColor(1.0F, raw, seedFrac, alpha);
                  }
               }
            }
         );
      }

      private static void trailQuad(Pose pose, VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float mode, float prog, float seed, float alpha) {
         vc.addVertex(pose, (float)a.x, (float)a.y, (float)a.z).setUv(0.0F, 0.0F).setColor(mode, prog, seed, alpha);
         vc.addVertex(pose, (float)b.x, (float)b.y, (float)b.z).setUv(1.0F, 0.0F).setColor(mode, prog, seed, alpha);
         vc.addVertex(pose, (float)c.x, (float)c.y, (float)c.z).setUv(1.0F, 1.0F).setColor(mode, prog, seed, alpha);
         vc.addVertex(pose, (float)d.x, (float)d.y, (float)d.z).setUv(0.0F, 1.0F).setColor(mode, prog, seed, alpha);
      }

      static {
         for (int k = 0; k < 3; k++) {
            double angle = k * Math.PI / 3.0;
            TRAIL_COS[k] = Math.cos(angle);
            TRAIL_SIN[k] = Math.sin(angle);
         }
      }
   }

   private static final class MeteorState extends EntityRenderState {
      Vec3 flightDir = new Vec3(0.0, -1.0, 0.0);
      Vec3 targetOffset = Vec3.ZERO;
      float progress;
      float size = 1.25F;
      float seed;
      int impactAge = -1;
      float age;
      float partial;
   }
}
