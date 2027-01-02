package ar.hombrosafio.colossus.client;

import ar.hombrosafio.colossus.AmberColossi;
import ar.hombrosafio.colossus.AmberColossus;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.CustomBoneTextureGeoLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.ResourceLocation;

public final class AmberColossusClient implements ClientModInitializer {
   private static ResourceLocation texture(GeoRenderState state) {
      return AmberColossi.id("textures/entity/amber_colossus" + (state.getOrDefaultGeckolibData(AmberColossus.FURY_TICKET, false) ? "_enraged" : "") + ".png");
   }

   public void onInitializeClient() {
      EntityRendererRegistry.register(AmberColossi.TYPE, AmberColossusClient.Renderer::new);
      EntityRendererRegistry.register(AmberColossi.SHARD, c -> new ThrownItemRenderer(c, 0.75F, true));
   }

   public static final class Model extends GeoModel<AmberColossus> {
      public ResourceLocation getModelResource(GeoRenderState state) {
         return AmberColossi.id("entity/amber_colossus");
      }

      public ResourceLocation getTextureResource(GeoRenderState state) {
         return AmberColossusClient.texture(state);
      }

      public ResourceLocation getAnimationResource(AmberColossus entity) {
         return AmberColossi.id("entity/amber_colossus");
      }
   }

   public static final class Renderer extends GeoEntityRenderer<AmberColossus, LivingEntityRenderState> {
      public Renderer(Context context) {
         super(context, new AmberColossusClient.Model());
         this.shadowRadius = 1.1F;

         for (String bone : new String[]{"eyes", "amber_core", "back_crystals", "tail_core"}) {
            this.withRenderLayer(
               new CustomBoneTextureGeoLayer<AmberColossus, Void, LivingEntityRenderState>(this, bone, AmberColossi.id("textures/entity/amber_colossus.png")) {
                  protected ResourceLocation getTextureResource(LivingEntityRenderState state) {
                     return AmberColossusClient.texture(state);
                  }

                  protected RenderType getRenderType(LivingEntityRenderState state, ResourceLocation texture) {
                     return RenderTypes.eyes(texture);
                  }
               }
            );
         }
      }

      protected float getDeathMaxRotation(GeoRenderState state) {
         return 0.0F;
      }

      public void addRenderData(AmberColossus entity, Void related, LivingEntityRenderState state, float partial) {
         GeoRenderState geo = state;
         geo.addGeckolibData(AmberColossus.FURY_TICKET, entity.enraged());
         geo.addGeckolibData(AmberColossus.ACTION_TICKET, entity.action().ordinal());
      }
   }
}
