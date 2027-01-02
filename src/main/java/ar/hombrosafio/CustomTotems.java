package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.TooltipDisplay;
import ar.hombrosafio.config.Feature;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntriesAll;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class CustomTotems {
   public static Item HIERON_GOLLEM;
   public static Item EON;
   public static Item NUTRIA;
   public static Item GLEBANOIDE;
   public static Item LIMBO;
   public static Item YUNQUE;
   public static final ResourceLocation GOLEM_HEALTH = ResourceLocation.fromNamespaceAndPath("hombrosafio", "golem_totem_health");

   private CustomTotems() {
   }

   public static void register() {
      HIERON_GOLLEM = registerItem("totem_hieron_gollem");
      EON = registerItem("totem_eon");
      NUTRIA = registerItem("totem_nutria");
      GLEBANOIDE = registerItem("totem_glebanoide");
      LIMBO = registerItem("totem_limbo");
      YUNQUE = registerItem("totem_yunque");
      PayloadTypeRegistry.playS2C().register(TotemActivationPayload.TYPE, TotemActivationPayload.CODEC);
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> server.getPlayerList().getPlayers().forEach(CustomTotems::tickPassives));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register((ModifyEntries)output -> items().forEach(output::accept));
      CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((ModifyOutputAll)(tab, output) -> {
         output.getDisplayStacks().removeIf(stack -> stack.is(Items.TOTEM_OF_UNDYING));
         output.getSearchTabStacks().removeIf(stack -> stack.is(Items.TOTEM_OF_UNDYING));
      });
   }

   public static List<Item> items() {
      return List.of(HIERON_GOLLEM, EON, NUTRIA, GLEBANOIDE, LIMBO, YUNQUE);
   }

   private static Item registerItem(String path) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", path));
      Properties properties = new Properties()
         
         .stacksTo(1)
         .rarity(Rarity.UNCOMMON)
         .component(DataComponents.DEATH_PROTECTION, DeathProtection.TOTEM_OF_UNDYING);
      if (path.equals("totem_hieron_gollem")) {
         properties.component(
            DataComponents.ATTRIBUTE_MODIFIERS,
            ItemAttributeModifiers.builder()
               .add(Attributes.MAX_HEALTH, new AttributeModifier(GOLEM_HEALTH, 4.0, Operation.ADD_VALUE), EquipmentSlotGroup.OFFHAND)
               .build()
         );
      }

      return (Item)Registry.register(
         BuiltInRegistries.ITEM,
         key,
         new Item(properties) {
            public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
               super.appendHoverText(stack, context, tooltip$, flag);
               String ability = stack.is(CustomTotems.LIMBO)
                  ? "limbo"
                  : (stack.is(CustomTotems.EON) ? "eon" : (stack.is(CustomTotems.HIERON_GOLLEM) ? "golem" : (stack.is(CustomTotems.YUNQUE) ? "yunque" : null)));
               if (ability != null) {
                  tooltip.accept(Component.translatable("tooltip.hombrosafio.totem." + ability).withStyle(ChatFormatting.GRAY));
               }
            }
         }
      );
   }

   public static boolean hasLimbo(Player player) {
      return player.isAlive() && !player.isSpectator() && (player.getMainHandItem().is(LIMBO) || player.getOffhandItem().is(LIMBO));
   }

   public static boolean isLimboVision(MobEffectInstance effect) {
      return effect != null
         && effect.is(MobEffects.NIGHT_VISION)
         && effect.isInfiniteDuration()
         && effect.getAmplifier() == 0
         && effect.isAmbient()
         && !effect.isVisible();
   }

   public static void tickPassives(ServerPlayer player) {
      MobEffectInstance vision = player.getEffect(MobEffects.NIGHT_VISION);
      if (hasLimbo(player)) {
         if (vision == null) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, true, false, true));
         }
      } else if (isLimboVision(vision)) {
         player.removeEffect(MobEffects.NIGHT_VISION);
      }

      if (player.getHealth() > player.getMaxHealth()) {
         player.setHealth(player.getMaxHealth());
      }
   }

   public static ItemStack inventoryEon(Player player) {
      for (ItemStack stack : P.getNonEquipmentItems(player.getInventory())) {
         if (stack.is(EON) && stack.has(DataComponents.DEATH_PROTECTION)) {
            return stack;
         }
      }

      return ItemStack.EMPTY;
   }

   public static void notifyInventoryActivation(ServerPlayer player) {
      if (ServerPlayNetworking.canSend(player, TotemActivationPayload.TYPE)) {
         ServerPlayNetworking.send(player, new TotemActivationPayload());
      }
   }

   public static void repairEquippedItems(LivingEntity entity) {
      for (EquipmentSlot slot : EquipmentSlot.VALUES) {
         if (slot.isArmor() || slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isDamaged()) {
               stack.setDamageValue(0);
            }
         }
      }
   }

   public static boolean protects(ItemStack stack) {
      return stack.has(DataComponents.DEATH_PROTECTION) && (!stack.is(Items.TOTEM_OF_UNDYING) || !Feature.TOTEM_VANILLA_OFF.on());
   }
}
