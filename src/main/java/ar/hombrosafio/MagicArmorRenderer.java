package ar.hombrosafio;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public final class MagicArmorRenderer extends GeoArmorRenderer<MagicArmorItem, HumanoidRenderState> {
   public MagicArmorRenderer(String piece) {
      super(new MagicArmorRenderer.ArmorModel(piece));
   }

   private static final class ArmorModel extends GeoModel<MagicArmorItem> {
      private final String piece;

      ArmorModel(String piece) {
         this.piece = piece;
      }

      public ResourceLocation getModelResource(GeoRenderState state) {
         return id("armor/magic_" + this.piece);
      }

      public ResourceLocation getTextureResource(GeoRenderState state) {
         return id("textures/armor/magic.png");
      }

      public ResourceLocation getAnimationResource(MagicArmorItem item) {
         return id("armor/magic");
      }

      private static ResourceLocation id(String path) {
         return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
      }
   }
}
