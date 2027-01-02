package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.SulfurGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SulfurGolemRenderer extends GeoEntityRenderer<SulfurGolemEntity, LivingEntityRenderState> {
   public SulfurGolemRenderer(Context renderManager) {
      super(renderManager, new SulfurGolemModel());
      this.shadowRadius = 1.0F;
   }
}
