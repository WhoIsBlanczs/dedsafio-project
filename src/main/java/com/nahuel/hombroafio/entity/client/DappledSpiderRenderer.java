package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledSpiderEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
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
