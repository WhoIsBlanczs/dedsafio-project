package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.SulfurCreeperEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class SulfurCreeperRenderer extends GeoEntityRenderer<SulfurCreeperEntity, LivingEntityRenderState> {
   public SulfurCreeperRenderer(Context renderManager) {
      super(renderManager, new SulfurCreeperModel());
      this.shadowRadius = 0.5F;
   }

   public ResourceLocation getTextureLocation(SulfurCreeperEntity animatable) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/entity/sulfur_creeper.png");
   }
}
