package com.alvaro842.remake.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.space.OrbitSkyRenderer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import ar.hombrosafio.compat.cliente.BlendFunction;
import ar.hombrosafio.compat.cliente.ColorTargetState;
import ar.hombrosafio.compat.cliente.CompareOp;
import ar.hombrosafio.compat.cliente.DepthStencilState;
import ar.hombrosafio.compat.cliente.PrimitiveTopology;
import ar.hombrosafio.compat.cliente.RenderPipeline;
import ar.hombrosafio.compat.cliente.RenderPipeline.Snippet;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.BindGroupLayouts;
import ar.hombrosafio.compat.cliente.FogData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class RiftSkyRenderer {
   public static final RenderPipeline PIPELINE = RenderPipeline.builder(new Snippet[0])
      .withBindGroupLayout(BindGroupLayouts.GLOBALS)
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withLocation(ResourceLocation.fromNamespaceAndPath("dedsafio4remake", "pipeline/rift_sky"))
      .withVertexShader(ResourceLocation.fromNamespaceAndPath("dedsafio4remake", "core/rift_sky"))
      .withFragmentShader(ResourceLocation.fromNamespaceAndPath("dedsafio4remake", "core/rift_sky"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();
   private static final int CUBE_INDEX_COUNT = 36;
   private static final float FOG_R = 0.32F;
   private static final float FOG_G = 0.02F;
   private static final float FOG_B = 0.04F;
   private static final Vector4f TIMING = new Vector4f();
   private static final Vector3f EXTRA = new Vector3f();
   private static final Matrix4f IDENTITY = new Matrix4f();

   private RiftSkyRenderer() {
   }

   public static void renderSky() {
      Minecraft minecraft = Minecraft.getInstance();
      if (!skyHidden(minecraft) && !(OrbitSkyRenderer.amount() >= 0.999F)) {
         if (ClientRiftState.update(C.getDeltaTracker(minecraft).getGameTimeDeltaPartialTick(false))) {
            TIMING.set(ClientRiftState.seconds, ClientRiftState.spread, ClientRiftState.line, ClientRiftState.open);
            EXTRA.set(ClientRiftState.fade * (1.0F - OrbitSkyRenderer.amount()), ClientRiftState.seed, ClientRiftState.sweep);
            ar.hombrosafio.compat.cliente.CuboCielo.dibuja(PIPELINE, TIMING, EXTRA, IDENTITY);
         }
      }
   }

   private static boolean skyHidden(Minecraft minecraft) {
      FogType fluid = C.mainCamera(minecraft.gameRenderer).getFluidInCamera();
      return fluid != FogType.LAVA && fluid != FogType.POWDER_SNOW
         ? minecraft.getCameraEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))
         : true;
   }

   public static void tintFog(FogData data, Camera camera, float partialTick) {
      if (camera.getFluidInCamera() == FogType.NONE) {
         float amount = ClientRiftState.coverage(partialTick);
         if (!(amount <= 0.0F)) {
            boolean orange = ClientRiftState.orange();
            data.color.x = Mth.lerp(amount, data.color.x, orange ? 0.42F : 0.32F);
            data.color.y = Mth.lerp(amount, data.color.y, orange ? 0.16F : 0.02F);
            data.color.z = Mth.lerp(amount, data.color.z, orange ? 0.025F : 0.04F);
         }
      }
   }

   public static void close() {
      if (cube != null) {
         cube.close();
         cube = null;
      }
   }

   public static int tintClouds(int argb) {
      float amount = ClientRiftState.coverage(C.getDeltaTracker(Minecraft.getInstance()).getGameTimeDeltaPartialTick(false));
      if (amount <= 0.0F) {
         return argb;
      }

      boolean orange = ClientRiftState.orange();
      int a = Math.round((argb >>> 24 & 0xFF) * (1.0F - amount));
      int r = Math.round(Mth.lerp(amount, argb >> 16 & 0xFF, orange ? 164.0F : 120.0F));
      int g = Math.round(Mth.lerp(amount, argb >> 8 & 0xFF, orange ? 75.0F : 8.0F));
      int b = Math.round(Mth.lerp(amount, argb & 0xFF, orange ? 10.0F : 16.0F));
      return a << 24 | r << 16 | g << 8 | b;
   }

}
