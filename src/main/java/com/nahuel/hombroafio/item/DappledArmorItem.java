package com.nahuel.hombroafio.item;

import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;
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

public class DappledArmorItem extends net.minecraft.world.item.ArmorItem implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public DappledArmorItem(ar.hombrosafio.compat.ArmorMaterial material, ar.hombrosafio.compat.ArmorType type, Properties properties) {
      super(material.holder, type.viejo, material.props(properties, type));
      SingletonGeoAnimatable.registerSyncedAnimatable(this);
   }

   public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level level, Entity entity, int i$, boolean b$) {
      super.inventoryTick(stack, level, entity, i$, b$);
      if (!level.isClientSide()
         && entity instanceof LivingEntity living
         && living.getItemBySlot(EquipmentSlot.CHEST) == stack
         && living.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof DappledArmorItem
         && living.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DappledArmorItem
         && living.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof DappledArmorItem
         && living.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof DappledArmorItem) {
         living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false, true));
         living.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 0, false, false, true));
         living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      tooltip$.add(Component.translatable("tooltip.hombroafio.dappled_armor.set_bonus").withStyle(ChatFormatting.GOLD));
      tooltip$.add(Component.translatable("tooltip.hombroafio.dappled_armor.speed_boost").withStyle(ChatFormatting.YELLOW));
      tooltip$.add(Component.translatable("tooltip.hombroafio.dappled_armor.regeneration").withStyle(ChatFormatting.GREEN));
   }


   public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
   }

   public void createGeoRenderer(java.util.function.Consumer<software.bernie.geckolib.animatable.client.GeoRenderProvider> consumer) {
      consumer.accept(new software.bernie.geckolib.animatable.client.GeoRenderProvider() {
         private net.minecraft.client.model.HumanoidModel<?> dibujo;

         public <T extends net.minecraft.world.entity.LivingEntity> net.minecraft.client.model.HumanoidModel<?> getGeoArmorRenderer(T who, ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.client.model.HumanoidModel<T> original) {
            if (this.dibujo == null) {
               this.dibujo = new com.nahuel.hombroafio.item.client.DappledArmorRenderer();
            }

            return this.dibujo;
         }
      });
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
