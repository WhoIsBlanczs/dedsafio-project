package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoArmorRenderer.ArmorSegment;
import ar.hombrosafio.compat.cliente.GeoRenderState;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ar.hombrosafio.compat.cliente.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

@Environment(EnvType.CLIENT)
public final class SulfurArmorRenderer extends GeoArmorRenderer<SulfurArmorItem, HumanoidRenderState> {
   public SulfurArmorRenderer(String piece) {
      super(new SulfurArmorRenderer.ArmorModel(piece));
   }

   public List<ArmorSegment> getSegmentsForSlot(HumanoidRenderState state, EquipmentSlot slot) {
      return slot == EquipmentSlot.LEGS ? List.of(ArmorSegment.CHEST, ArmorSegment.LEFT_LEG, ArmorSegment.RIGHT_LEG) : super.getSegmentsForSlot(state, slot);
   }

   private static final class ArmorModel extends GeoModel<SulfurArmorItem> {
      private final String piece;

      ArmorModel(String piece) {
         this.piece = piece;
      }

      public ResourceLocation getModelResource(GeoRenderState state) {
         return id("armor/sulfur_" + this.piece);
      }

      public ResourceLocation getTextureResource(GeoRenderState state) {
         return id("textures/armor/sulfur_v3.png");
      }

      public ResourceLocation getAnimationResource(SulfurArmorItem item) {
         return id("armor/sulfur");
      }

      private static ResourceLocation id(String path) {
         return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
      }
   }
}
