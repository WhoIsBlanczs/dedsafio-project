package com.nahuel.hombroafio.item.client;

import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoArmorRenderer.RenderData;
import software.bernie.geckolib.renderer.GeoRenderer;
import ar.hombrosafio.compat.cliente.AutoGlowingGeoLayer;
import com.nahuel.hombroafio.item.DappledArmorItem;
import ar.hombrosafio.compat.cliente.HumanoidRenderState;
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
