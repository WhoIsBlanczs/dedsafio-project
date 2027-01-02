package ar.hombrosafio.simon;

import java.util.Set;
import java.util.UUID;

public final class SimonGlowState {
   private static volatile Set<UUID> red = Set.of();

   private SimonGlowState() {
   }

   public static void set(Set<UUID> players) {
      red = Set.copyOf(players);
   }

   public static boolean red(UUID id) {
      return red.contains(id);
   }
}
