package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.ClockworkGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class ClockworkGolemRenderer extends GeoEntityRenderer<ClockworkGolemEntity, LivingEntityRenderState> {
   public ClockworkGolemRenderer(Context renderManager) {
      super(renderManager, new ClockworkGolemModel());
      this.shadowRadius = 1.0F;
   }

   public ResourceLocation getTextureLocation(ClockworkGolemEntity animatable) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/entity/clockwork_golem.png");
   }
}
