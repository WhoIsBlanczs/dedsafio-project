package ar.hombrosafio;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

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

      public Identifier getModelResource(GeoRenderState state) {
         return id("armor/magic_" + this.piece);
      }

      public Identifier getTextureResource(GeoRenderState state) {
         return id("textures/armor/magic.png");
      }

      public Identifier getAnimationResource(MagicArmorItem item) {
         return id("armor/magic");
      }

      private static Identifier id(String path) {
         return Identifier.fromNamespaceAndPath("hombrosafio", path);
      }
   }
}
