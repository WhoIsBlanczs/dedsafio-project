package ar.hombrosafio;

import ar.hombrosafio.limbo.LimboHearts;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.CopyFrom;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class HeartItems {
   public static Item RED;
   public static Item GOLD;
   public static Item PURPLE;
   public static final ResourceLocation HEALTH_BONUS = ResourceLocation.fromNamespaceAndPath("hombrosafio", "red_heart_bonus");
   public static final int GOLD_DURATION = 3600;
   private static final float ONE_BAR = 20.0F;

   private HeartItems() {
   }

   public static void register() {
      RED = register("corazon_rojo", HeartItems.Kind.RED);
      GOLD = register("corazon_dorado", HeartItems.Kind.GOLD);
      PURPLE = register("corazon_morado", HeartItems.Kind.PURPLE);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register((ModifyEntries)output -> {
         output.accept(RED);
         output.accept(GOLD);
         output.accept(PURPLE);
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (entity instanceof ServerPlayer player) {
            clearRedHeartBonus(player);
         }
      });
      ServerPlayerEvents.COPY_FROM.register((CopyFrom)(oldPlayer, newPlayer, alive) -> {
         if (!alive) {
            clearRedHeartBonus(newPlayer);
            newPlayer.setHealth(newPlayer.getMaxHealth());
         } else {
            AttributeModifier bonus = oldPlayer.getAttribute(Attributes.MAX_HEALTH).getModifier(HEALTH_BONUS);
            if (bonus != null) {
               newPlayer.getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(bonus);
            }
         }
      });
   }

   public static void clearRedHeartBonus(ServerPlayer player) {
      player.getAttribute(Attributes.MAX_HEALTH).removeModifier(HEALTH_BONUS);
      if (player.getHealth() > player.getMaxHealth()) {
         player.setHealth(player.getMaxHealth());
      }
   }

   private static Item register(String path, HeartItems.Kind kind) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", path));
      return (Item)Registry.register(
         BuiltInRegistries.ITEM,
         key,
         new HeartItems.HeartItem(
            kind,
            new Properties()
               
               .food(new Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build())
               .component(DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.6F).build())
         )
      );
   }

   private static final class HeartItem extends Item {
      private final HeartItems.Kind kind;

      private HeartItem(HeartItems.Kind kind, Properties properties) {
         super(properties);
         this.kind = kind;
      }

      public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
         ItemStack result = super.finishUsingItem(stack, level, entity);
         if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            switch (this.kind) {
               case RED:
                  AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);
                  AttributeModifier previous = attribute.getModifier(HeartItems.HEALTH_BONUS);
                  double amount = (previous == null ? 0.0 : previous.amount()) + 2.0;
                  attribute.addOrReplacePermanentModifier(new AttributeModifier(HeartItems.HEALTH_BONUS, amount, Operation.ADD_VALUE));
                  player.heal(2.0F);
                  break;
               case GOLD:
                  player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 3600, 3));
                  player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 16.0F));
                  break;
               case PURPLE:
                  if (RouletteDifficultyChanges.limboHeartsOneBar()) {
                     LimboHearts.restorePartly(player, 20.0);
                     player.heal(20.0F);
                  } else {
                     LimboHearts.restore(player);
                     player.setHealth(player.getMaxHealth());
                  }
            }
         }

         return result;
      }

      public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
         super.appendHoverText(stack, context, tooltip$, flag);
         tooltip.accept(Component.translatable("tooltip.hombrosafio.heart." + this.kind.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
      }
   }

   private enum Kind {
      RED,
      GOLD,
      PURPLE;
   }
}
