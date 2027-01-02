package com.nahuel.hombroafio.item.client;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.nahuel.hombroafio.item.SulfurArmorItem;
import net.minecraft.resources.ResourceLocation;

public class SulfurArmorModel extends GeoModel<SulfurArmorItem> {
   public ResourceLocation getModelResource(GeoRenderState state) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "armor/sulfur_armor");
   }

   public ResourceLocation getTextureResource(GeoRenderState state) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/armor/sulfur_armor.png");
   }

   public ResourceLocation getAnimationResource(SulfurArmorItem animatable) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "armor/sulfur_armor");
   }
}
