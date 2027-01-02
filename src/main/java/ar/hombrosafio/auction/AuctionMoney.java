package ar.hombrosafio.auction;

import ar.hombrosafio.Casino;
import ar.hombrosafio.ChipTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;

public final class AuctionMoney {
   private static final ChipTier[] ASC = new ChipTier[]{ChipTier.BLUE, ChipTier.GREEN, ChipTier.RED};
   private static final ChipTier[] DESC = new ChipTier[]{ChipTier.RED, ChipTier.GREEN, ChipTier.BLUE};

   private AuctionMoney() {
   }

   public static List<ItemStack> copy(List<ItemStack> items) {
      return new ArrayList(items.stream().map(ItemStack::copy).toList());
   }

   public static long balance(List<ItemStack> items) {
      long result = 0L;

      for (ItemStack stack : items) {
         for (ChipTier tier : ASC) {
            if (stack.is(Casino.chip(tier))) {
               result += tier.value * stack.getCount();
            }
         }
      }

      return result;
   }

   public static boolean insert(List<ItemStack> items, ItemStack original) {
      ItemStack stack = original.copy();
      int size = Math.min(36, items.size());

      for (int i = 0; i < size && !stack.isEmpty(); i++) {
         ItemStack target = (ItemStack)items.get(i);
         if (!target.isEmpty() && ItemStack.isSameItemSameComponents(target, stack)) {
            int n = Math.min(stack.getCount(), Math.max(0, target.getMaxStackSize() - target.getCount()));
            target.grow(n);
            stack.shrink(n);
         }
      }

      for (int i = 0; i < size && !stack.isEmpty(); i++) {
         if (((ItemStack)items.get(i)).isEmpty()) {
            int n = Math.min(stack.getCount(), stack.getMaxStackSize());
            items.set(i, stack.copyWithCount(n));
            stack.shrink(n);
         }
      }

      return stack.isEmpty();
   }

   public static boolean add(List<ItemStack> items, long amount) {
      for (ChipTier tier : DESC) {
         long count = amount / tier.value;
         amount %= tier.value;

         while (count > 0L) {
            int n = (int)Math.min(count, 64L);
            if (!insert(items, new ItemStack(Casino.chip(tier), n))) {
               return false;
            }

            count -= n;
         }
      }

      return amount == 0L;
   }

   public static boolean pay(List<ItemStack> items, long cost) {
      if (cost >= 1L && balance(items) >= cost) {
         long paid = 0L;

         for (ChipTier tier : ASC) {
            for (ItemStack stack : items) {
               if (paid < cost && stack.is(Casino.chip(tier))) {
                  int n = (int)Math.min(stack.getCount(), (cost - paid + tier.value - 1L) / tier.value);
                  stack.shrink(n);
                  paid += n * tier.value;
               }
            }
         }

         return add(items, paid - cost);
      } else {
         return false;
      }
   }

   public static long collect(List<ItemStack> items, long balance) {
      long delivered = 0L;

      for (ChipTier tier : DESC) {
         while (balance >= tier.value) {
            int n = (int)Math.min(64L, balance / tier.value);
            boolean inserted = false;

            while (n > 0) {
               List<ItemStack> candidate = copy(items);
               if (insert(candidate, new ItemStack(Casino.chip(tier), n))) {
                  items.clear();
                  items.addAll(candidate);
                  long value = n * tier.value;
                  delivered += value;
                  balance -= value;
                  inserted = true;
                  break;
               }

               n--;
            }

            if (!inserted) {
               break;
            }
         }
      }

      return delivered;
   }

   public static String format(long amount) {
      if (amount < 0L) {
         throw new IllegalArgumentException("Negative price");
      }

      ArrayList<String> parts = new ArrayList();

      for (ChipTier tier : DESC) {
         long count = amount / tier.value;
         amount %= tier.value;
         if (count > 0L) {
            parts.add(count + " " + (count == 1L ? tier.singular : tier.plural));
         }
      }

      if (parts.isEmpty()) {
         return "0 azules";
      } else {
         return parts.size() == 1 ? (String)parts.getFirst() : String.join(", ", parts.subList(0, parts.size() - 1)) + " y " + (String)parts.getLast();
      }
   }

   public static long parsePrice(String input) {
      String[] parts = input.strip().toLowerCase(Locale.ROOT).split("\\s+");

      try {
         long result = 0L;
         if (parts.length == 1) {
            result = Long.parseLong(parts[0]);
         } else {
            if (parts.length % 2 != 0) {
               throw new IllegalArgumentException("Usá, por ejemplo: /ah sell 12 verdes 54 azules");
            }

            for (int i = 0; i < parts.length; i += 2) {
               long n = Long.parseLong(parts[i]);
               if (n < 0L) {
                  throw new IllegalArgumentException("Las cantidades no pueden ser negativas.");
               }
               long value = switch (parts[i + 1]) {
                  case "azul", "azules" -> 1L;
                  case "verde", "verdes" -> 100L;
                  case "roja", "rojas" -> 10000L;
                  default -> throw new IllegalArgumentException("Usá azules, verdes y rojas. Las naranjas no son moneda de /ah.");
               };
               result = Math.addExact(result, Math.multiplyExact(n, value));
            }
         }

         if (result >= 1L && result <= 1000000000L) {
            return result;
         } else {
            throw new IllegalArgumentException("El precio debe estar entre 1 azul y " + format(1000000000L) + ".");
         }
      } catch (NumberFormatException | ArithmeticException e) {
         throw new IllegalArgumentException("Escribí cantidades enteras válidas, por ejemplo: 12 verdes 54 azules.");
      }
   }
}
