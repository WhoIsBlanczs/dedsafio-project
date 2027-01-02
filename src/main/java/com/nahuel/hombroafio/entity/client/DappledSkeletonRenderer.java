package com.nahuel.hombroafio.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledSkeletonEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public class DappledSkeletonRenderer extends GeoEntityRenderer<DappledSkeletonEntity, LivingEntityRenderState> {
   public DappledSkeletonRenderer(Context renderManager) {
      super(renderManager, new DappledSkeletonModel());
      this.shadowRadius = 0.5F;
      this.withRenderLayer(new CustomItemInHandGeoLayer(renderManager, this, "right_arm", "left_arm"));
      this.withRenderLayer(new AutoGlowingGeoLayer<DappledSkeletonEntity, Void, LivingEntityRenderState>(this) {
         protected ResourceLocation getTextureResource(LivingEntityRenderState state) {
            return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/entity/dappled_skeleton_emissive.png");
         }
      });
   }
}
