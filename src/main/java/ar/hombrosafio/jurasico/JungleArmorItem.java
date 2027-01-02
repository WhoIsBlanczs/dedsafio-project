package ar.hombrosafio.jurasico;

import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;

public final class JungleArmorItem extends net.minecraft.world.item.ArmorItem implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final String piece;

   public JungleArmorItem(ar.hombrosafio.compat.ArmorMaterial material, ar.hombrosafio.compat.ArmorType type, Properties properties, String piece) {
      super(material.holder, type.viejo, material.props(properties, type));
      this.piece = piece;
      SingletonGeoAnimatable.registerSyncedAnimatable(this);
   }


   public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
   }

   public void createGeoRenderer(java.util.function.Consumer<software.bernie.geckolib.animatable.client.GeoRenderProvider> consumer) {
      consumer.accept(new software.bernie.geckolib.animatable.client.GeoRenderProvider() {
         private net.minecraft.client.model.HumanoidModel<?> dibujo;

         public <T extends net.minecraft.world.entity.LivingEntity> net.minecraft.client.model.HumanoidModel<?> getGeoArmorRenderer(T who, ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.client.model.HumanoidModel<T> original) {
            if (this.dibujo == null) {
               this.dibujo = new ar.hombrosafio.jurasico.client.JungleArmorRenderer(JungleArmorItem.this.piece);
            }

            return this.dibujo;
         }
      });
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
