package ar.hombrosafio;

import net.minecraft.world.item.Item;

public enum RevivalMethod {
   SPOON("cuchara"),
   FORK("tenedor");

   public final String id;

   RevivalMethod(String id) {
      this.id = id;
   }

   public Item item() {
      return this == SPOON ? CutleryItems.CUCHARA : CutleryItems.TENEDOR;
   }

   public static RevivalMethod find(String id) {
      for (RevivalMethod method : values()) {
         if (method.id.equals(id)) {
            return method;
         }
      }

      return null;
   }
}
