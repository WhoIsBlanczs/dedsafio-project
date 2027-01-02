package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledSpiderEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class DappledSpiderRenderer extends GeoEntityRenderer<DappledSpiderEntity, LivingEntityRenderState> {
   public DappledSpiderRenderer(Context renderManager) {
      super(renderManager, new DappledSpiderModel());
      this.shadowRadius = 0.8F;
      this.withRenderLayer(new AutoGlowingGeoLayer<DappledSpiderEntity, Void, LivingEntityRenderState>(this) {
         protected ResourceLocation getTextureResource(LivingEntityRenderState state) {
            return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/entity/dappled_spider_emissive.png");
         }
      });
   }
}
