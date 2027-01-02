package ar.hombrosafio.space;

import ar.hombrosafio.config.Settings;
import ar.hombrosafio.space.OxygenTanks.Tank;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec3;

public final class SpaceSuit {
   public static Item HELMET;
   public static Item CHESTPLATE;
   public static Item LEGGINGS;
   public static Item BOOTS;
   public static final int OXYGEN = 6000;
   public static final ResourceKey<EquipmentAsset> ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, Spaceflight.id("space_suit"));
   public static final double SUIT_PUSH = 0.045;
   public static final double SUIT_MAX = 1.0;
   public static final double BARE_PUSH = 0.008;
   public static final double BARE_MAX = 0.2;
   public static final double SUIT_RESPONSE = 0.1;
   public static final double SUIT_DAMPING = 0.86;
   private static final Component HINT = Component.literal("Con el traje completo volás en el espacio").withStyle(ChatFormatting.GRAY);

   public static void register() {
      ArmorMaterial material = new ArmorMaterial(
         25,
         Map.of(ArmorType.HELMET, 2, ArmorType.CHESTPLATE, 6, ArmorType.LEGGINGS, 5, ArmorType.BOOTS, 2),
         12,
         SoundEvents.ARMOR_EQUIP_IRON,
         1.0F,
         0.0F,
         TagKey.create(Registries.ITEM, Spaceflight.id("repairs_space_suit")),
         ASSET
      );
      HELMET = piece("space_suit_helmet", ArmorType.HELMET, material);
      LEGGINGS = piece("space_suit_leggings", ArmorType.LEGGINGS, material);
      BOOTS = piece("space_suit_boots", ArmorType.BOOTS, material);
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Spaceflight.id("space_suit_chestplate"));
      Equippable equip = Equippable.builder(EquipmentSlot.CHEST).setEquipSound(SoundEvents.ARMOR_EQUIP_IRON).setAsset(ASSET).setDamageOnHurt(false).build();
      CHESTPLATE = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         key,
         new SpaceSuit.Chest(
            new Properties().humanoidArmor(material, ArmorType.CHESTPLATE).durability(6000).component(DataComponents.EQUIPPABLE, equip)
         )
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)out -> {
         out.accept(HELMET);
         out.accept(CHESTPLATE);
         out.accept(LEGGINGS);
         out.accept(BOOTS);
      });
   }

   private static Item piece(String name, ArmorType type, ArmorMaterial material) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Spaceflight.id(name));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new SpaceSuit.Piece(new Properties().humanoidArmor(material, type)));
   }

   public static boolean fullSuit(LivingEntity who) {
      return who.getItemBySlot(EquipmentSlot.HEAD).is(HELMET)
         && who.getItemBySlot(EquipmentSlot.CHEST).is(CHESTPLATE)
         && who.getItemBySlot(EquipmentSlot.LEGS).is(LEGGINGS)
         && who.getItemBySlot(EquipmentSlot.FEET).is(BOOTS);
   }

   public static boolean fullSuitPiece(ItemStack stack, EquipmentSlot slot) {
      return switch (slot) {
         case HEAD -> stack.is(HELMET);
         case CHEST -> stack.is(CHESTPLATE);
         case LEGS -> stack.is(LEGGINGS);
         case FEET -> stack.is(BOOTS);
         default -> false;
      };
   }

   public static boolean floating(Player p) {
      return SpaceWorld.zeroGravity(p) && !p.isPassenger() && !p.isSpectator() && !p.getAbilities().flying;
   }

   public static boolean flying(Player p) {
      return floating(p) && fullSuit(p);
   }

   public static void travel(Player p, Vec3 input, boolean jumping) {
      boolean suit = fullSuit(p);
      Vec3 look = p.getLookAngle();
      Vec3 flat = Vec3.directionFromRotation(0.0F, p.getYRot());
      Vec3 left = new Vec3(flat.z, 0.0, -flat.x);
      Vec3 push = Vec3.ZERO;
      if (input.z > 0.0) {
         push = push.add(look);
      } else if (input.z < 0.0 && !suit) {
         push = push.subtract(look);
      }

      if (input.x != 0.0) {
         push = push.add(left.scale(Math.signum(input.x)));
      }

      if (jumping) {
         push = push.add(0.0, 1.0, 0.0);
      }

      if (p.isShiftKeyDown()) {
         push = push.add(0.0, -1.0, 0.0);
      }

      Vec3 v = p.getDeltaMovement();
      double suitMax = Settings.TRAJE_ESPACIAL_VELOCIDAD.get() / 20.0;
      if (suit) {
         if (input.z < 0.0) {
            v = v.scale(0.75);
         } else if (push.lengthSqr() > 1.0E-6) {
            Vec3 want = push.normalize().scale(suitMax);
            v = v.add(want.subtract(v).scale(0.1));
         } else {
            v = v.scale(0.86);
         }
      } else {
         if (push.lengthSqr() > 1.0E-6) {
            v = v.add(push.normalize().scale(0.008));
         }

         v = v.scale(0.95);
      }

      double max = suit ? suitMax : 0.2;
      if (v.length() > max) {
         v = v.normalize().scale(max);
      }

      if (v.lengthSqr() < 1.0E-6) {
         v = Vec3.ZERO;
      }

      p.setDeltaMovement(v);
      p.move(MoverType.SELF, v);
   }

   private SpaceSuit() {
   }

   public static final class Chest extends Tank {
      public Chest(Properties p) {
         super(p);
      }

      public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
         super.appendHoverText(stack, context, tooltip$, flag);
         tooltip.accept(SpaceSuit.HINT);
      }
   }

   public static final class Piece extends Item {
      public Piece(Properties p) {
         super(p);
      }

      public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
         super.appendHoverText(stack, context, tooltip$, flag);
         tooltip.accept(SpaceSuit.HINT);
      }
   }
}
