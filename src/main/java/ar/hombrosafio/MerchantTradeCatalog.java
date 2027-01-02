package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;

public final class MerchantTradeCatalog {
   public static final Codec<List<MerchantTradeCatalog.Buy>> CODEC = MerchantTradeCatalog.Buy.CODEC.listOf();
   private static final List<List<MerchantTradeCatalog.Choice>> POOLS = List.of(
      List.of(
         new MerchantTradeCatalog.Choice("minecraft:stick", 48, 64),
         new MerchantTradeCatalog.Choice("minecraft:bamboo", 17, 22),
         new MerchantTradeCatalog.Choice("minecraft:sweet_berries", 24, 40),
         new MerchantTradeCatalog.Choice("minecraft:coal", 4, 8)
      ),
      List.of(
         new MerchantTradeCatalog.Choice("minecraft:wheat", 20, 32),
         new MerchantTradeCatalog.Choice("minecraft:leather", 6, 10),
         new MerchantTradeCatalog.Choice("hombrosafio:resin_fruit", 12, 20),
         new MerchantTradeCatalog.Choice("hombrosafio:pod_fruit", 12, 20),
         new MerchantTradeCatalog.Choice("hombrosafio:ancient_melon", 8, 14)
      ),
      List.of(
         new MerchantTradeCatalog.Choice("hombrosafio:amber", 4, 8),
         new MerchantTradeCatalog.Choice("hombrosafio:pale_crystal", 4, 8),
         new MerchantTradeCatalog.Choice("minecraft:iron_ingot", 4, 8),
         new MerchantTradeCatalog.Choice("minecraft:gold_ingot", 3, 6),
         new MerchantTradeCatalog.Choice("minecraft:obsidian", 6, 10)
      )
   );

   private MerchantTradeCatalog() {
   }

   public static List<MerchantTradeCatalog.Buy> roll(RandomSource random) {
      ArrayList<MerchantTradeCatalog.Buy> catalog = new ArrayList(6);

      for (List<MerchantTradeCatalog.Choice> pool : POOLS) {
         int first = random.nextInt(pool.size());
         int second = random.nextInt(pool.size() - 1);
         if (second >= first) {
            second++;
         }

         catalog.add(((MerchantTradeCatalog.Choice)pool.get(first)).roll(random));
         catalog.add(((MerchantTradeCatalog.Choice)pool.get(second)).roll(random));
      }

      return List.copyOf(catalog);
   }

   public static boolean isValid(List<MerchantTradeCatalog.Buy> catalog) {
      if (catalog.size() != 6) {
         return false;
      }

      for (int tier = 0; tier < POOLS.size(); tier++) {
         MerchantTradeCatalog.Buy first = (MerchantTradeCatalog.Buy)catalog.get(tier * 2);
         MerchantTradeCatalog.Buy second = (MerchantTradeCatalog.Buy)catalog.get(tier * 2 + 1);
         if (first.resource().equals(second.resource())
            || ((List)POOLS.get(tier)).stream().noneMatch(choice -> choice.accepts(first))
            || ((List)POOLS.get(tier)).stream().noneMatch(choice -> choice.accepts(second))) {
            return false;
         }
      }

      return true;
   }

   public record Buy(String resource, int quantity) {
      public static final Codec<MerchantTradeCatalog.Buy> CODEC = RecordCodecBuilder.create(
         instance -> instance.group(
               Codec.STRING.fieldOf("resource").forGetter(MerchantTradeCatalog.Buy::resource),
               Codec.intRange(1, 64).fieldOf("quantity").forGetter(MerchantTradeCatalog.Buy::quantity)
            )
            .apply(instance, MerchantTradeCatalog.Buy::new)
      );

      public Item item() {
         return (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.parse(this.resource));
      }
   }

   private record Choice(String resource, int min, int max) {
      MerchantTradeCatalog.Buy roll(RandomSource random) {
         return new MerchantTradeCatalog.Buy(this.resource, this.min + random.nextInt(this.max - this.min + 1));
      }

      boolean accepts(MerchantTradeCatalog.Buy buy) {
         return this.resource.equals(buy.resource()) && buy.quantity() >= this.min && buy.quantity() <= this.max;
      }
   }
}
