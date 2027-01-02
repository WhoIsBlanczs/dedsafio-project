package ar.hombrosafio;

import ar.hombrosafio.config.Settings;
import java.util.Arrays;
import java.util.Optional;

public enum ShopOffer {
   FOOD("comida"),
   TORCHES("antorchas"),
   APPLE("manzana");

   public final String id;

   ShopOffer(String id) {
      this.id = id;
   }

   public int price() {
      return switch (this) {
         case FOOD -> Settings.TIENDA_PRECIO_COMIDA.getInt();
         case TORCHES -> Settings.TIENDA_PRECIO_ANTORCHAS.getInt();
         case APPLE -> Settings.TIENDA_PRECIO_MANZANA.getInt();
      };
   }

   public int amount() {
      return switch (this) {
         case FOOD -> Settings.TIENDA_CANTIDAD_COMIDA.getInt();
         case TORCHES -> Settings.TIENDA_CANTIDAD_ANTORCHAS.getInt();
         case APPLE -> 1;
      };
   }

   public String label() {
      return switch (this) {
         case FOOD -> this.amount() + (this.amount() == 1 ? " pan" : " panes");
         case TORCHES -> this.amount() + (this.amount() == 1 ? " antorcha" : " antorchas");
         case APPLE -> "1 manzana dorada";
      };
   }

   public static Optional<ShopOffer> find(String id) {
      return Arrays.stream(values()).filter(o -> o.id.equals(id)).findFirst();
   }
}
