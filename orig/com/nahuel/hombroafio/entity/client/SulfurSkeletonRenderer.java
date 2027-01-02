package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.SulfurSkeletonEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SulfurSkeletonRenderer extends GeoEntityRenderer<SulfurSkeletonEntity, LivingEntityRenderState> {
   public SulfurSkeletonRenderer(Context renderManager) {
      super(renderManager, new SulfurSkeletonModel());
      this.shadowRadius = 0.5F;
      this.withRenderLayer(new CustomItemInHandGeoLayer(renderManager, this, "right_arm", "left_arm"));
   }
}
