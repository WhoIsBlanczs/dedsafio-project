package ar.hombrosafio;

import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public final class DormantMerchantRenderer extends GeoEntityRenderer<DormantMerchantEntity, EntityRenderState> {
   public DormantMerchantRenderer(Context context) {
      super(context, new DormantMerchantModel());
      this.shadowRadius = 0.45F;
   }
}
