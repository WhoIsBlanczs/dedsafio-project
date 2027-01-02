package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.ClockworkGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class ClockworkGolemRenderer extends GeoEntityRenderer<ClockworkGolemEntity, LivingEntityRenderState> {
   public ClockworkGolemRenderer(Context renderManager) {
      super(renderManager, new ClockworkGolemModel());
      this.shadowRadius = 1.0F;
   }

   public Identifier getTextureLocation(ClockworkGolemEntity animatable) {
      return Identifier.fromNamespaceAndPath("hombroafio", "textures/entity/clockwork_golem.png");
   }
}
