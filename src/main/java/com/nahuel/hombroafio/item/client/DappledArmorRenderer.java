package com.nahuel.hombroafio.item.client;

import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.GeoArmorRenderer.RenderData;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.item.DappledArmorItem;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;

public class DappledArmorRenderer extends GeoArmorRenderer<DappledArmorItem, HumanoidRenderState> {
   public DappledArmorRenderer() {
      super(new DappledArmorModel());
      this.withRenderLayer(new AutoGlowingGeoLayer<DappledArmorItem, RenderData, HumanoidRenderState>(this) {
         protected ResourceLocation getTextureResource(HumanoidRenderState state) {
            return ResourceLocation.fromNamespaceAndPath("hombroafio", "textures/armor/dappled_armor_emissive.png");
         }
      });
   }
}
