package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.SulfurSpiderEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;

public class SulfurSpiderRenderer extends GeoEntityRenderer<SulfurSpiderEntity, LivingEntityRenderState> {
   public SulfurSpiderRenderer(Context renderManager) {
      super(renderManager, new SulfurSpiderModel());
      this.shadowRadius = 0.7F;
   }
}
