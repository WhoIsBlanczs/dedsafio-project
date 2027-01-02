package com.nahuel.hombroafio.item.client;

import ar.hombrosafio.compat.cliente.GeoModel;
import ar.hombrosafio.compat.cliente.GeoRenderState;
import com.nahuel.hombroafio.item.DappledArmorItem;
import net.minecraft.resources.ResourceLocation;

public class DappledArmorModel extends GeoModel<DappledArmorItem> {
   public ResourceLocation getModelResource(GeoRenderState state) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "armor/dappled_armor");
   }

   public ResourceLocation getTextureResource(GeoRenderState state) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/armor/dappled_armor.png");
   }

   public ResourceLocation getAnimationResource(DappledArmorItem animatable) {
      return ResourceLocation.fromNamespaceAndPath("hombroafio", "armor/dappled_armor");
   }
}
