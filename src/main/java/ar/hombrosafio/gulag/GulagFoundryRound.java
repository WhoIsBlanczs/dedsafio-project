package ar.hombrosafio.gulag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class GulagFoundryRound {
   private final Random random;
   private final int initialSeconds;
   public final Set<Integer> safe = new LinkedHashSet();
   public GulagFoundryRound.Stage stage = GulagFoundryRound.Stage.COUNTDOWN;
   public int wave = 1;
   public long started;
   public long deadline;

   public GulagFoundryRound(int seconds, Random random) {
      this.initialSeconds = seconds;
      this.random = random;
      this.choose();
   }

   public int size() {
      return this.wave < 7 ? 3 : (this.wave < 11 ? 2 : (this.wave < 15 ? 1 : 0));
   }

   public int padsPerFloor() {
      return Math.max(1, 6 - (this.wave - 1) / 2);
   }

   public int seekSeconds() {
      return Math.max(10, this.initialSeconds - (this.wave - 1) / 2);
   }

   public int seconds(long now) {
      return this.deadline == 0L ? 5 : (int)Math.max(0L, Math.min(120L, (this.deadline - now + 999999999L) / 1000000000L));
   }

   public void beginCountdown(long now) {
      if (this.deadline == 0L) {
         this.started = now;
         this.deadline = now + 5000000000L;
      }
   }

   private void choose() {
      HashSet<Integer> previous = new HashSet(this.safe);
      this.safe.clear();

      for (int f = 0; f < 3; f++) {
         ArrayList<Integer> choices = new ArrayList();

         for (int p = 0; p < 8; p++) {
            choices.add(p);
         }

         Collections.shuffle(choices, this.random);
         if (this.padsPerFloor() == 1 && !previous.isEmpty()) {
            int floor = f;
            List<Integer> oldPads = previous.stream().filter(ix -> ix / 8 == floor).map(ix -> ix % 8).toList();
            int best = (Integer)choices.stream()
               .min(
                  Comparator.comparingInt(
                     candidate -> oldPads.stream()
                        .mapToInt(old -> Math.min(Math.floorMod(candidate - old, 8), Math.floorMod(old - candidate, 8)))
                        .max()
                        .orElse(0)
                  )
               )
               .orElse(0);
            if (oldPads.size() == 1) {
               best = Math.floorMod((Integer)oldPads.getFirst() + (this.random.nextBoolean() ? 1 : -1), 8);
            }

            this.safe.add(f * 8 + best);
         } else {
            for (int i = 0; i < this.padsPerFloor(); i++) {
               this.safe.add(f * 8 + (Integer)choices.get(i));
            }
         }
      }
   }

   public boolean advance(long now, boolean terrainIdle) {
      if (this.deadline == 0L) {
         return false;
      }

      if (!terrainIdle) {
         if (this.stage == GulagFoundryRound.Stage.WARNING) {
            this.deadline = now + 5000000000L;
         }

         return false;
      } else {
         if (this.stage != GulagFoundryRound.Stage.MELTING && this.stage != GulagFoundryRound.Stage.RESTORING && now < this.deadline) {
            return false;
         }

         switch (this.stage) {
            case COUNTDOWN:
            case RESTORING:
               this.stage = GulagFoundryRound.Stage.SEEK;
               this.deadline = now + (this.seekSeconds() - 5) * 1000000000L;
               break;
            case SEEK:
               this.stage = GulagFoundryRound.Stage.WARNING;
               this.deadline = now + 5000000000L;
               break;
            case WARNING:
               this.stage = GulagFoundryRound.Stage.MELTING;
               this.deadline = now;
               break;
            case MELTING:
               this.stage = GulagFoundryRound.Stage.HOLD;
               this.deadline = now + 5000000000L;
               break;
            case HOLD:
               this.stage = GulagFoundryRound.Stage.RESTORING;
               this.wave++;
               this.choose();
               this.deadline = now;
         }

         return true;
      }
   }

   public enum Stage {
      COUNTDOWN,
      SEEK,
      WARNING,
      MELTING,
      HOLD,
      RESTORING;
   }
}
