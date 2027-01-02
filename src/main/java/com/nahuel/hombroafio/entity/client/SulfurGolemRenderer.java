package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.SulfurGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;

public class SulfurGolemRenderer extends GeoEntityRenderer<SulfurGolemEntity, LivingEntityRenderState> {
   public SulfurGolemRenderer(Context renderManager) {
      super(renderManager, new SulfurGolemModel());
      this.shadowRadius = 1.0F;
   }
}
