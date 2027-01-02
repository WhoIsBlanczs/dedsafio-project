package ar.hombrosafio;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;

public final class DormantMerchantModel<T extends GeoAnimatable> extends GeoModel<T> {
   private static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("hombrosafio", path);
   }

   public Identifier getModelResource(GeoRenderState state) {
      return id("entity/comerciante_apagado");
   }

   public Identifier getTextureResource(GeoRenderState state) {
      return id("textures/entity/comerciante.png");
   }

   public Identifier getAnimationResource(T animatable) {
      return id("entity/comerciante");
   }
}
