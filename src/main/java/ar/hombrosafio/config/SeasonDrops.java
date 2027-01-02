package ar.hombrosafio.config;

import ar.hombrosafio.WardenHeart;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;
import java.util.function.DoubleSupplier;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents.ModifyDrops;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class SeasonDrops {
   private static final ResourceLocation WARDEN = ResourceLocation.withDefaultNamespace("entities/warden");
   private static final Set<String> DINOSAURS = Set.of(
      "rexodon", "titanodon", "toxilofo", "veloxar", "espinotor", "ancient_mosquito", "plant_minion", "jurassic_creeper"
   );
   private static final Set<String> BOSSES = Set.of("amber_colossus", "carnivorous_queen", "piglin_juggernaut", "nuclear_creeper", "gleba_devourer");

   private SeasonDrops() {
   }

   public static void register() {
      LootTableEvents.MODIFY_DROPS.register((ModifyDrops)(table, context, drops) -> {
         ResourceLocation key = (ResourceLocation)table.unwrapKey().map(k -> k.identifier()).orElse(null);
         if (key != null) {
            if (key.equals(WARDEN)) {
               int hearts = Feature.CORAZON_WARDEN.on() ? Settings.CORAZON_WARDEN.getInt() : 0;
               if (hearts > 0 && WardenHeart.ITEM != null) {
                  drops.add(new ItemStack(WardenHeart.ITEM, hearts));
               }
            } else {
               Setting multiplier = group(key);
               if (multiplier != null) {
                  scale(drops, multiplier.get(), () -> context.getRandom().nextDouble());
               }
            }
         }
      });
   }

   public static Setting group(ResourceLocation key) {
      if (key.getNamespace().equals("hombrosafio") && key.getPath().startsWith("entities/")) {
         String name = key.getPath().substring("entities/".length());
         if (BOSSES.contains(name)) {
            return Settings.DROPS_JEFES;
         } else if (DINOSAURS.contains(name)) {
            return Settings.DROPS_DINOSAURIOS;
         } else if (name.startsWith("crypt_")) {
            return Settings.DROPS_CRIPTA;
         } else {
            return !name.startsWith("gleba_") && !name.equals("yellow_creeper") && !name.equals("blood_nautilus") ? null : Settings.DROPS_GLEBA;
         }
      } else {
         return null;
      }
   }

   public static void scale(List<ItemStack> drops, double multiplier, DoubleSupplier random) {
      if (multiplier != 1.0) {
         ListIterator<ItemStack> it = drops.listIterator();

         while (it.hasNext()) {
            ItemStack stack = (ItemStack)it.next();
            if (!stack.isEmpty()) {
               double exact = stack.getCount() * multiplier;
               int count = (int)Math.floor(exact);
               if (random.getAsDouble() < exact - count) {
                  count++;
               }

               if (count <= 0) {
                  it.remove();
               } else {
                  int max = stack.getMaxStackSize();
                  ItemStack original = stack.copy();
                  stack.setCount(Math.min(count, max));
                  count -= stack.getCount();

                  while (count > 0) {
                     ItemStack extra = original.copyWithCount(Math.min(count, max));
                     it.add(extra);
                     count -= extra.getCount();
                  }
               }
            }
         }
      }
   }
}
