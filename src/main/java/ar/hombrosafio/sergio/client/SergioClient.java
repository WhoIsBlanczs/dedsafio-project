package ar.hombrosafio.sergio.client;

import ar.hombrosafio.sergio.SergioContent;
import ar.hombrosafio.sergio.SergioEntity;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.ResourceLocation;

public final class SergioClient implements ClientModInitializer {
   public void onInitializeClient() {
      EntityRendererRegistry.register(SergioContent.TYPE, SergioClient.Renderer::new);
   }

   static final class Renderer extends GeoEntityRenderer<SergioEntity, LivingEntityRenderState> {
      private static final Resource ICONS = new Resource(ResourceLocation.fromNamespaceAndPath("hombrosafio", "sergio_icons"));

      Renderer(Context context) {
         super(context, new DefaultedEntityGeoModel(ResourceLocation.fromNamespaceAndPath("hombrosafio", "sergio")));
         this.shadowRadius = 0.2F;
      }

      public boolean shouldShowName(SergioEntity entity, double distanceSq) {
         return distanceSq < 576.0 && !entity.isInvisible();
      }

      protected Component getNameTag(SergioEntity entity) {
         Component name = super.getNameTag(entity);
         int icon = entity.icon();
         if (name != null && icon > 0 && icon <= 3) {
            char glyph = (char)(57856 + (icon - 1) * 4 + entity.tickCount / 5 % 4);
            int w = Minecraft.getInstance().font.width(name);
            int before = Math.round(w / 2.0F) - 6;
            String layout = space(before) + glyph + space(-before - 13);
            return Component.empty().append(Component.literal(layout).withStyle(st -> st.withFont(ICONS).withColor(16777215))).append(name);
         } else {
            return name;
         }
      }

      private static String space(int px) {
         StringBuilder sb = new StringBuilder();
         int n = Math.abs(px);

         for (int i = 0; i < 7 && n > 0; n >>= 1) {
            if ((n & 1) != 0) {
               sb.append((char)((px < 0 ? 57904 : 57888) + i));
            }

            i++;
         }

         return sb.toString();
      }

      public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> pass, float width, float height) {
         super.scaleModelForRender(pass, width * 0.5F, height * 0.5F);
      }
   }
}
