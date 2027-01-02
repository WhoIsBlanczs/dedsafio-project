package ar.hombrosafio;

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
import com.mojang.math.Axis;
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
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class RitualClient {
   public static final RenderPipeline SKY_PIPELINE = RenderPipeline.builder(new Snippet[0])
      .withBindGroupLayout(BindGroupLayouts.GLOBALS)
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withLocation(id("pipeline/ritual_sky"))
      .withVertexShader(id("core/orbit_sky"))
      .withFragmentShader(id("core/ritual_sky"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();
   private static final Snippet FX_SNIPPET = RenderPipeline.builder(new Snippet[]{RenderPipelines.MATRICES_FOG_SNIPPET})
      .withVertexShader(id("core/ritual_fx"))
      .withFragmentShader(id("core/ritual_fx"))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .buildSnippet();
   public static final RenderPipeline FX_ADDITIVE_PIPELINE = RenderPipeline.builder(new Snippet[]{FX_SNIPPET})
      .withShaderDefine("OIT_ADDITIVE")
      .withLocation(id("pipeline/ritual_fx_additive"))
      .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
      .build();
   public static final OitPipelineSet OIT_ADDITIVE = OitPipelineSet.builder(
         "hombrosafio_ritual_fx_additive", RenderPipeline.builder(new Snippet[]{FX_SNIPPET}).withShaderDefine("OIT_ADDITIVE")
      )
      .build();
   public static final RenderPipeline FX_TRANSLUCENT_PIPELINE = RenderPipeline.builder(new Snippet[]{FX_SNIPPET})
      .withLocation(id("pipeline/ritual_fx_translucent"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final OitPipelineSet OIT_TRANSLUCENT = OitPipelineSet.builder(
         "hombrosafio_ritual_fx_translucent", RenderPipeline.builder(new Snippet[]{FX_SNIPPET})
      )
      .build();
   public static final RenderType FX_ADDITIVE_TYPE = RenderType.create(
      "hombrosafio_ritual_fx_additive", RenderSetup.builder(FX_ADDITIVE_PIPELINE).setOitPipelines(OIT_ADDITIVE).createRenderSetup()
   );
   public static final RenderType FX_TRANSLUCENT_TYPE = RenderType.create(
      "hombrosafio_ritual_fx_translucent", RenderSetup.builder(FX_TRANSLUCENT_PIPELINE).setOitPipelines(OIT_TRANSLUCENT).createRenderSetup()
   );
   private static final int SKY_INDEX_COUNT = 36;
   private static final int DOME_ROWS = 10;
   private static final int DOME_COLS = 18;
   private static final int ORBIT_SEGMENTS = 48;
   private static final int BOKEH_COUNT = 56;
   private static final Vec3[][] DOME_UNIT = buildDomeTable();
   private static final double[] ORBIT_COS = new double[49];
   private static final double[] ORBIT_SIN = new double[49];
   private static final float[] BOKEH_X = new float[56];
   private static final float[] BOKEH_Y = new float[56];
   private static final float[] BOKEH_Z = new float[56];
   private static final float[] BOKEH_SIZE = new float[56];
   private static final float[] BOKEH_SEED = new float[56];
   private static final Vector4f SKY_TIMING = new Vector4f();
   private static final Vector3f ZERO_VEC = new Vector3f();
   private static final Matrix4f IDENTITY_MAT = new Matrix4f();
   private static final ResourceLocation RITUAL_SOUND_ID = id("ritual.revive");
   private static GpuBuffer skyCube;
   private static SoundInstance activeSound;
   private static EntityModelSet cachedModelSet;
   private static RitualClient.RitualAvatarModel wideModel;
   private static RitualClient.RitualAvatarModel slimModel;
   private static final RitualClient.RitualAvatarState avatarState = new RitualClient.RitualAvatarState();
   private static boolean ritualActive;
   private static double prevSmoothElapsed;
   private static double smoothElapsed;

   private RitualClient() {
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static void register() {
      ClientTickEvents.END_CLIENT_TICK.register(RitualClient::tickClient);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         stopSound(client);
         resetVisualState();
      });
      LevelRenderEvents.COLLECT_SUBMITS.register(RitualClient::collectSubmits);
   }

   private static void resetVisualState() {
      ritualActive = false;
      prevSmoothElapsed = 0.0;
      smoothElapsed = 0.0;
   }

   private static void playRitualSound(Minecraft mc) {
      stopSound(mc);
      activeSound = new SimpleSoundInstance(
         RITUAL_SOUND_ID, SoundSource.PLAYERS, 1.0F, 1.0F, RandomSource.create(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
      );
      mc.getSoundManager().play(activeSound);
   }

   private static void stopSound(Minecraft mc) {
      if (activeSound != null && mc != null) {
         mc.getSoundManager().stop(activeSound);
         activeSound = null;
      }
   }

   private static void tickClient(Minecraft mc) {
      ViewSnapshot v = ClientUi.view;
      if (mc.level != null && mc.player != null && v.ready() && mc.level.dimension().equals(Level.OVERWORLD) && v.ritualTicks() > 0) {
         double serverElapsed = Mth.clamp(320 - v.ritualTicks(), 0, 320);
         if (ritualActive && !(Math.abs(serverElapsed - smoothElapsed) > 5.0)) {
            prevSmoothElapsed = smoothElapsed;
            smoothElapsed = Math.min(320.0, smoothElapsed + 1.0);
         } else {
            boolean freshStart = !ritualActive;
            ritualActive = true;
            smoothElapsed = serverElapsed;
            prevSmoothElapsed = serverElapsed;
            if (freshStart
               && serverElapsed < 24.0
               && Math.hypot(mc.player.getX() - (v.x() + 0.5), mc.player.getZ() - (v.z() + 0.5)) <= 64.0
               && Math.abs(mc.player.getY() - v.y()) <= 40.0) {
               playRitualSound(mc);
            }
         }
      } else {
         if (ritualActive && smoothElapsed < 304.0) {
            stopSound(mc);
         } else {
            activeSound = null;
         }

         resetVisualState();
      }
   }

   public static float cosmicAmount() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && ritualActive && !(OrbitSkyRenderer.amount() > 0.4F)) {
         double t = elapsedTime(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
         return cosmicEnvelope(t) * ritualVisibility(mc.gameRenderer.mainCamera().position(), 72.0, 24.0);
      } else {
         return 0.0F;
      }
   }

   public static void renderSky() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !skyHidden(mc)) {
         float cosmic = cosmicAmount();
         if (!(cosmic <= 0.002F)) {
            double t = elapsedTime(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            SKY_TIMING.set((float)(t / 20.0 % 1200.0), cosmic, supernovaFlash(t), 0.0F);
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(mc.gameRenderer.mainCamera().getViewRotationMatrix(new Matrix4f()), SKY_TIMING, ZERO_VEC, IDENTITY_MAT);
            AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            GpuBuffer indexBuffer = indices.getBuffer(36);
            RenderTarget target = mc.gameRenderer.mainRenderTarget();
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            RenderPass pass = encoder.createRenderPass(
               () -> "RitualSky", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty()
            );

            try {
               pass.setPipeline(RenderSystem.getCompiledPipeline(SKY_PIPELINE));
               RenderSystem.bindDefaultUniforms(pass);
               pass.setUniform("DynamicTransforms", transforms);
               pass.setVertexBuffer(0, skyCube().slice());
               pass.setIndexBuffer(indexBuffer, indices.type());
               pass.drawIndexed(36, 1, 0, 0, 0);
            } catch (Throwable var13) {
               if (pass != null) {
                  try {
                     pass.close();
                  } catch (Throwable var12) {
                     var13.addSuppressed(var12);
                  }
               }

               throw var13;
            }

            if (pass != null) {
               pass.close();
            }

            encoder.submit();
         }
      }
   }

   public static void tintFog(FogData data) {
      float cosmic = cosmicAmount();
      if (!(cosmic <= 0.002F)) {
         Minecraft mc = Minecraft.getInstance();
         if (!skyHidden(mc)) {
            double t = elapsedTime(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            float flash = supernovaFlash(t) * 0.08F;
            data.color.x = Mth.lerp(cosmic, data.color.x, 0.004F + flash * 0.35F);
            data.color.y = Mth.lerp(cosmic, data.color.y, 0.008F + flash * 0.65F);
            data.color.z = Mth.lerp(cosmic, data.color.z, 0.02F + flash * 0.7F);
            data.environmentalStart = Mth.lerp(cosmic, data.environmentalStart, 24.0F);
            data.environmentalEnd = Mth.lerp(cosmic, data.environmentalEnd, 115.0F);
            data.renderDistanceStart = Mth.lerp(cosmic, data.renderDistanceStart, 36.0F);
            data.renderDistanceEnd = Mth.lerp(cosmic, data.renderDistanceEnd, 130.0F);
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
         float skyScale = Mth.lerp(cosmic, 1.0F, 0.025F);
         float ambScale = Mth.lerp(cosmic, 1.0F, 0.06F);
         state.blockFactor = state.blockFactor * Mth.lerp(cosmic, 1.0F, 0.14F);
         state.skyLightColor = new Vector3f(
            state.skyLightColor.x() * skyScale * 0.72F, state.skyLightColor.y() * skyScale * 0.95F, state.skyLightColor.z() * skyScale * 1.15F
         );
         state.ambientColor = new Vector3f(
            state.ambientColor.x() * ambScale * 0.8F, state.ambientColor.y() * ambScale * 0.95F, state.ambientColor.z() * ambScale * 1.12F
         );
      }
   }

   private static void collectSubmits(LevelRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      ViewSnapshot v = ClientUi.view;
      if (mc.level != null && ritualActive && v.ready() && mc.level.dimension().equals(Level.OVERWORLD) && v.ritualTicks() > 0) {
         Vec3 camPos = ctx.levelState().cameraRenderState.pos;
         float visibility = ritualVisibility(camPos, 96.0, 24.0);
         if (!(visibility <= 0.002F)) {
            double t = elapsedTime(ctx.levelState().worldPartialTicks);
            PoseStack poseStack = ctx.poseStack();
            SubmitNodeCollector collector = ctx.submitNodeCollector();
            Quaternionf camOrient = ctx.levelState().cameraRenderState.orientation;
            poseStack.pushPose();
            poseStack.translate(v.x() + 0.5 - camPos.x, v.y() - camPos.y, v.z() + 0.5 - camPos.z);
            collector.submitCustomGeometry(poseStack, FX_TRANSLUCENT_TYPE, (pose, vc) -> {
               if (t >= 98.0 && t < 316.0) {
                  float poolAlpha = (float)(smooth((t - 98.0) / 14.0) * (1.0 - smooth((t - 296.0) / 20.0))) * 0.92F * visibility;
                  if (poolAlpha > 0.01F) {
                     emitFlatQuad(pose, vc, 0.07F, 28.0F, 0.3F, 0.15F, 0.0F, poolAlpha);
                  }
               }

               if (t >= 94.0 && t < 126.0) {
                  float u = (float)((t - 94.0) / 32.0);
                  float domeRadius = Mth.lerp((float)smooth(u), 2.5F, 34.0F);
                  float domeAlpha = (1.0F - u) * 0.72F * visibility;
                  emitDome(pose, vc, domeRadius, domeRadius * 0.65F, 0.62F, u, 0.25F, domeAlpha);
               }

               if (t >= 112.0 && t < 312.0) {
                  float cAlpha = (float)(smooth((t - 112.0) / 16.0) * (1.0 - smooth((t - 294.0) / 18.0))) * 0.26F * visibility;
                  if (cAlpha > 0.01F) {
                     emitDome(pose, vc, 7.2F, 5.2F, 0.62F, 0.5F, 0.75F, cAlpha);
                  }
               }
            });
            collector.submitCustomGeometry(poseStack, FX_ADDITIVE_TYPE, (pose, vc) -> {
               if (t < 96.0) {
                  float haloIn = (float)smooth(t / 12.0);
                  float haloOut = t > 74.0 ? (float)(1.0 - smooth((t - 74.0) / 22.0)) : 1.0F;
                  float haloAlpha = haloIn * haloOut * visibility;
                  if (haloAlpha > 0.01F) {
                     float scale = Mth.lerp(haloIn, 1.4F, 4.4F);

                     for (int k = 0; k < 4; k++) {
                        float tiltX = (k % 2 == 0 ? 1.0F : -1.0F) * (0.28F + k * 0.07F);
                        float tiltZ = k < 2 ? 0.16F : -0.2F;
                        float rotY = (float)(t * 0.045 * (k % 2 == 0 ? 1 : -1) + k * 0.9);
                        float rad = scale * (0.85F + k * 0.14F);
                        emitTiltedQuad(pose, vc, new Vec3(0.0, 15.5, 0.0), rad, tiltX, rotY, tiltZ, 0.06F, 0.15F, k * 0.25F, haloAlpha * 0.68F);
                     }

                     emitBillboard(pose, vc, camOrient, new Vec3(0.0, 15.5, 0.0), 1.8F * haloIn, 0.06F, 0.85F, 0.0F, haloAlpha);
                  }
               }

               if (t >= 70.0 && t < 108.0) {
                  float dropProg = (float)smooth((t - 70.0) / 18.0);
                  float sqY = t < 88.0 ? Mth.lerp(dropProg, 15.5F, 0.16F) : 0.16F;
                  float half = t < 88.0 ? Mth.lerp(dropProg, 4.5F, 12.5F) : 12.5F;
                  float sqAlpha = t < 88.0 ? (float)smooth((t - 70.0) / 6.0) * visibility : (float)(1.0 - smooth((t - 88.0) / 20.0)) * visibility;
                  if (sqAlpha > 0.01F) {
                     float spin = t < 88.0 ? (float)((1.0 - dropProg) * 0.35) : 0.0F;
                     float sqTilt = 0.08F * (1.0F - dropProg);
                     emitTiltedQuad(pose, vc, new Vec3(0.0, sqY, 0.0), half, sqTilt, spin, 0.0F, 0.2F, dropProg, 0.3F, sqAlpha);
                  }
               }

               if (t >= 94.0 && t < 316.0) {
                  float groundIn = (float)smooth((t - 94.0) / 16.0);
                  float groundOut = (float)(1.0 - smooth((t - 296.0) / 20.0));
                  float groundAlpha = groundIn * groundOut * visibility;
                  if (groundAlpha > 0.01F) {
                     emitFlatQuad(pose, vc, 0.11F, 28.0F * (0.45F + 0.55F * groundIn), 0.35F, 0.85F, 0.1F, groundAlpha);
                  }
               }

               if (t >= 100.0 && t < 314.0) {
                  float gyroIn = (float)smooth((t - 100.0) / 14.0);
                  float gyroOut = (float)(1.0 - smooth((t - 294.0) / 20.0));
                  float gyroAlpha = gyroIn * gyroOut * visibility;
                  if (gyroAlpha > 0.01F) {
                     for (int k = 0; k < 4; k++) {
                        float rx = 0.72F + k % 2 * 0.42F;
                        float rz = k < 2 ? 0.58F : -0.66F;
                        float ry = (float)(t * (0.065 + k * 0.015) * (k % 2 == 0 ? 1 : -1) + k * 1.4);
                        float rad = (3.4F + k * 0.48F) * gyroIn;
                        emitOrbitRibbon(pose, vc, new Vec3(0.0, 2.4, 0.0), rad, 0.24F, rx, ry, rz, 0.48F, gyroIn, k * 0.27F, gyroAlpha);
                     }

                     for (int i = 0; i < 56; i++) {
                        float yFloat = (float)(BOKEH_Y[i] + (t * 0.025 + i * 0.4) % 14.0 * 0.55);
                        float bob = (float)Math.sin(t * 0.05 + i) * 0.6F;
                        Vec3 bPos = new Vec3(BOKEH_X[i] + bob, yFloat, BOKEH_Z[i]);
                        float twinkle = 0.55F + 0.45F * (float)Math.sin(t * 0.12 + i * 1.7);
                        emitBillboard(pose, vc, camOrient, bPos, BOKEH_SIZE[i], 0.75F, 0.2F, BOKEH_SEED[i], gyroAlpha * twinkle * 0.85F);
                     }
                  }
               }

               if (t >= 194.0 && t < 234.0) {
                  float wave = (float)Math.sin((t - 194.0) / 40.0 * Math.PI);
                  float flareScale = 4.0F + 20.0F * wave * wave;
                  emitBillboard(pose, vc, camOrient, new Vec3(0.0, 15.5, 0.0), flareScale, 0.75F, 0.85F, 0.5F, wave * visibility);
               }

               if (t >= 216.0 && t < 314.0) {
                  float raysIn = (float)smooth((t - 216.0) / 14.0);
                  float raysOut = (float)(1.0 - smooth((t - 294.0) / 20.0));
                  float raysAlpha = raysIn * raysOut * visibility;
                  if (raysAlpha > 0.01F) {
                     Vec3 soul = soulPosition(t);
                     float sunSize = Mth.lerp(raysOut, 6.0F, 18.0F) * (0.65F + 0.35F * raysIn);
                     Vector3f camFwd = camOrient.transform(new Vector3f(0.0F, 0.0F, -1.0F));
                     Vec3 sunCenter = soul.add(camFwd.x * 1.2, 1.0 + camFwd.y * 1.2, camFwd.z * 1.2);
                     emitBillboard(pose, vc, camOrient, sunCenter, sunSize, 0.88F, raysIn, 0.2F, raysAlpha);
                  }
               }
            });
            submitDescendingPlayer(mc, v, poseStack, collector, t, visibility);
            poseStack.popPose();
         }
      }
   }

   private static void submitDescendingPlayer(Minecraft mc, ViewSnapshot v, PoseStack poseStack, SubmitNodeCollector collector, double t, float visibility) {
      if (!(t < 218.0) && !(t >= 316.0)) {
         float sProg = (float)smooth((t - 218.0) / 88.0);
         float sAlpha = (float)(smooth((t - 218.0) / 10.0) * (1.0 - smooth((t - 308.0) / 8.0))) * visibility;
         if (!(sAlpha <= 0.01F)) {
            ensureModels(mc);
            PlayerSkin skin = resolveTargetSkin(mc, v);
            RitualClient.RitualAvatarModel model = skin.model() == PlayerModelType.SLIM ? slimModel : wideModel;
            ResourceLocation skinTex = skin.body().texturePath();
            RitualClient.RitualAvatarState state = new RitualClient.RitualAvatarState();
            state.isSpectator = false;
            state.showHat = true;
            state.showJacket = true;
            state.showLeftSleeve = true;
            state.showRightSleeve = true;
            state.showLeftPants = true;
            state.showRightPants = true;
            state.descentProgress = sProg;
            state.animTime = (float)(t / 20.0);
            Vec3 soul = soulPosition(t);
            float gentleYaw = Mth.sin((1.0F - sProg) * (float) Math.PI) * 14.0F;
            float levitationPitch = Mth.lerp(sProg, 12.0F, 0.0F);
            poseStack.pushPose();
            poseStack.translate(soul.x, soul.y, soul.z);
            poseStack.rotateDegrees(Axis.YP, 180.0F + gentleYaw);
            poseStack.translate(0.0F, 0.9F, 0.0F);
            poseStack.rotateDegrees(Axis.XP, levitationPitch);
            poseStack.translate(0.0F, -0.9F, 0.0F);
            poseStack.scale(-0.9375F, -0.9375F, 0.9375F);
            poseStack.translate(0.0F, -1.501F, 0.0F);
            int alphaByte = Mth.clamp(Math.round(sAlpha * 255.0F), 0, 255);
            int rByte = Math.round(Mth.lerp(sProg, 236.0F, 255.0F));
            int bByte = Math.round(Mth.lerp(sProg, 214.0F, 255.0F));
            int bodyTint = ARGB.color(alphaByte, rByte, 255, bByte);
            collector.order(1)
               .submitModel(model, state, poseStack, RenderTypes.entityTranslucent(skinTex), 15728880, OverlayTexture.NO_OVERLAY, bodyTint, null, 0);
            float glowAlpha = (1.0F - sProg * 0.72F) * 0.34F * sAlpha;
            if (glowAlpha > 0.02F) {
               poseStack.pushPose();
               poseStack.translate(0.0F, 0.75F, 0.0F);
               poseStack.scale(1.07F, 1.07F, 1.07F);
               poseStack.translate(0.0F, -0.75F, 0.0F);
               int auraTint = ARGB.color(Mth.clamp(Math.round(glowAlpha * 255.0F), 0, 255), 168, 255, 88);
               collector.order(2)
                  .submitModel(model, state, poseStack, RenderTypes.entityTranslucentEmissive(skinTex), 15728880, OverlayTexture.NO_OVERLAY, auraTint, null, 0);
               poseStack.popPose();
            }

            poseStack.popPose();
         }
      }
   }

   private static void ensureModels(Minecraft mc) {
      EntityModelSet set = mc.getEntityModels();
      if (set != cachedModelSet || wideModel == null || slimModel == null) {
         cachedModelSet = set;
         wideModel = new RitualClient.RitualAvatarModel(set.bakeLayer(ModelLayers.PLAYER), false);
         slimModel = new RitualClient.RitualAvatarModel(set.bakeLayer(ModelLayers.PLAYER_SLIM), true);
      }
   }

   private static PlayerSkin resolveTargetSkin(Minecraft mc, ViewSnapshot v) {
      UUID targetId = null;
      if (v.selected() != null && !v.selected().isEmpty()) {
         try {
            targetId = UUID.fromString(v.selected());
         } catch (IllegalArgumentException var4) {
         }
      }

      if (targetId != null && mc.getConnection() != null) {
         PlayerInfo info = mc.getConnection().getPlayerInfo(targetId);
         if (info != null) {
            return info.getSkin();
         }
      }

      return v.preview() && mc.player != null ? mc.player.getSkin() : DefaultPlayerSkin.get(targetId != null ? targetId : new UUID(0L, 0L));
   }

   private static Vec3 soulPosition(double t) {
      double p = smooth((t - 220.0) / 88.0);
      double x = 0.0;
      double y = Mth.lerp(p, 16.5, 0.5);
      double z = Mth.lerp(p, 0.0, 9.0);
      return new Vec3(x, y, z);
   }

   private static double elapsedTime(float partial) {
      return Mth.clamp(Mth.lerp(partial, prevSmoothElapsed, smoothElapsed), 0.0, 320.0);
   }

   private static float cosmicEnvelope(double t) {
      return (float)(smooth((t - 94.0) / 20.0) * (1.0 - smooth((t - 298.0) / 22.0)));
   }

   private static float supernovaFlash(double t) {
      double d = (t - 212.0) / 10.5;
      return (float)Math.exp(-d * d);
   }

   private static double smooth(double x) {
      double t = Mth.clamp(x, 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static float ritualVisibility(Vec3 refPos, double maxDist, double fadeWidth) {
      ViewSnapshot v = ClientUi.view;
      if (ritualActive && v.ritualTicks() > 0 && v.ready()) {
         if (Math.abs(refPos.y - v.y()) > 48.0) {
            return 0.0F;
         }

         double dist = Math.hypot(refPos.x - (v.x() + 0.5), refPos.z - (v.z() + 0.5));
         return (float)Mth.clamp((maxDist - dist) / fadeWidth, 0.0, 1.0);
      } else {
         return 0.0F;
      }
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

   private static void emitTiltedQuad(
      Pose pose, VertexConsumer vc, Vec3 center, float half, float rotX, float rotY, float rotZ, float mode, float param, float seed, float alpha
   ) {
      Quaternionf q = new Quaternionf().rotateYXZ(rotY, rotX, rotZ);
      Vector3f right = q.transform(new Vector3f(half, 0.0F, 0.0F));
      Vector3f forward = q.transform(new Vector3f(0.0F, 0.0F, half));
      float cx = (float)center.x;
      float cy = (float)center.y;
      float cz = (float)center.z;
      emitVertex(pose, vc, cx - right.x - forward.x, cy - right.y - forward.y, cz - right.z - forward.z, 0.0F, 0.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx + right.x - forward.x, cy + right.y - forward.y, cz + right.z - forward.z, 1.0F, 0.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx + right.x + forward.x, cy + right.y + forward.y, cz + right.z + forward.z, 1.0F, 1.0F, mode, param, seed, alpha);
      emitVertex(pose, vc, cx - right.x + forward.x, cy - right.y + forward.y, cz - right.z + forward.z, 0.0F, 1.0F, mode, param, seed, alpha);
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

   private static void emitOrbitRibbon(
      Pose pose,
      VertexConsumer vc,
      Vec3 center,
      float radius,
      float halfWidth,
      float rotX,
      float rotY,
      float rotZ,
      float mode,
      float param,
      float seed,
      float alpha
   ) {
      Quaternionf q = new Quaternionf().rotateYXZ(rotY, rotX, rotZ);
      Vector3f upAxis = q.transform(new Vector3f(0.0F, halfWidth, 0.0F));
      Vector3f p0 = new Vector3f();
      Vector3f p1 = new Vector3f();
      float cx = (float)center.x;
      float cy = (float)center.y;
      float cz = (float)center.z;

      for (int i = 0; i < 48; i++) {
         float u0 = i / 48.0F;
         float u1 = (i + 1) / 48.0F;
         q.transform(p0.set((float)(ORBIT_COS[i] * radius), 0.0F, (float)(ORBIT_SIN[i] * radius)));
         q.transform(p1.set((float)(ORBIT_COS[i + 1] * radius), 0.0F, (float)(ORBIT_SIN[i + 1] * radius)));
         emitVertex(pose, vc, cx + p0.x - upAxis.x, cy + p0.y - upAxis.y, cz + p0.z - upAxis.z, u0, 0.0F, mode, param, seed, alpha);
         emitVertex(pose, vc, cx + p1.x - upAxis.x, cy + p1.y - upAxis.y, cz + p1.z - upAxis.z, u1, 0.0F, mode, param, seed, alpha);
         emitVertex(pose, vc, cx + p1.x + upAxis.x, cy + p1.y + upAxis.y, cz + p1.z + upAxis.z, u1, 1.0F, mode, param, seed, alpha);
         emitVertex(pose, vc, cx + p0.x + upAxis.x, cy + p0.y + upAxis.y, cz + p0.z + upAxis.z, u0, 1.0F, mode, param, seed, alpha);
      }
   }

   private static void emitDome(Pose pose, VertexConsumer vc, float radiusXZ, float radiusY, float mode, float param, float seed, float alpha) {
      for (int y = 0; y < 10; y++) {
         float v0 = y / 10.0F;
         float v1 = (y + 1) / 10.0F;

         for (int x = 0; x < 18; x++) {
            float u0 = x / 18.0F;
            float u1 = (x + 1) / 18.0F;
            Vec3 p00 = DOME_UNIT[y][x];
            Vec3 p01 = DOME_UNIT[y][x + 1];
            Vec3 p11 = DOME_UNIT[y + 1][x + 1];
            Vec3 p10 = DOME_UNIT[y + 1][x];
            emitVertex(pose, vc, (float)p00.x * radiusXZ, (float)p00.y * radiusY, (float)p00.z * radiusXZ, u0, v0, mode, param, seed, alpha);
            emitVertex(pose, vc, (float)p01.x * radiusXZ, (float)p01.y * radiusY, (float)p01.z * radiusXZ, u1, v0, mode, param, seed, alpha);
            emitVertex(pose, vc, (float)p11.x * radiusXZ, (float)p11.y * radiusY, (float)p11.z * radiusXZ, u1, v1, mode, param, seed, alpha);
            emitVertex(pose, vc, (float)p10.x * radiusXZ, (float)p10.y * radiusY, (float)p10.z * radiusXZ, u0, v1, mode, param, seed, alpha);
         }
      }
   }

   private static void emitVertex(Pose pose, VertexConsumer vc, float x, float y, float z, float u, float v, float mode, float param, float seed, float alpha) {
      vc.addVertex(pose, x, y, z).setUv(u, v).setColor(mode, param, seed, Mth.clamp(alpha, 0.0F, 1.0F));
   }

   private static Vec3[][] buildDomeTable() {
      Vec3[][] table = new Vec3[11][19];

      for (int y = 0; y <= 10; y++) {
         double phi = (10 - y) / 10.0 * (Math.PI / 2);
         double sinPhi = Math.sin(phi);
         double cosPhi = Math.cos(phi);

         for (int x = 0; x <= 18; x++) {
            double theta = (Math.PI * 2) * x / 18.0;
            table[y][x] = new Vec3(sinPhi * Math.cos(theta), cosPhi, sinPhi * Math.sin(theta));
         }
      }

      return table;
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
      for (int i = 0; i <= 48; i++) {
         double a = (Math.PI * 2) * i / 48.0;
         ORBIT_COS[i] = Math.cos(a);
         ORBIT_SIN[i] = Math.sin(a);
      }

      for (int i = 0; i < 56; i++) {
         double ang = i * 2.3999632;
         double r = 5.5 + i * 37 % 23;
         BOKEH_X[i] = (float)(Math.cos(ang) * r);
         BOKEH_Z[i] = (float)(Math.sin(ang) * r);
         BOKEH_Y[i] = 1.6F + i * 19 % 21;
         BOKEH_SIZE[i] = 0.48F + i * 11 % 7 * 0.16F;
         BOKEH_SEED[i] = (float)(i * 0.173 % 1.0);
      }
   }

   private static final class RitualAvatarModel extends PlayerModel {
      RitualAvatarModel(ModelPart root, boolean slim) {
         super(root, slim);
      }

      public void setupAnim(AvatarRenderState renderState) {
         super.setupAnim(renderState);
         if (renderState instanceof RitualClient.RitualAvatarState s) {
            float air = 1.0F - (float)RitualClient.smooth(s.descentProgress);
            float sway = Mth.sin(s.animTime * 3.2F) * air;
            this.head.xRot = (-0.16F + 0.05F * sway) * air;
            this.head.yRot = 0.0F;
            this.rightArm.zRot = (0.48F + 0.08F * sway) * air;
            this.leftArm.zRot = (-0.48F - 0.08F * sway) * air;
            this.rightArm.xRot = (-0.24F + 0.06F * sway) * air;
            this.leftArm.xRot = (-0.24F - 0.06F * sway) * air;
            this.rightLeg.xRot = (0.2F + 0.06F * sway) * air;
            this.leftLeg.xRot = (0.06F - 0.06F * sway) * air;
            this.rightLeg.zRot = 0.04F * air;
            this.leftLeg.zRot = -0.04F * air;
         }
      }
   }

   private static final class RitualAvatarState extends AvatarRenderState {
      float descentProgress;
      float animTime;
   }
}
