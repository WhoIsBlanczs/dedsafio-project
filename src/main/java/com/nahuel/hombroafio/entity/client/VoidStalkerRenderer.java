package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.VoidStalkerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class VoidStalkerRenderer extends GeoEntityRenderer<VoidStalkerEntity, LivingEntityRenderState> {
   public VoidStalkerRenderer(Context renderManager) {
      super(renderManager, new VoidStalkerModel());
      this.shadowRadius = 0.6F;
   }

   public ResourceLocation getTextureLocation(VoidStalkerEntity animatable) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/entity/void_stalker.png");
   }
}
