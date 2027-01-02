package com.nahuel.hombroafio.item.client;

import ar.hombrosafio.compat.cliente.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.item.SulfurArmorItem;
import ar.hombrosafio.compat.cliente.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;

public class SulfurArmorRenderer extends GeoArmorRenderer<SulfurArmorItem, HumanoidRenderState> {
   public SulfurArmorRenderer() {
      super(new SulfurArmorModel());
      this.withRenderLayer(new AutoGlowingGeoLayer<SulfurArmorItem, Void, HumanoidRenderState>(this) {
         protected ResourceLocation getTextureResource(HumanoidRenderState state) {
            return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/armor/sulfur_armor_emissive.png");
         }
      });
   }
}
