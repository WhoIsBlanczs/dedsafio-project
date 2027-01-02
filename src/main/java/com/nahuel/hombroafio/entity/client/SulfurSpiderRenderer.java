package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.SulfurSpiderEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SulfurSpiderRenderer extends GeoEntityRenderer<SulfurSpiderEntity, LivingEntityRenderState> {
   public SulfurSpiderRenderer(Context renderManager) {
      super(renderManager, new SulfurSpiderModel());
      this.shadowRadius = 0.7F;
   }
}
