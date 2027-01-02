package ar.hombrosafio;

import ar.hombrosafio.compat.ArmorMaterial;
import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ArmorType;
import ar.hombrosafio.gleba.GlebaResources.OrganicBow;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

public final class MagicTemplate {
   public static Item TEMPLATE;
   public static Item CRYSTAL;
   public static Item BLUE_CRYSTAL;
   public static Item ORANGE_CRYSTAL;
   public static Item YELLOW_CRYSTAL;
   public static Item GREEN_CRYSTAL;
   public static Item HELMET;
   public static Item CHESTPLATE;
   public static Item LEGGINGS;
   public static Item BOOTS;
   public static Item SWORD;
   public static Item BOW;
   public static final int BOW_POWER = 7;
   public static final int SWORD_DAMAGE = 20;
   public static final ArmorMaterial MATERIAL = new ArmorMaterial(
      320,
      Map.of(ArmorType.HELMET, 7, ArmorType.CHESTPLATE, 13, ArmorType.LEGGINGS, 11, ArmorType.BOOTS, 7),
      25,
      SoundEvents.ARMOR_EQUIP_NETHERITE,
      9.0F,
      0.25F,
      TagKey.create(Registries.ITEM, id("repairs_magic_armor")),
      id("magic")
   );
   public static final float FULL_SET_DAMAGE = 0.5F;
   public static final float PIECE_REDUCTION = 0.1575F;

   private MagicTemplate() {
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static void register() {
      TEMPLATE = item(
         "magic_upgrade_template",
         p -> new SmithingTemplateItem(
            Component.translatable("item.hombrosafio.magic_upgrade_template.applies_to"),
            Component.translatable("item.hombrosafio.magic_upgrade_template.ingredients"),
            Component.translatable("item.hombrosafio.magic_upgrade_template").withStyle(net.minecraft.ChatFormatting.GRAY),
            Component.translatable("item.hombrosafio.magic_upgrade_template.base_slot"),
            Component.translatable("item.hombrosafio.magic_upgrade_template.addition_slot"),
            List.of(
               ResourceLocation.withDefaultNamespace("container/slot/helmet"),
               ResourceLocation.withDefaultNamespace("container/slot/sword"),
               ResourceLocation.withDefaultNamespace("container/slot/bow"),
               ResourceLocation.withDefaultNamespace("container/slot/chestplate"),
               ResourceLocation.withDefaultNamespace("container/slot/leggings"),
               ResourceLocation.withDefaultNamespace("container/slot/boots")
            ),
            List.of(ResourceLocation.withDefaultNamespace("container/slot/amethyst_shard"))
         )
      );
      CRYSTAL = item("cristal_magia", p -> new Item(p.rarity(Rarity.RARE)));
      BLUE_CRYSTAL = item("cristal_magia_azul", p -> new Item(p.rarity(Rarity.RARE)));
      ORANGE_CRYSTAL = item("cristal_magia_naranja", p -> new Item(p.rarity(Rarity.RARE)));
      YELLOW_CRYSTAL = item("cristal_magia_amarillo", p -> new Item(p.rarity(Rarity.RARE)));
      GREEN_CRYSTAL = item("cristal_magia_verde", p -> new Item(p.rarity(Rarity.RARE)));
      HELMET = armor(ArmorType.HELMET);
      CHESTPLATE = armor(ArmorType.CHESTPLATE);
      LEGGINGS = armor(ArmorType.LEGGINGS);
      BOOTS = armor(ArmorType.BOOTS);
      SWORD = item("magic_sword", p -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.NETHERITE, p.rarity(Rarity.EPIC).fireResistant().attributes(net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.NETHERITE, 15, -2.4F)).durability(3600)));
      BOW = item("magic_bow", p -> new MagicTemplate.MagicBow(P.enchantable(p.durability(1500), 22).rarity(Rarity.EPIC)));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> {
         out.accept(CRYSTAL);
         out.accept(BLUE_CRYSTAL);
         out.accept(ORANGE_CRYSTAL);
         out.accept(YELLOW_CRYSTAL);
         out.accept(GREEN_CRYSTAL);
         out.accept(TEMPLATE);
      });
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)out -> {
         out.accept(SWORD);
         out.accept(BOW);
         out.accept(HELMET);
         out.accept(CHESTPLATE);
         out.accept(LEGGINGS);
         out.accept(BOOTS);
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (server.getTickCount() % 20 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               boolean changed = false;

               for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                  changed |= stripTrim(p.getInventory().getItem(i));
               }

               for (int i = 0; i < p.getEnderChestInventory().getContainerSize(); i++) {
                  stripTrim(p.getEnderChestInventory().getItem(i));
               }

               if (changed) {
                  p.inventoryMenu.broadcastChanges();
               }
            }

            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               if (p.isAlive() && fullSet(p)) {
                  p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false, true));
                  p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false, true));
               }
            }
         }
      });
   }

   public static boolean stripTrim(ItemStack stack) {
      if (HELMET != null
         && !stack.isEmpty()
         && (stack.is(HELMET) || stack.is(CHESTPLATE) || stack.is(LEGGINGS) || stack.is(BOOTS))
         && stack.has(DataComponents.TRIM)) {
         stack.remove(DataComponents.TRIM);
         return true;
      } else {
         return false;
      }
   }

   public static boolean fullSet(LivingEntity e) {
      return e.getItemBySlot(EquipmentSlot.HEAD).is(HELMET)
         && e.getItemBySlot(EquipmentSlot.CHEST).is(CHESTPLATE)
         && e.getItemBySlot(EquipmentSlot.LEGS).is(LEGGINGS)
         && e.getItemBySlot(EquipmentSlot.FEET).is(BOOTS);
   }

   public static float damageFactor(LivingEntity e, DamageSource source) {
      if (HELMET != null && e instanceof ServerPlayer && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
         int pieces = 0;
         if (e.getItemBySlot(EquipmentSlot.HEAD).is(HELMET)) {
            pieces++;
         }

         if (e.getItemBySlot(EquipmentSlot.CHEST).is(CHESTPLATE)) {
            pieces++;
         }

         if (e.getItemBySlot(EquipmentSlot.LEGS).is(LEGGINGS)) {
            pieces++;
         }

         if (e.getItemBySlot(EquipmentSlot.FEET).is(BOOTS)) {
            pieces++;
         }

         return 1.0F - pieces * 0.1575F;
      } else {
         return 1.0F;
      }
   }

   private static Item armor(ArmorType type) {
      String name = "magic_" + type.getName();
      boolean model = type == ArmorType.HELMET || type == ArmorType.CHESTPLATE;
      return item(
         name,
         p -> {
            Properties props = p.rarity(Rarity.EPIC)
               .fireResistant()
               .attributes(
                  MATERIAL.createAttributes(type)
                     .withModifierAdded(
                        Attributes.MAX_HEALTH, new AttributeModifier(id(name + "_health"), 2.0, Operation.ADD_VALUE), EquipmentSlotGroup.bySlot(type.getSlot())
                     )
               );
            return (Item)(model ? new MagicArmorItem(MATERIAL, type, props, type.getName()) : MATERIAL.pieza(type, props));
         }
      );
   }

   private static Item item(String path, Function<Properties, Item> factory) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(path));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, (Item)factory.apply(new Properties()));
   }

   public static final class MagicBow extends OrganicBow {
      MagicBow(Properties p) {
         super(p);
      }

      public static void ensurePower(ItemStack stack, RegistryAccess registries) {
         Reference<Enchantment> power = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.POWER);
         if (EnchantmentHelper.getItemEnchantmentLevel(power, stack) < 7) {
            stack.enchant(power, 7);
         }
      }

      public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level l$, Entity entity, int i$, boolean b$) {
      if (!(l$ instanceof net.minecraft.server.level.ServerLevel level)) return;
      EquipmentSlot slot = b$ ? EquipmentSlot.MAINHAND : entity instanceof net.minecraft.world.entity.LivingEntity v$ && v$.getOffhandItem() == stack ? EquipmentSlot.OFFHAND : null;
         super.inventoryTick(stack, level, entity, i$, b$);
         ensurePower(stack, level.registryAccess());
      }

      public void onCraftedBy(ItemStack stack, net.minecraft.world.level.Level l$, Player player) {
         super.onCraftedBy(stack, l$, player);
         ensurePower(stack, player.level().registryAccess());
      }
   }
}
