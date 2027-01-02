package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledCreeperEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class DappledCreeperRenderer extends GeoEntityRenderer<DappledCreeperEntity, LivingEntityRenderState> {
   public DappledCreeperRenderer(Context renderManager) {
      super(renderManager, new DappledCreeperModel());
      this.shadowRadius = 0.5F;
      this.withRenderLayer(new AutoGlowingGeoLayer<DappledCreeperEntity, Void, LivingEntityRenderState>(this) {
         protected ResourceLocation getTextureResource(LivingEntityRenderState state) {
            return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/entity/dappled_creeper_emissive.png");
         }
      });
   }
}
