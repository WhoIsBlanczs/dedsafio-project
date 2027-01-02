package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import ar.hombrosafio.compat.cliente.EntityRenderState;

public final class DormantMerchantRenderer extends GeoEntityRenderer<DormantMerchantEntity, EntityRenderState> {
   public DormantMerchantRenderer(Context context) {
      super(context, new DormantMerchantModel());
      this.shadowRadius = 0.45F;
   }
}
