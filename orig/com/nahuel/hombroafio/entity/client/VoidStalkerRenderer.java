package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.VoidStalkerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class VoidStalkerRenderer extends GeoEntityRenderer<VoidStalkerEntity, LivingEntityRenderState> {
   public VoidStalkerRenderer(Context renderManager) {
      super(renderManager, new VoidStalkerModel());
      this.shadowRadius = 0.6F;
   }

   public Identifier getTextureLocation(VoidStalkerEntity animatable) {
      return Identifier.fromNamespaceAndPath("hombroafio", "textures/entity/void_stalker.png");
   }
}
