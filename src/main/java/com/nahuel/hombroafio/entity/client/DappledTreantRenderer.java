package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledTreantEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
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
