package com.nahuel.hombroafio.item.client;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.nahuel.hombroafio.item.DappledArmorItem;
import net.minecraft.resources.Identifier;

public class DappledArmorModel extends GeoModel<DappledArmorItem> {
   public Identifier getModelResource(GeoRenderState state) {
      return Identifier.fromNamespaceAndPath("hombroafio", "armor/dappled_armor");
   }

   public Identifier getTextureResource(GeoRenderState state) {
      return Identifier.fromNamespaceAndPath("hombroafio", "textures/armor/dappled_armor.png");
   }

   public Identifier getAnimationResource(DappledArmorItem animatable) {
      return Identifier.fromNamespaceAndPath("hombroafio", "armor/dappled_armor");
   }
}
