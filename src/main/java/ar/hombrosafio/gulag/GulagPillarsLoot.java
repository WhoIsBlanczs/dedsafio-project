package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class GulagPillarsLoot {
   private static List<Item> pool;

   public static List<Item> items() {
      if (pool == null) {
         pool = BuiltInRegistries.ITEM.stream().filter(var0 -> SoloVanilla.sirve(var0)).toList();
      }

      return pool;
   }

   public static ItemStack roll(RandomSource random) {
      List<Item> items = items();
      ItemStack stack = new ItemStack((ItemLike)items.get(random.nextInt(items.size())));
      FoodProperties food = (FoodProperties)stack.get(DataComponents.FOOD);
      int amount = stack.getItem() instanceof BlockItem ? 16 : (food != null ? 4 : 1);
      stack.setCount(Math.min(amount, stack.getMaxStackSize()));
      if (food != null) {
         stack.set(DataComponents.FOOD, new FoodProperties(food.nutrition(), food.saturation(), true, food.eatSeconds(), food.usingConvertsTo(), food.effects()));
      }

      return stack;
   }

   public static void give(ServerPlayer player) {
      ItemStack item = roll(player.getRandom());
      if (!player.getInventory().add(item)) {
         P.sendOverlayMessage(player, Component.literal("Inventario lleno: no entró el objeto de esta entrega."));
      }

      player.getInventory().setChanged();
      player.inventoryMenu.broadcastChanges();
   }
}
