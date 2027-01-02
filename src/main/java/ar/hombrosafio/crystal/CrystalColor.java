package ar.hombrosafio.crystal;

import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public enum CrystalColor {
   PINK(
      "rosa",
      "Rosa",
      16393682,
      "cristal_magia",
      Blocks.MAGENTA_STAINED_GLASS,
      Blocks.PURPLE_STAINED_GLASS,
      Blocks.PEARLESCENT_FROGLIGHT,
      BossBarColor.PINK
   ),
   ORANGE(
      "naranja",
      "Naranja",
      16747791,
      "cristal_magia_naranja",
      Blocks.ORANGE_STAINED_GLASS,
      Blocks.RED_STAINED_GLASS,
      Blocks.SHROOMLIGHT,
      BossBarColor.RED
   ),
   BLUE(
      "azul",
      "Azul",
      2575097,
      "cristal_magia_azul",
      Blocks.BLUE_STAINED_GLASS,
      Blocks.LIGHT_BLUE_STAINED_GLASS,
      Blocks.SEA_LANTERN,
      BossBarColor.BLUE
   ),
   YELLOW(
      "amarillo",
      "Amarillo",
      16181289,
      "cristal_magia_amarillo",
      Blocks.YELLOW_STAINED_GLASS,
      Blocks.ORANGE_STAINED_GLASS,
      Blocks.OCHRE_FROGLIGHT,
      BossBarColor.YELLOW
   ),
   GREEN(
      "verde",
      "Verde",
      2489158,
      "cristal_magia_verde",
      Blocks.LIME_STAINED_GLASS,
      Blocks.GREEN_STAINED_GLASS,
      Blocks.VERDANT_FROGLIGHT,
      BossBarColor.GREEN
   );

   public final String id;
   public final String label;
   public final String crystalItem;
   public final int rgb;
   public final Block glass;
   public final Block edge;
   public final Block core;
   public final BossBarColor bar;

   CrystalColor(String id, String label, int rgb, String crystalItem, Block glass, Block edge, Block core, BossBarColor bar) {
      this.id = id;
      this.label = label;
      this.rgb = rgb;
      this.crystalItem = crystalItem;
      this.glass = glass;
      this.edge = edge;
      this.core = core;
      this.bar = bar;
   }

   public String fragmentItem() {
      return "fragmento_cristal_" + this.id;
   }

   public static CrystalColor byId(String id) {
      for (CrystalColor c : values()) {
         if (c.id.equals(id)) {
            return c;
         }
      }

      return null;
   }

   public static CrystalColor byOrdinal(int i) {
      CrystalColor[] v = values();
      return i >= 0 && i < v.length ? v[i] : PINK;
   }
}
