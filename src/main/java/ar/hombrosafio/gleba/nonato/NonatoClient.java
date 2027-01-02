package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.space.Spaceflight;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import ar.hombrosafio.compat.cliente.GeoModel;
import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import ar.hombrosafio.compat.cliente.GeoRenderState;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.RenderPassInfo;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import net.minecraft.client.renderer.RenderType;
import ar.hombrosafio.compat.cliente.RenderTypes;
import net.minecraft.resources.ResourceLocation;

public final class NonatoClient {
   private static final DataTicket<Boolean> AWAKE = ar.hombrosafio.compat.P.create("hombrosafio_nonato_awake", Boolean.class);

   private NonatoClient() {
   }

   public static void register() {
      EntityRendererRegistry.register(Nonato.BOSS, NonatoClient.Renderer::new);
      EntityRendererRegistry.register(Nonato.PLACENTA, NonatoClient.PlacentaRenderer::new);
      EntityRendererRegistry.register(Nonato.HAZARD, NonatoHazardRenderer::new);
      EntityRendererRegistry.register(Nonato.EGG, NonatoEggRenderer::new);
      NonatoCueClient.register();
   }

   private static final class Model extends GeoModel<NonatoBoss> {
      public ResourceLocation getModelResource(GeoRenderState state) {
         return Spaceflight.id("entity/nonato");
      }

      public ResourceLocation getTextureResource(GeoRenderState state) {
         return Spaceflight.id("textures/entity/nonato" + (state.getOrDefaultGeckolibData(NonatoClient.AWAKE, false) ? "_phase2" : "") + ".png");
      }

      public ResourceLocation getAnimationResource(NonatoBoss boss) {
         return Spaceflight.id("entity/nonato");
      }
   }

   private static final class PlacentaModel extends GeoModel<NonatoPlacenta> {
      public ResourceLocation getModelResource(GeoRenderState state) {
         return Spaceflight.id("entity/nonato_placenta");
      }

      public ResourceLocation getTextureResource(GeoRenderState state) {
         return Spaceflight.id("textures/entity/nonato.png");
      }

      public ResourceLocation getAnimationResource(NonatoPlacenta placenta) {
         return Spaceflight.id("entity/nonato_placenta");
      }
   }

   private static final class PlacentaRenderer extends GeoEntityRenderer<NonatoPlacenta, EntityRenderState> {
      PlacentaRenderer(Context context) {
         super(context, new NonatoClient.PlacentaModel());
         this.shadowRadius = 1.5F;
      }
   }

   private static final class Renderer extends GeoEntityRenderer<NonatoBoss, EntityRenderState> {
      Renderer(Context context) {
         super(context, new NonatoClient.Model());
         this.shadowRadius = 10.0F;
         this.withRenderLayer(new AutoGlowingGeoLayer<NonatoBoss, Void, EntityRenderState>(this) {
            protected RenderType getRenderType(EntityRenderState state) {
               return state.isInvisible ? super.getRenderType(state) : RenderTypes.entityTranslucentEmissive(this.getTextureResource(state));
            }
         });
      }

      public void addRenderData(NonatoBoss boss, Void related, EntityRenderState state, float partial) {
         state.addGeckolibData(NonatoClient.AWAKE, boss.phase() >= 2);
      }

      public void scaleModelForRender(RenderPassInfo<EntityRenderState> pass, float width, float height) {
         super.scaleModelForRender(pass, width * 4.0F, height * 4.0F);
      }
   }
}
