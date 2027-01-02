package com.nahuel.hombroafio.entity.client;

import ar.hombrosafio.compat.cliente.C;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import ar.hombrosafio.compat.cliente.GeoRenderState;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.ItemInHandGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import ar.hombrosafio.compat.cliente.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;
import ar.hombrosafio.compat.cliente.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;

public class CustomItemInHandGeoLayer<T extends LivingEntity & GeoAnimatable, R extends GeoRenderState> extends ItemInHandGeoLayer<T, Void, R> {
   public CustomItemInHandGeoLayer(Context context, GeoRenderer<T, Void, R> renderer, String rightHandBone, String leftHandBone) {
      super(context, renderer, rightHandBone, leftHandBone);
   }

   protected void submitItemStackRender(
      PoseStack poseStack,
      GeoBone bone,
      ItemStackRenderState renderState,
      ItemDisplayContext displayContext,
      R geoRenderState,
      SubmitNodeCollector collector,
      int light
   ) {
      if (!renderState.isEmpty()) {
         poseStack.pushPose();
         boolean isLeft = displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
         poseStack.translate((isLeft ? -1.0F : 1.0F) / 16.0F, -0.625F, 0.0F);
         C.rotateDegrees(poseStack, Axis.XP, -90.0F);
         poseStack.translate(0.0F, 0.125F, -0.0625F);
         int outlineColor = 0;
         if (geoRenderState instanceof EntityRenderState entityRenderState) {
            outlineColor = entityRenderState.outlineColor;
         }

         renderState.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, outlineColor);
         poseStack.popPose();
      }
   }
}
