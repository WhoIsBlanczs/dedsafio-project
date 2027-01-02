package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.SulfurSkeletonEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;

public class SulfurSkeletonRenderer extends GeoEntityRenderer<SulfurSkeletonEntity, LivingEntityRenderState> {
   public SulfurSkeletonRenderer(Context renderManager) {
      super(renderManager, new SulfurSkeletonModel());
      this.shadowRadius = 0.5F;
      this.withRenderLayer(new CustomItemInHandGeoLayer(renderManager, this, "right_arm", "left_arm"));
   }
}
