package ar.hombrosafio;

import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public final class GreenMerchantRenderer extends GeoEntityRenderer<GreenMerchantEntity, LivingEntityRenderState> {
   public GreenMerchantRenderer(Context context) {
      super(context, new DefaultedEntityGeoModel(ResourceLocation.fromNamespaceAndPath("hombrosafio", "comerciante")));
      this.shadowRadius = 0.45F;
   }
}
