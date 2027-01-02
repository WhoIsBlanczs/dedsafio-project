package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.VoidStalkerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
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
