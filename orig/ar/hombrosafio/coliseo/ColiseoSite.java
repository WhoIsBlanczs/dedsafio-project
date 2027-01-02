package ar.hombrosafio.coliseo;

import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.Sanctuary.Data;
import net.minecraft.core.BlockPos;

public final class ColiseoSite {
   public static final int FLOOR_Y = -40;
   public static final BlockPos FLOOR_CENTER = new BlockPos(0, -40, -17);

   private ColiseoSite() {
   }

   public static BlockPos floorCenter() {
      ColiseoPlan built = ColiseoBuilder.plan();
      if (built != null) {
         return built.floor;
      }

      try {
         Data d = Hombrosafio.instance().sanctuaryData();
         if (d.ready && d.revision == 8) {
            return new BlockPos(d.x, -40, d.z);
         }
      } catch (RuntimeException var2) {
      }

      return FLOOR_CENTER;
   }
}
