package ar.hombrosafio;

import ar.hombrosafio.limbo.LimboHearts;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class CorazonLimbo extends Item {
   private CorazonLimbo(Properties var1) {
      super(var1);
   }

   public static void efecto(Level var0, LivingEntity var1) {
      if (!var0.isClientSide() && var1 instanceof ServerPlayer var2) {
         if (RouletteDifficultyChanges.limboHeartsOneBar()) {
            LimboHearts.restorePartly(var2, 20.0);
            var2.heal(20.0F);
         } else {
            LimboHearts.restore(var2);
            var2.setHealth(var2.getMaxHealth());
         }
      }
   }

   private static FoodProperties sinHambre() {
      return new Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build();
   }

   public static FoodProperties comida(FoodProperties var0, String var1) {
      return var1.equals("corazon_limbo") ? sinHambre() : var0;
   }

   private static Component texto() {
      return Component.translatable("tooltip.hombrosafio.heart.purple").withStyle(ChatFormatting.GRAY);
   }

   public static List<Component> lore(List<Component> var0) {
      return List.of(texto());
   }

   public static Object[] lineas(Object[] var0, String var1) {
      return var1.equals("corazon_limbo") ? new Object[]{texto()} : var0;
   }

   public static Item hexagonsafio() {
      ResourceKey var0 = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hexagonsafio2", "corazon_limbo"));
      return (Item)Registry.register(
         BuiltInRegistries.ITEM,
         var0,
         new CorazonLimbo(
            new Properties().food(sinHambre()).component(DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.6F).build())
         )
      );
   }

   public ItemStack finishUsingItem(ItemStack var1, Level var2, LivingEntity var3) {
      ItemStack var4 = super.finishUsingItem(var1, var2, var3);
      efecto(var2, var3);
      return var4;
   }

   public void appendHoverText(ItemStack var1, TooltipContext var2, java.util.List<Component> var4$, TooltipFlag var5) {
      Consumer<Component> var4 = var4$::add;
      var4.accept(texto());
   }
}
