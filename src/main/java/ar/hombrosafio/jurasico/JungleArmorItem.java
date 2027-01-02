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

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
