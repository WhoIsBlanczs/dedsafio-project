package ar.hombrosafio.wardenbow;

import ar.hombrosafio.compat.P;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments.Mutable;

public final class WardenBows implements ModInitializer {
   public static WardenBowItem BOW;
   public static EntityType<WardenEcho> ECHO;
   public static final ResourceKey<DamageType> ECHO_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, id("warden_echo"));

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public void onInitialize() {
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("warden_bow"));
      BOW = (WardenBowItem)Registry.register(
         BuiltInRegistries.ITEM,
         itemKey,
         new WardenBowItem(
            P.enchantable(new Properties().durability(999).rarity(Rarity.EPIC), 15).delayedComponent(DataComponents.ENCHANTMENTS, context -> {
               Mutable enchantments = new Mutable(ItemEnchantments.EMPTY);
               enchantments.set(context.getOrThrow(Enchantments.POWER), 6);
               enchantments.set(context.getOrThrow(Enchantments.INFINITY), 1);
               return enchantments.toImmutable();
            })
         )
      );
      ResourceKey<EntityType<?>> entityKey = ResourceKey.create(Registries.ENTITY_TYPE, id("warden_echo"));
      ECHO = (EntityType<WardenEcho>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         entityKey,
         P.build(Builder.of(WardenEcho::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(4).updateInterval(20), entityKey)
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)out -> out.accept(BOW));
   }
}
