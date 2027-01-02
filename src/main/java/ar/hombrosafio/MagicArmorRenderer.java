package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import ar.hombrosafio.compat.cliente.GeoRenderState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ar.hombrosafio.compat.cliente.HumanoidRenderState;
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
