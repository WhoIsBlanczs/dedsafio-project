package ar.hombrosafio.auction;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.ResourceLocation;

public final class AdminAuctionMessages {
   public static final Resource FONT = new Resource(ResourceLocation.fromNamespaceAndPath("hombrosafio", "auction_chips"));

   private AdminAuctionMessages() {
   }

   public static MutableComponent money(long amount) {
      MutableComponent text = Component.empty();
      long[] values = new long[]{10000L, 100L, 1L};
      String[] glyphs = new String[]{"\ue7c0", "\ue7c1", "\ue7c2"};
      boolean first = true;

      for (int i = 0; i < values.length; i++) {
         long count = amount / values[i];
         amount %= values[i];
         if (count != 0L) {
            if (!first) {
               text.append(" ");
            }

            first = false;
            text.append(Component.literal(count + " ").withColor(16777215));
            String glyph = glyphs[i];
            text.append(Component.literal(glyph).withStyle(s -> s.withFont(FONT).withColor(16777215).withBold(false)));
         }
      }

      return text;
   }

   public static MutableComponent header() {
      return Component.literal("[Subasta] ").withColor(16763989);
   }

   public static Component bid(String name, long price) {
      return header().append(Component.literal(name).withColor(5635925)).append(Component.literal(" pujó ").withColor(16777215)).append(money(price));
   }

   public static Component won(String name, long price) {
      return header()
         .append(Component.literal(name).withColor(5635925))
         .append(Component.literal(" ganó la subasta por ").withColor(16777215))
         .append(money(price))
         .append(Component.literal(". El admin entregará el premio.").withColor(13421772));
   }
}
