package ar.hombrosafio.juggernaut.client;

import ar.hombrosafio.juggernaut.PiglinJuggernaut;
import ar.hombrosafio.juggernaut.PiglinJuggernauts;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public final class PiglinJuggernautClient implements ClientModInitializer {
   public void onInitializeClient() {
      EntityRendererRegistry.register(PiglinJuggernauts.TYPE, PiglinJuggernautClient.Renderer::new);
   }

   public static final class Model extends GeoModel<PiglinJuggernaut> {
      private static final Identifier MODEL = PiglinJuggernauts.id("entity/piglin_juggernaut");
      private static final Identifier ANIMATION = PiglinJuggernauts.id("entity/piglin_juggernaut");
      private static final Identifier TEXTURE_NORMAL = PiglinJuggernauts.id("textures/entity/piglin_juggernaut.png");
      private static final Identifier TEXTURE_ENRAGED = PiglinJuggernauts.id("textures/entity/piglin_juggernaut_enraged.png");

      public Identifier getModelResource(GeoRenderState renderState) {
         return MODEL;
      }

      public Identifier getTextureResource(GeoRenderState renderState) {
         return renderState.getOrDefaultGeckolibData(PiglinJuggernaut.ENRAGED_TICKET, false) ? TEXTURE_ENRAGED : TEXTURE_NORMAL;
      }

      public Identifier getAnimationResource(PiglinJuggernaut animatable) {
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
