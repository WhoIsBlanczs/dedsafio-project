package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledCreeperEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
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
