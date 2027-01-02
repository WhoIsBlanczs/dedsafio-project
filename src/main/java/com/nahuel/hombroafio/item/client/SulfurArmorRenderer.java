package com.nahuel.hombroafio.item.client;

import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.GeoArmorRenderer.RenderData;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.item.SulfurArmorItem;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;

public class SulfurArmorRenderer extends GeoArmorRenderer<SulfurArmorItem, HumanoidRenderState> {
   public SulfurArmorRenderer() {
      super(new SulfurArmorModel());
      this.withRenderLayer(new AutoGlowingGeoLayer<SulfurArmorItem, RenderData, HumanoidRenderState>(this) {
         protected ResourceLocation getTextureResource(HumanoidRenderState state) {
            return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/armor/sulfur_armor_emissive.png");
         }
      });
   }
}
