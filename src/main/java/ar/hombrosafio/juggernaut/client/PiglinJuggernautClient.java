package ar.hombrosafio.juggernaut.client;

import ar.hombrosafio.juggernaut.PiglinJuggernaut;
import ar.hombrosafio.juggernaut.PiglinJuggernauts;
import ar.hombrosafio.compat.cliente.GeoModel;
import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import ar.hombrosafio.compat.cliente.GeoRenderState;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public final class PiglinJuggernautClient implements ClientModInitializer {
   public void onInitializeClient() {
      EntityRendererRegistry.register(PiglinJuggernauts.TYPE, PiglinJuggernautClient.Renderer::new);
   }

   public static final class Model extends GeoModel<PiglinJuggernaut> {
      private static final ResourceLocation MODEL = PiglinJuggernauts.id("entity/piglin_juggernaut");
      private static final ResourceLocation ANIMATION = PiglinJuggernauts.id("entity/piglin_juggernaut");
      private static final ResourceLocation TEXTURE_NORMAL = PiglinJuggernauts.id("textures/entity/piglin_juggernaut.png");
      private static final ResourceLocation TEXTURE_ENRAGED = PiglinJuggernauts.id("textures/entity/piglin_juggernaut_enraged.png");

      public ResourceLocation getModelResource(GeoRenderState renderState) {
         return MODEL;
      }

      public ResourceLocation getTextureResource(GeoRenderState renderState) {
         return renderState.getOrDefaultGeckolibData(PiglinJuggernaut.ENRAGED_TICKET, false) ? TEXTURE_ENRAGED : TEXTURE_NORMAL;
      }

      public ResourceLocation getAnimationResource(PiglinJuggernaut animatable) {
         return ANIMATION;
      }
   }

   public static final class Renderer extends GeoEntityRenderer<PiglinJuggernaut, LivingEntityRenderState> {
      public Renderer(Context context) {
         super(context, new PiglinJuggernautClient.Model());
         this.shadowRadius = 1.05F;
         this.withRenderLayer(new AutoGlowingGeoLayer(this));
      }

      public void addRenderData(PiglinJuggernaut entity, Void relatedObject, LivingEntityRenderState state, float partialTick) {
         GeoRenderState geoState = state;
         geoState.addGeckolibData(PiglinJuggernaut.ENRAGED_TICKET, entity.isEnraged());
         geoState.addGeckolibData(PiglinJuggernaut.CHARGING_TICKET, entity.isCharging());
      }
   }
}
