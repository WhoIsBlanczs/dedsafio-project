package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledTreantEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class DappledTreantRenderer extends GeoEntityRenderer<DappledTreantEntity, LivingEntityRenderState> {
   public DappledTreantRenderer(Context renderManager) {
      super(renderManager, new DappledTreantModel());
      this.shadowRadius = 1.2F;
      this.withRenderLayer(new AutoGlowingGeoLayer<DappledTreantEntity, Void, LivingEntityRenderState>(this) {
         protected ResourceLocation getTextureResource(LivingEntityRenderState state) {
            return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/entity/dappled_treant_emissive.png");
         }
      });
   }
}
