package ar.hombrosafio.dungeon;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.config.SeasonDrops;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.jurasico.JurassicContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments.Mutable;

public final class DungeonLoot {
   private static final List<String> FRUITS = List.of("resin_fruit", "pod_fruit", "ancient_melon");
   private static final List<String> MATERIALS = List.of(
      "primitive_filament", "primitive_scale", "primitive_claw", "primitive_tooth", "primitive_plumage", "primitive_stinger"
   );
   private static final List<String> SPECIALS = List.of("amber", "pale_crystal", "primitive_cloth", "primitive_glue", "reinforced_rope");

   private DungeonLoot() {
   }

   public static List<ItemStack> roll(ServerLevel level, long seed, int tier, boolean boss) {
      Random random = new Random(seed);
      ArrayList<ItemStack> out = new ArrayList();
      add(out, Items.GOLDEN_APPLE, range(random, boss ? 8 : 1 + tier, boss ? 12 : 3 + tier));
      add(out, Items.GOLD_INGOT, range(random, boss ? 32 : 8 + tier * 4, boss ? 48 : 16 + tier * 8));
      add(out, Items.DIAMOND, range(random, boss ? 10 : 1 + tier, boss ? 16 : 3 + tier * 2));
      Item chips = (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "casino_token_blue"));
      add(out, chips, range(random, boss ? 80 : 8 + tier * 10, boss ? 128 : 20 + tier * 16));
      if (boss || random.nextInt(100) < 20 + tier * 20) {
         add(out, Items.NETHERITE_SCRAP, boss ? range(random, 4, 8) : range(random, 1, tier == 2 ? 2 : 1));
      }

      if (random.nextBoolean()) {
         add(out, Items.COOKED_BEEF, range(random, 4, 12));
      }

      if (random.nextInt(3) == 0) {
         add(out, Items.EXPERIENCE_BOTTLE, range(random, 4, 12));
      }

      if (boss || tier > 0 && random.nextInt(3) == 0) {
         List<Reference<Enchantment>> enchantments = level.registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT)
            .listElements()
            .filter(e -> !e.key().location().getPath().equals("mending") && !e.key().location().getPath().contains("curse"))
            .toList();

         for (int i = 0; i < (boss ? 3 : 1) && !enchantments.isEmpty(); i++) {
            Reference<Enchantment> chosen = (Reference<Enchantment>)enchantments.get(random.nextInt(enchantments.size()));
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            Mutable stored = new Mutable(ItemEnchantments.EMPTY);
            stored.set(chosen, Math.min(((Enchantment)chosen.value()).getMaxLevel(), boss ? 4 : 2 + tier));
            book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
            out.add(book);
         }
      }

      jurassicPicks(out, random, FRUITS, boss ? 2 : 1, boss ? 6 : 2 + tier, boss ? 10 : 5 + tier);
      jurassicPicks(out, random, MATERIALS, boss ? 3 : 1 + tier / 2, boss ? 4 : 2, boss ? 8 : 6 + tier);
      if (boss || random.nextInt(100) < 25 + tier * 10) {
         jurassicPicks(out, random, SPECIALS, 1, boss ? 2 : 1, boss ? 4 : 3);
      }

      if (boss || random.nextInt(100) < 20) {
         add(out, JurassicContent.item("antidote_vial"), boss ? range(random, 1, 2) : 1);
      }

      if (boss && random.nextInt(100) < 10) {
         add(out, JurassicContent.item("preservation_fruit"), 1);
      }

      if (random.nextInt(100) < (boss ? 8 : 2)) {
         add(out, DungeonItems.CRYPT_NECKLACE, 1);
      }

      SeasonDrops.scale(out, Settings.COFRES_CRIPTA.get(), random::nextDouble);
      return out;
   }

   private static void jurassicPicks(List<ItemStack> out, Random random, List<String> pool, int count, int min, int max) {
      ArrayList<String> options = new ArrayList(pool);
      Collections.shuffle(options, random);

      for (int n = 0; n < Math.min(count, options.size()); n++) {
         add(out, JurassicContent.item((String)options.get(n)), range(random, min, max));
      }
   }

   public static List<ItemStack> scatter(List<ItemStack> rewards, long seed, boolean boss) {
      Random random = new Random(seed ^ 2061048626L);
      ArrayList<ItemStack> stacks = new ArrayList();

      for (ItemStack stack : rewards) {
         if (!stack.isEmpty()) {
            stacks.add(stack.copy());
         }
      }

      if (stacks.size() > 27) {
         throw new IllegalArgumentException("Demasiados premios para un cofre");
      }

      int target = boss ? 24 + random.nextInt(4) : 18 + random.nextInt(6);

      while (stacks.size() < target) {
         ArrayList<Integer> candidates = new ArrayList();

         for (int n = 0; n < stacks.size(); n++) {
            if (((ItemStack)stacks.get(n)).getCount() > 1) {
               candidates.add(n);
            }
         }

         if (candidates.isEmpty()) {
            break;
         }

         int n = (Integer)candidates.get(random.nextInt(candidates.size()));
         ItemStack stack = (ItemStack)stacks.get(n);
         int split = 1 + random.nextInt(stack.getCount() - 1);
         stacks.add(stack.copyWithCount(split));
         stack.shrink(split);
      }

      return stacks;
   }

   private static int range(Random r, int min, int max) {
      return min + r.nextInt(max - min + 1);
   }

   private static void add(List<ItemStack> out, Item item, int count) {
      while (count > 0) {
         int n = Math.min(count, item.getDefaultInstance().getMaxStackSize());
         out.add(new ItemStack(item, n));
         count -= n;
      }
   }
}
