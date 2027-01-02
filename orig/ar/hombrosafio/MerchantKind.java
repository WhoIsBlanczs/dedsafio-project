package ar.hombrosafio;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;

public enum MerchantKind {
   BAGS("bolsas", 64, 3),
   VITALITY("vitalidad", 32, 3),
   PROTECTION("proteccion", 8, 2),
   HEALING("curacion", 19, 2);

   public final String id;
   public final int price;
   public final int requiredLevel;

   MerchantKind(String id, int price, int requiredLevel) {
      this.id = id;
      this.price = price;
      this.requiredLevel = requiredLevel;
   }

   public Item product() {
      return (Item)(this.activeKind() == BAGS ? EnderBagItem.ITEM : HeartItems.PURPLE);
   }

   public MerchantKind activeKind() {
      return switch (this) {
         case VITALITY -> BAGS;
         case PROTECTION -> HEALING;
         default -> this;
      };
   }

   public Component displayName() {
      return Component.translatable("gui.hombrosafio.merchant.kind." + this.activeKind().id);
   }

   public static MerchantKind fromId(String id) {
      for (MerchantKind kind : values()) {
         if (kind.id.equals(id)) {
            return kind.activeKind();
         }
      }

      return BAGS;
   }

   public static MerchantKind fromIndex(int index) {
      return index >= 0 && index < values().length ? values()[index].activeKind() : BAGS;
   }

   public static MerchantKind random(RandomSource random) {
      return random.nextBoolean() ? BAGS : HEALING;
   }

   public MerchantKind another(RandomSource random) {
      return this.activeKind() == BAGS ? HEALING : BAGS;
   }
}
