package ar.hombrosafio.jurasico.client;

import ar.hombrosafio.jurasico.JungleArmorItem;
import ar.hombrosafio.jurasico.JurassicContent;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.GeoArmorRenderer.ArmorSegment;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.List;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

public final class JungleArmorRenderer extends GeoArmorRenderer<JungleArmorItem, HumanoidRenderState> {
   public JungleArmorRenderer(String piece) {
      super(new JungleArmorRenderer.ArmorModel(piece));
   }

   public List<ArmorSegment> getSegmentsForSlot(HumanoidRenderState state, EquipmentSlot slot) {
      return slot == EquipmentSlot.LEGS ? List.of(ArmorSegment.CHEST, ArmorSegment.LEFT_LEG, ArmorSegment.RIGHT_LEG) : super.getSegmentsForSlot(state, slot);
   }

   private static final class ArmorModel extends GeoModel<JungleArmorItem> {
      private final String piece;

      ArmorModel(String piece) {
         this.piece = piece;
      }

      public ResourceLocation getModelResource(GeoRenderState state) {
         return JurassicContent.id("armor/jungle_" + this.piece);
      }

      public ResourceLocation getTextureResource(GeoRenderState state) {
         return JurassicContent.id("textures/armor/jungle_flat.png");
      }

      public ResourceLocation getAnimationResource(JungleArmorItem item) {
         return JurassicContent.id("armor/jungle");
      }
   }
}
