package ar.hombrosafio;

import java.util.Arrays;
import java.util.Optional;

public enum ChipTier {
   ORANGE("naranja", "casino_token", 1L, "naranja", "naranjas", 16091688),
   BLUE("azul", "casino_token_blue", 1L, "azul", "azules", 4162800),
   GREEN("verde", "casino_token_green", 100L, "verde", "verdes", 3983706),
   RED("roja", "casino_token_red", 10000L, "roja", "rojas", 14957371);

   public final String id;
   public final String path;
   public final long value;
   public final String singular;
   public final String plural;
   public final int color;

   ChipTier(String id, String path, long value, String singular, String plural, int color) {
      this.id = id;
      this.path = path;
      this.value = value;
      this.singular = singular;
      this.plural = plural;
      this.color = color;
   }

   public static Optional<ChipTier> find(String id) {
      return Arrays.stream(values()).filter(t -> t.id.equals(id)).findFirst();
   }

   public String describe(int count) {
      return count + " " + (count == 1 ? this.singular : this.plural);
   }
}
