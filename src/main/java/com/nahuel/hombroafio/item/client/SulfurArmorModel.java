package com.nahuel.hombroafio.item.client;

import ar.hombrosafio.compat.cliente.GeoModel;
import ar.hombrosafio.compat.cliente.GeoRenderState;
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
