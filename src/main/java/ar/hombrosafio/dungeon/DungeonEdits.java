package ar.hombrosafio.dungeon;

import ar.hombrosafio.dungeon.DungeonData.Instance;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class DungeonEdits {
   private static final ThreadLocal<DungeonEdits.Scope> SCOPE = new ThreadLocal();

   private DungeonEdits() {
   }

   public static boolean active(Level level, BlockPos pos) {
      DungeonEdits.Scope scope = (DungeonEdits.Scope)SCOPE.get();
      return scope != null && scope.level == level && scope.instance.contains(pos);
   }

   static <T> T run(Level level, Instance instance, Supplier<T> action) {
      DungeonEdits.Scope previous = (DungeonEdits.Scope)SCOPE.get();
      SCOPE.set(new DungeonEdits.Scope(level, instance));

      try {
         return (T)action.get();
      } finally {
         if (previous == null) {
            SCOPE.remove();
         } else {
            SCOPE.set(previous);
         }
      }
   }

   private record Scope(Level level, Instance instance) {
   }
}
