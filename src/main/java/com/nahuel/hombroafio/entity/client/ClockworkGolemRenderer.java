package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.ClockworkGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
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
