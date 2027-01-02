package ar.hombrosafio.missions;

import ar.hombrosafio.space.OrbitSkyRenderer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class MissionPedestalClient {
   public static final RenderPipeline SKY_PIPELINE = RenderPipeline.builder(new Snippet[0])
      .withBindGroupLayout(BindGroupLayouts.GLOBALS)
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withLocation(id("pipeline/mission_pedestal_sky"))
      .withVertexShader(id("core/orbit_sky"))
      .withFragmentShader(id("core/mission_pedestal_sky"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();
   private static final Snippet FX_SNIPPET = RenderPipeline.builder(new Snippet[]{RenderPipelines.MATRICES_FOG_SNIPPET})
      .withVertexShader(id("core/ritual_fx"))
      .withFragmentShader(id("core/mission_pedestal_fx"))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .buildSnippet();
   public static final RenderPipeline FX_ADDITIVE_PIPELINE = RenderPipeline.builder(new Snippet[]{FX_SNIPPET})
      .withShaderDefine("OIT_ADDITIVE")
      .withLocation(id("pipeline/mission_pedestal_fx_additive"))
      .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
      .build();
   public static final OitPipelineSet OIT_ADDITIVE = OitPipelineSet.builder(
         "hombrosafio_pedestal_fx_additive", RenderPipeline.builder(new Snippet[]{FX_SNIPPET}).withShaderDefine("OIT_ADDITIVE")
      )
      .build();
   public static final RenderPipeline FX_TRANSLUCENT_PIPELINE = RenderPipeline.builder(new Snippet[]{FX_SNIPPET})
      .withLocation(id("pipeline/mission_pedestal_fx_translucent"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final OitPipelineSet OIT_TRANSLUCENT = OitPipelineSet.builder(
         "hombrosafio_pedestal_fx_translucent", RenderPipeline.builder(new Snippet[]{FX_SNIPPET})
      )
      .build();
   public static final RenderType FX_ADDITIVE_TYPE = RenderType.create(
      "hombrosafio_pedestal_fx_additive", RenderSetup.builder(FX_ADDITIVE_PIPELINE).setOitPipelines(OIT_ADDITIVE).createRenderSetup()
   );
   public static final RenderType FX_TRANSLUCENT_TYPE = RenderType.create(
      "hombrosafio_pedestal_fx_translucent", RenderSetup.builder(FX_TRANSLUCENT_PIPELINE).setOitPipelines(OIT_TRANSLUCENT).createRenderSetup()
   );
   private static final ResourceLocation CLAIM_SOUND_ID = id("mission.pedestal_claim");
   private static final int SKY_INDEX_COUNT = 36;
   private static final int PILLAR_COUNT = 8;
   private static final int BOKEH_COUNT = 44;
   private static final float[] BOKEH_X = new float[44];
   private static final float[] BOKEH_Y = new float[44];
   private static final float[] BOKEH_Z = new float[44];
   private static final float[] BOKEH_SIZE = new float[44];
   private static final float[] BOKEH_SEED = new float[44];
   private static final Vector4f SKY_TIMING = new Vector4f();
   private static final Vector3f ZERO_VEC = new Vector3f();
   private static final Matrix4f IDENTITY_MAT = new Matrix4f();
   private static final List<MissionPedestalClient.ActivePedestal> ACTIVE = new ArrayList();
   private static GpuBuffer skyCube;

   private MissionPedestalClient() {
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(
         MissionPedestalAnimPayload.TYPE, (payload, context) -> context.client().execute(() -> startAnimation(context.client(), payload))
      );
      ClientTickEvents.END_CLIENT_TICK.register(MissionPedestalClient::tickClient);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> stopAll(client));
      LevelRenderEvents.COLLECT_SUBMITS.register(MissionPedestalClient::collectSubmits);
   }

   public static boolean isPlaying() {
      return !ACTIVE.isEmpty();
   }

   private static void startAnimation(Minecraft mc, MissionPedestalAnimPayload payload) {
      Iterator<MissionPedestalClient.ActivePedestal> it = ACTIVE.iterator();

      while (it.hasNext()) {
         MissionPedestalClient.ActivePedestal existing = (MissionPedestalClient.ActivePedestal)it.next();
         if (existing.dimension.equals(payload.dimension()) && existing.pos.distSqr(payload.pos()) <= 4096.0) {
            if (existing.sound != null) {
               mc.getSoundManager().stop(existing.sound);
            }

            it.remove();
         }
      }

      MissionPedestalClient.ActivePedestal entry = new MissionPedestalClient.ActivePedestal(
         payload.pos().immutable(), payload.dimension(), payload.durationTicks()
      );
      if (mc.level != null
         && mc.player != null
         && mc.level.dimension().identifier().equals(payload.dimension())
         && withinRange(mc.player.position(), entry.pos, 48.0, 28.0)) {
         entry.sound = new SimpleSoundInstance(
            CLAIM_SOUND_ID, SoundSource.PLAYERS, 1.0F, 1.0F, RandomSource.create(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
         );
         mc.getSoundManager().play(entry.sound);
      }

      ACTIVE.add(entry);
   }

   private static void tickClient(Minecraft mc) {
      if (mc.level != null && mc.player != null) {
         if (!ACTIVE.isEmpty()) {
            Iterator<MissionPedestalClient.ActivePedestal> it = ACTIVE.iterator();

            while (it.hasNext()) {
               MissionPedestalClient.ActivePedestal entry = (MissionPedestalClient.ActivePedestal)it.next();
               entry.prevElapsed = entry.smoothElapsed++;
               if (entry.smoothElapsed > entry.durationTicks + 14.0) {
                  it.remove();
               }
            }
         }
      } else {
         stopAll(mc);
      }
   }

   private static void stopAll(Minecraft mc) {
      for (MissionPedestalClient.ActivePedestal entry : ACTIVE) {
         if (entry.sound != null && mc != null) {
            mc.getSoundManager().stop(entry.sound);
         }
      }

      ACTIVE.clear();
   }

   private static MissionPedestalClient.ActivePedestal strongestNearby(Minecraft mc, float partial, double[] outCosmic, double[] outElapsed) {
      if (mc.level != null && !ACTIVE.isEmpty() && !(OrbitSkyRenderer.amount() > 0.4F)) {
         ResourceLocation dim = mc.level.dimension().identifier();
         Vec3 camPos = mc.gameRenderer.mainCamera().position();
         MissionPedestalClient.ActivePedestal best = null;
         double bestWeight = 0.0;
         double bestElapsed = 0.0;

         for (MissionPedestalClient.ActivePedestal entry : ACTIVE) {
            if (entry.dimension.equals(dim)) {
               float vis = visibility(camPos, entry.pos, 48.0, 16.0);
               if (!(vis <= 0.002F)) {
                  double t = elapsedTime(entry, partial);
                  double weight = voidEnvelope(t) * vis;
                  if (weight > bestWeight) {
                     best = entry;
                     bestWeight = weight;
                     bestElapsed = t;
                  }
               }
            }
         }

         if (best != null) {
            outCosmic[0] = bestWeight;
            outElapsed[0] = bestElapsed;
         }

         return best;
      } else {
         return null;
      }
   }

   public static float cosmicAmount() {
      Minecraft mc = Minecraft.getInstance();
      float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      double[] weight = new double[1];
      double[] elapsed = new double[1];
      strongestNearby(mc, partial, weight, elapsed);
      return (float)weight[0];
   }

   public static void renderSky() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !skyHidden(mc)) {
         float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         double[] weight = new double[1];
         double[] elapsed = new double[1];
         if (strongestNearby(mc, partial, weight, elapsed) != null && !(weight[0] <= 0.002)) {
            double t = elapsed[0];
            SKY_TIMING.set((float)(t / 20.0 % 1200.0), (float)weight[0], burstFlash(t), 0.0F);
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(mc.gameRenderer.mainCamera().getViewRotationMatrix(new Matrix4f()), SKY_TIMING, ZERO_VEC, IDENTITY_MAT);
            AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            GpuBuffer indexBuffer = indices.getBuffer(36);
            RenderTarget target = mc.gameRenderer.mainRenderTarget();
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            RenderPass pass = encoder.createRenderPass(
               () -> "MissionPedestalSky", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty()
            );

            try {
               pass.setPipeline(RenderSystem.getCompiledPipeline(SKY_PIPELINE));
               RenderSystem.bindDefaultUniforms(pass);
               pass.setUniform("DynamicTransforms", transforms);
               pass.setVertexBuffer(0, skyCube().slice());
               pass.setIndexBuffer(indexBuffer, indices.type());
               pass.drawIndexed(36, 1, 0, 0, 0);
            } catch (Throwable var15) {
               if (pass != null) {
                  try {
                     pass.close();
                  } catch (Throwable var14) {
                     var15.addSuppressed(var14);
                  }
               }

               throw var15;
            }

            if (pass != null) {
               pass.close();
            }

            encoder.submit();
         }
      }
   }

   public static void tintFog(FogData data) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !skyHidden(mc)) {
         float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         double[] weight = new double[1];
         double[] elapsed = new double[1];
         if (strongestNearby(mc, partial, weight, elapsed) != null && !(weight[0] <= 0.002)) {
            float cosmic = (float)weight[0];
            float flash = burstFlash(elapsed[0]) * 0.08F;
            data.color.x = Mth.lerp(cosmic, data.color.x, 0.004F + flash * 0.7F);
            data.color.y = Mth.lerp(cosmic, data.color.y, 0.004F + flash * 0.9F);
            data.color.z = Mth.lerp(cosmic, data.color.z, 0.012F + flash * 0.85F);
            data.environmentalStart = Mth.lerp(cosmic, data.environmentalStart, 5.0F);
            data.environmentalEnd = Mth.lerp(cosmic, data.environmentalEnd, 18.0F);
            data.renderDistanceStart = Mth.lerp(cosmic, data.renderDistanceStart, 8.0F);
            data.renderDistanceEnd = Mth.lerp(cosmic, data.renderDistanceEnd, 26.0F);
         }
      }
   }

   public static int tintClouds(int argb) {
      float cosmic = cosmicAmount();
      if (cosmic <= 0.002F) {
         return argb;
      }

      int alpha = (int)((argb >>> 24 & 0xFF) * (1.0F - cosmic));
      return alpha << 24 | argb & 16777215;
   }

   public static void tintLight(LightmapRenderState state) {
      float cosmic = cosmicAmount();
      if (!(cosmic <= 0.002F)) {
         float skyScale = Mth.lerp(cosmic, 1.0F, 0.04F);
         float ambScale = Mth.lerp(cosmic, 1.0F, 0.09F);
         state.blockFactor = state.blockFactor * Mth.lerp(cosmic, 1.0F, 0.22F);
         state.skyLightColor = new Vector3f(
            state.skyLightColor.x() * skyScale * 0.85F, state.skyLightColor.y() * skyScale * 0.9F, state.skyLightColor.z() * skyScale * 1.12F
         );
         state.ambientColor = new Vector3f(
            state.ambientColor.x() * ambScale * 0.85F, state.ambientColor.y() * ambScale * 0.92F, state.ambientColor.z() * ambScale * 1.1F
         );
      }
   }

   private static void collectSubmits(LevelRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !ACTIVE.isEmpty()) {
         ResourceLocation dim = mc.level.dimension().identifier();
         Vec3 camPos = ctx.levelState().cameraRenderState.pos;
         float partial = ctx.levelState().worldPartialTicks;
         Quaternionf camOrient = ctx.levelState().cameraRenderState.orientation;
         PoseStack poseStack = ctx.poseStack();
         SubmitNodeCollector collector = ctx.submitNodeCollector();
         Vector3f camFwd = camOrient.transform(new Vector3f(0.0F, 0.0F, -1.0F));
         double sideLen = Math.hypot(camFwd.x, camFwd.z);
         Vector3f horizRight = sideLen > 1.0E-4
            ? new Vector3f((float)(-camFwd.z / sideLen), 0.0F, (float)(camFwd.x / sideLen))
            : new Vector3f(1.0F, 0.0F, 0.0F);

         for (MissionPedestalClient.ActivePedestal entry : ACTIVE) {
            if (entry.dimension.equals(dim)) {
               float vis = visibility(camPos, entry.pos, 64.0, 16.0);
               if (!(vis <= 0.002F)) {
                  double t = elapsedTime(entry, partial);
                  poseStack.pushPose();
                  poseStack.translate(entry.pos.getX() + 0.5 - camPos.x, entry.pos.getY() - camPos.y, entry.pos.getZ() + 0.5 - camPos.z);
                  collector.submitCustomGeometry(poseStack, FX_TRANSLUCENT_TYPE, (pose, vc) -> {
                     if (t >= 26.0 && t < 166.0) {
                        float apronAlpha = (float)voidEnvelope(t) * vis;
                        if (apronAlpha > 0.01F) {
                           emitFlatQuad(pose, vc, 0.04F, 18.0F, 0.26F, 0.2F, 0.4F, apronAlpha);
                        }
                     }

                     if (t < 160.0) {
                        float expand = (float)smooth(t / 24.0);
                        float wheelIn = (float)smooth(t / 10.0);
                        float wheelOut = t > 142.0 ? (float)(1.0 - smooth((t - 142.0) / 18.0)) : 1.0F;
                        float wheelAlpha = wheelIn * wheelOut * vis;
                        if (wheelAlpha > 0.01F) {
                           emitFlatQuad(pose, vc, 0.06F, 7.8F, 0.08F, expand, 0.0F, wheelAlpha);
                        }
                     }
                  });
                  collector.submitCustomGeometry(poseStack, FX_ADDITIVE_TYPE, (pose, vc) -> {
                     if (t >= 28.0 && t < 164.0) {
                        float pIn = (float)smooth((t - 28.0) / 14.0);
                        float pOut = (float)(1.0 - smooth((t - 146.0) / 16.0));
                        float pAlpha = pIn * pOut * vis;
                        if (pAlpha > 0.01F) {
                           double pRadius = 8.4;

                           for (int k = 0; k < 8; k++) {
                              double ang = (Math.PI * 2) * k / 8.0;
                              float px = (float)(Math.cos(ang) * pRadius);
                              float pz = (float)(Math.sin(ang) * pRadius);
                              emitVerticalPillar(pose, vc, horizRight, px, 0.08F, pz, 0.45F, 23.0F, 0.45F, pIn, k * 0.13F, pAlpha * 0.85F);
                           }

                           for (int i = 0; i < 44; i++) {
                              float yFloat = (float)(BOKEH_Y[i] + (t * 0.03 + i * 0.5) % 10.0 * 0.45);
                              float bob = (float)Math.sin(t * 0.06 + i) * 0.35F;
                              Vec3 bPos = new Vec3(BOKEH_X[i] + bob, yFloat, BOKEH_Z[i]);
                              float twinkle = 0.55F + 0.45F * (float)Math.sin(t * 0.14 + i * 1.9);
                              emitBillboard(pose, vc, camOrient, bPos, BOKEH_SIZE[i], 0.78F, 0.5F, BOKEH_SEED[i], pAlpha * twinkle * 0.88F);
                           }
                        }
                     }

                     if (t >= 82.0 && t < 168.0) {
                        float charge = (float)smooth((t - 82.0) / 68.0);
                        float orbIn = (float)smooth((t - 82.0) / 10.0);
                        float orbOut = t > 160.0 ? (float)(1.0 - smooth((t - 160.0) / 8.0)) : 1.0F;
                        float orbAlpha = orbIn * orbOut * vis;
                        if (orbAlpha > 0.01F) {
                           float half = Mth.lerp(charge, 0.55F, 2.25F);
                           emitBillboard(pose, vc, camOrient, new Vec3(0.0, 2.38, 0.0), half, 0.63F, charge, 0.35F, orbAlpha);
                        }
                     }

                     if (t >= 158.0 && t < entry.durationTicks + 14.0) {
                        if (t < 174.0) {
                           float wave = (float)Math.sin((t - 158.0) / 16.0 * Math.PI);
                           float flashHalf = 1.1F + 3.6F * wave;
                           emitBillboard(pose, vc, camOrient, new Vec3(0.0, 2.38, 0.0), flashHalf, 0.92F, 0.2F, 0.5F, wave * vis);
                        }

                        float shockProg = (float)smooth((t - 158.0) / 18.0);
                        float shockFade = (float)(1.0 - smooth((t - 168.0) / 14.0));
                        float shockAlpha = shockFade * vis;
                        if (shockAlpha > 0.01F) {
                           emitFlatQuad(pose, vc, 0.09F, 9.5F, 0.92F, 0.5F + 0.5F * shockProg, 0.1F, shockAlpha);
                        }
                     }
                  });
                  poseStack.popPose();
               }
            }
         }
      }
   }

   private static double elapsedTime(MissionPedestalClient.ActivePedestal entry, float partial) {
      return Mth.lerp(partial, entry.prevElapsed, entry.smoothElapsed);
   }

   private static double voidEnvelope(double t) {
      return smooth((t - 26.0) / 14.0) * (1.0 - smooth((t - 148.0) / 16.0));
   }

   private static float burstFlash(double t) {
      double d = (t - 162.0) / 5.5;
      return (float)Math.exp(-d * d);
   }

   private static double smooth(double x) {
      double t = Mth.clamp(x, 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static boolean withinRange(Vec3 pos, BlockPos target, double maxHoriz, double maxVert) {
      return Math.abs(pos.y - target.getY()) <= maxVert && Math.hypot(pos.x - (target.getX() + 0.5), pos.z - (target.getZ() + 0.5)) <= maxHoriz;
   }

   private static float visibility(Vec3 camPos, BlockPos target, double maxDist, double fadeWidth) {
      if (Math.abs(camPos.y - target.getY()) > 36.0) {
         return 0.0F;
      }

      double dist = Math.hypot(camPos.x - (target.getX() + 0.5), camPos.z - (target.getZ() + 0.5));
      return (float)Mth.clamp((maxDist - dist) / fadeWidth, 0.0, 1.0);
   }

   private static boolean skyHidden(Minecraft mc) {
      FogType fluid = mc.gameRenderer.mainCamera().getFluidInCamera();
      return fluid != FogType.LAVA && fluid != FogType.POWDER_SNOW
         ? mc.getCameraEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))
         : true;
   }

   private static void emitFlatQuad(Pose pose, VertexConsumer vc, float y, float half, float mode, float param, float seed, float alpha) {
      emitVertex(pose, vc, -half, y, -half, 0.0F, 0.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, half, y, -half, 1.0F, 0.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, half, y, half, 1.0F, 1.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, -half, y, half, 0.0F, 1.0F, mode, param, seed, alpha);
   }

   private static void emitBillboard(
      Pose pose, VertexConsumer vc, Quaternionf camOrient, Vec3 center, float half, float mode, float param, float seed, float alpha
   ) {
      Vector3f right = camOrient.transform(new Vector3f(half, 0.0F, 0.0F));
      Vector3f up = camOrient.transform(new Vector3f(0.0F, half, 0.0F));
      float cx = (float)center.x;
      float cy = (float)center.y;
      float cz = (float)center.z;
      emitVertex(pose, vc, cx - right.x - up.x, cy - right.y - up.y, cz - right.z - up.z, 0.0F, 0.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx + right.x - up.x, cy + right.y - up.y, cz + right.z - up.z, 1.0F, 0.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx + right.x + up.x, cy + right.y + up.y, cz + right.z + up.z, 1.0F, 1.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx - right.x + up.x, cy - right.y + up.y, cz - right.z + up.z, 0.0F, 1.0F, mode, param, seed, alpha);
   }

   private static void emitVerticalPillar(
      Pose pose,
      VertexConsumer vc,
      Vector3f horizRight,
      float cx,
      float baseY,
      float cz,
      float halfWidth,
      float height,
      float mode,
      float param,
      float seed,
      float alpha
   ) {
      float rx = horizRight.x * halfWidth;
      float rz = horizRight.z * halfWidth;
      emitVertex(pose, vc, cx - rx, baseY, cz - rz, 0.0F, 0.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx + rx, baseY, cz + rz, 1.0F, 0.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx + rx, baseY + height, cz + rz, 1.0F, 1.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx - rx, baseY + height, cz - rz, 0.0F, 1.0F, mode, param, seed, alpha);
   }

   private static void emitVertex(Pose pose, VertexConsumer vc, float x, float y, float z, float u, float v, float mode, float param, float seed, float alpha) {
      vc.addVertex(pose, x, y, z).setUv(u, v).setColor(mode, param, seed, Mth.clamp(alpha, 0.0F, 1.0F));
   }

   private static GpuBuffer skyCube() {
      if (skyCube != null) {
         return skyCube;
      }

      VertexFormat format = DefaultVertexFormat.POSITION;
      ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(24 * format.getVertexSize());

      try {
         BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, format);
         float s = 10.0F;
         float[][] faces = new float[][]{
            {-s, s, -s, s, s, -s, s, s, s, -s, s, s},
            {-s, -s, -s, -s, -s, s, s, -s, s, s, -s, -s},
            {s, -s, -s, s, -s, s, s, s, s, s, s, -s},
            {-s, -s, -s, -s, s, -s, -s, s, s, -s, -s, s},
            {-s, -s, s, -s, s, s, s, s, s, s, -s, s},
            {-s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s}
         };

         for (float[] face : faces) {
            for (int i = 0; i < face.length; i += 3) {
               builder.addVertex(face[i], face[i + 1], face[i + 2]);
            }
         }

         MeshData mesh = builder.buildOrThrow();

         try {
            skyCube = RenderSystem.getDevice().createBuffer(null, 32, mesh.vertexBuffer());
         } catch (Throwable var12) {
            if (mesh != null) {
               try {
                  mesh.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (mesh != null) {
            mesh.close();
         }
      } catch (Throwable var13) {
         if (bytes != null) {
            try {
               bytes.close();
            } catch (Throwable var10) {
               var13.addSuppressed(var10);
            }
         }

         throw var13;
      }

      if (bytes != null) {
         bytes.close();
      }

      return skyCube;
   }

   public static void close() {
      if (skyCube != null) {
         skyCube.close();
         skyCube = null;
      }
   }

   static {
      for (int i = 0; i < 44; i++) {
         double ang = i * 2.3999632;
         double r = 2.4 + i * 31 % 15 * 0.48;
         BOKEH_X[i] = (float)(Math.cos(ang) * r);
         BOKEH_Z[i] = (float)(Math.sin(ang) * r);
         BOKEH_Y[i] = 0.9F + i * 17 % 13 * 0.85F;
         BOKEH_SIZE[i] = 0.24F + i * 7 % 6 * 0.08F;
         BOKEH_SEED[i] = (float)(i * 0.193 % 1.0);
      }
   }

   private static final class ActivePedestal {
      final BlockPos pos;
      final ResourceLocation dimension;
      final int durationTicks;
      double prevElapsed;
      double smoothElapsed;
      SoundInstance sound;

      ActivePedestal(BlockPos pos, ResourceLocation dimension, int durationTicks) {
         this.pos = pos;
         this.dimension = dimension;
         this.durationTicks = durationTicks;
      }
   }
}
