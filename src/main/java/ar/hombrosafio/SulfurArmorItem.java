package ar.hombrosafio;

import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;

public final class SulfurArmorItem extends net.minecraft.world.item.ArmorItem implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final String model;

   public SulfurArmorItem(ar.hombrosafio.compat.ArmorType type, Properties properties, String model) {
      super(net.minecraft.world.item.ArmorMaterials.NETHERITE, type.viejo, properties.durability(type.getDurability(37)));
      this.model = model;
      SingletonGeoAnimatable.registerSyncedAnimatable(this);
   }


   public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
