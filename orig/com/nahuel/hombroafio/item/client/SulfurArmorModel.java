package com.nahuel.hombroafio.item.client;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.nahuel.hombroafio.item.SulfurArmorItem;
import net.minecraft.resources.Identifier;

public class SulfurArmorModel extends GeoModel<SulfurArmorItem> {
   public Identifier getModelResource(GeoRenderState state) {
      return Identifier.fromNamespaceAndPath("hombroafio", "armor/sulfur_armor");
   }

   public Identifier getTextureResource(GeoRenderState state) {
      return Identifier.fromNamespaceAndPath("hombroafio", "textures/armor/sulfur_armor.png");
   }

   public Identifier getAnimationResource(SulfurArmorItem animatable) {
      return Identifier.fromNamespaceAndPath("hombroafio", "armor/sulfur_armor");
   }
}
