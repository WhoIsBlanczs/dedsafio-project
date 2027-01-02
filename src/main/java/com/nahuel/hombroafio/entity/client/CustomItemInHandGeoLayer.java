package com.nahuel.hombroafio.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

public class CustomItemInHandGeoLayer<T extends LivingEntity & GeoAnimatable, R> extends BlockAndItemGeoLayer<T> {
   private final String right;
   private final String left;

   @SuppressWarnings("unchecked")
   public CustomItemInHandGeoLayer(Context context, GeoRenderer<?> renderer, String rightHandBone, String leftHandBone) {
      super((GeoRenderer<T>)renderer);
      this.right = rightHandBone;
      this.left = leftHandBone;
   }

   protected ItemStack getStackForBone(GeoBone bone, T who) {
      boolean diestro = who.getMainArm() == HumanoidArm.RIGHT;
      if (bone.getName().equals(this.right)) {
         return diestro ? who.getMainHandItem() : who.getOffhandItem();
      } else {
         return bone.getName().equals(this.left) ? (diestro ? who.getOffhandItem() : who.getMainHandItem()) : null;
      }
   }

   protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, T who) {
      return bone.getName().equals(this.left) ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
   }

   protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, T who, MultiBufferSource buffers, float partial, int light, int overlay) {
      pose.pushPose();
      pose.translate((bone.getName().equals(this.left) ? -1.0F : 1.0F) / 16.0F, -0.625F, 0.0F);
      pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
      pose.translate(0.0F, 0.125F, -0.0625F);
      super.renderStackForBone(pose, bone, stack, who, buffers, partial, light, overlay);
      pose.popPose();
   }
}
