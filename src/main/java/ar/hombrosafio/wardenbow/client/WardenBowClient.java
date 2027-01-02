package ar.hombrosafio.wardenbow.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.wardenbow.WardenBows;
import ar.hombrosafio.wardenbow.WardenEcho;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import ar.hombrosafio.compat.cliente.GeoModel;
import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import ar.hombrosafio.compat.cliente.GeoRenderState;
import ar.hombrosafio.compat.cliente.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class WardenBowClient implements ClientModInitializer {
   private static final DataTicket<Float> YAW = ar.hombrosafio.compat.P.create("warden_echo_yaw", Float.class);
   private static final DataTicket<Float> PITCH = ar.hombrosafio.compat.P.create("warden_echo_pitch", Float.class);

   public void onInitializeClient() {
      EntityRendererRegistry.register(WardenBows.ECHO, WardenBowClient.Renderer::new);
   }

   public static final class Model extends GeoModel<WardenEcho> {
      public ResourceLocation getModelResource(GeoRenderState state) {
         return WardenBows.id("entity/warden_echo");
      }

      public ResourceLocation getTextureResource(GeoRenderState state) {
         return WardenBows.id("textures/item/warden_bow.png");
      }

      public ResourceLocation getAnimationResource(WardenEcho echo) {
         return WardenBows.id("entity/warden_echo");
      }
   }

   public static final class Renderer extends GeoEntityRenderer<WardenEcho, EntityRenderState> {
      public Renderer(Context context) {
         super(context, new WardenBowClient.Model());
         this.shadowRadius = 0.0F;
      }

      public void addRenderData(WardenEcho echo, Void related, EntityRenderState state, float partialTick) {
         super.addRenderData(echo, related, state, partialTick);
         Vec3 velocity = echo.getDeltaMovement();
         GeoRenderState geo = state;
         geo.addGeckolibData(WardenBowClient.YAW, (float)Math.toDegrees(Math.atan2(velocity.x, velocity.z)));
         geo.addGeckolibData(WardenBowClient.PITCH, (float)Math.toDegrees(Math.atan2(velocity.y, Math.max(1.0E-5, velocity.horizontalDistance()))));
      }

      protected void applyRotations(RenderPassInfo<EntityRenderState> pass, PoseStack poses, float scale) {
         GeoRenderState state = pass.renderState();
         C.rotateDegrees(poses, Axis.YP, 180.0F + (Float)state.getOrDefaultGeckolibData(WardenBowClient.YAW, 0.0F));
         C.rotateDegrees(poses, Axis.XP, (Float)state.getOrDefaultGeckolibData(WardenBowClient.PITCH, 0.0F));
      }

      protected int getBlockLightLevel(WardenEcho echo, BlockPos pos) {
         return 15;
      }
   }
}
