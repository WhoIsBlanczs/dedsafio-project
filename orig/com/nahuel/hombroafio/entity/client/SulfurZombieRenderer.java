package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.nahuel.hombroafio.entity.custom.SulfurZombieEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SulfurZombieRenderer extends GeoEntityRenderer<SulfurZombieEntity, LivingEntityRenderState> {
   public SulfurZombieRenderer(Context renderManager) {
      super(renderManager, new SulfurZombieModel());
      this.shadowRadius = 0.5F;
      this.withRenderLayer(new CustomItemInHandGeoLayer(renderManager, this, "right_arm", "left_arm"));
   }
}
