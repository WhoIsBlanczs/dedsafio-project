package ar.hombrosafio;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public final class GreenMerchantRenderer extends GeoEntityRenderer<GreenMerchantEntity, LivingEntityRenderState> {
   public GreenMerchantRenderer(Context context) {
      super(context, new DefaultedEntityGeoModel(ResourceLocation.fromNamespaceAndPath("hombrosafio", "comerciante")));
      this.shadowRadius = 0.45F;
   }
}
