package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.entity.custom.DappledSkeletonEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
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
