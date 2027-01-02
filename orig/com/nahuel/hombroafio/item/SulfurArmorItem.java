package com.nahuel.hombroafio.item;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.util.GeckoLibUtil;
import com.nahuel.hombroafio.item.client.SulfurArmorRenderer;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;

public class SulfurArmorItem extends Item implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public SulfurArmorItem(Properties properties) {
      super(properties);
      SingletonGeoAnimatable.registerSyncedAnimatable(this);
   }

   public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
      super.inventoryTick(stack, level, entity, slot);
      if (slot == EquipmentSlot.CHEST
         && entity instanceof LivingEntity living
         && living.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SulfurArmorItem
         && living.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SulfurArmorItem
         && living.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof SulfurArmorItem
         && living.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof SulfurArmorItem) {
         living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false, true));
         if (living.isOnFire()) {
            living.clearFire();
         }
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
      tooltip.accept(Component.translatable("tooltip.hombroafio.sulfur_armor.set_bonus").withStyle(ChatFormatting.GOLD));
      tooltip.accept(Component.translatable("tooltip.hombroafio.sulfur_armor.fire_immunity").withStyle(ChatFormatting.YELLOW));
   }

   public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
      consumer.accept(new GeoRenderProvider() {
         private SulfurArmorRenderer renderer;

         public GeoArmorRenderer<?, ?> getGeoArmorRenderer(ItemStack itemStack, EquipmentSlot equipmentSlot) {
            if (this.renderer == null) {
               this.renderer = new SulfurArmorRenderer();
            }

            return this.renderer;
         }
      });
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
