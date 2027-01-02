package ar.hombrosafio.jurasico;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class QueenHitboxes {
   private static final List<WeakReference<Mob>> QUEENS = new ArrayList();

   public static synchronized void track(Mob queen) {
      QUEENS.removeIf(ref -> ref.get() == null);
      QUEENS.add(new WeakReference(queen));
   }

   private static synchronized List<Mob> candidates(Level level, AABB box) {
      ArrayList<Mob> result = new ArrayList();
      QUEENS.removeIf(refx -> {
         Mob queenx = (Mob)refx.get();
         return queenx == null || queenx.isRemoved();
      });

      for (WeakReference<Mob> ref : QUEENS) {
         Mob queen = (Mob)ref.get();
         if (queen != null && queen.level() == level && level.getEntity(queen.getId()) == queen && box.intersects(queen.getBoundingBox())) {
            result.add(queen);
         }
      }

      return result;
   }

   public static Mob inside(Level level, Entity source, Vec3 from, Predicate<Entity> predicate) {
      for (Mob queen : candidates(level, new AABB(from, from).inflate(0.001))) {
         if (queen != source && queen.getBoundingBox().contains(from) && predicate.test(queen)) {
            return queen;
         }
      }

      return null;
   }

   public static void append(Level level, Entity except, AABB box, Predicate<? super Entity> predicate, List<Entity> output) {
      for (Mob queen : candidates(level, box)) {
         if (queen != except && !output.contains(queen) && predicate.test(queen)) {
            output.add(queen);
         }
      }
   }

   public static <T extends Entity> void append(
      Level level, EntityTypeTest<Entity, T> type, AABB box, Predicate<? super T> predicate, List<? super T> output, int limit
   ) {
      for (Mob queen : candidates(level, box)) {
         if (output.size() >= limit) {
            return;
         }

         T match = (T)type.tryCast(queen);
         if (match != null && !output.contains(match) && predicate.test(match)) {
            output.add(match);
         }
      }
   }
}
