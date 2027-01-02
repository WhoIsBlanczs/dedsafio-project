package ar.hombrosafio;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.ResourceLocation;

public final class DormantMerchantModel<T extends GeoAnimatable> extends GeoModel<T> {
   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public ResourceLocation getModelResource(GeoRenderState state) {
      return id("entity/comerciante_apagado");
   }

   public ResourceLocation getTextureResource(GeoRenderState state) {
      return id("textures/entity/comerciante.png");
   }

   public ResourceLocation getAnimationResource(T animatable) {
      return id("entity/comerciante");
   }
}
