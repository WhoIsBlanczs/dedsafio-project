package ar.hombrosafio.gulag;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

public final class GulagLongRaceRound {
   public static final int COUNTDOWN = 100;
   public static final int AFTER_FIRST = 1200;
   public static final int LIMIT = 24000;
   public static final int MAX_LAPS = 5;
   public final Map<UUID, GulagLongRaceRound.Racer> racers = new LinkedHashMap();
   public final int laps;
   public int countdown = 100;
   public int clock;
   public int closeAt = -1;
   public int finishers;

   public GulagLongRaceRound(int laps) {
      this.laps = laps;
   }

   public int goal() {
      return this.laps * 30 + 1;
   }

   public static int nextGate(GulagLongRaceRound.Racer r) {
      return r.passed % 30;
   }

   public int lap(GulagLongRaceRound.Racer r) {
      return Math.max(1, Math.min(this.laps, (r.passed - 1) / 30 + 1));
   }

   public static int checkpoint(GulagLongRaceRound.Racer r) {
      return r.passed == 0 ? 0 : (r.passed - 1) % 30 + 1;
   }

   public int points(GulagLongRaceRound.Racer r) {
      return r.finished() ? this.goal() + 60 + 1 - r.place : r.passed;
   }

   public boolean advance(GulagLongRaceRound.Racer r, Vec3 now) {
      Vec3 before = r.last;
      r.last = now;
      if (before != null && !r.finished()) {
         if (!GulagLongRaceArena.crossed(nextGate(r), before, now)) {
            return false;
         }

         r.passed++;
         r.lastCheckpointTick = this.clock;
         if (r.passed >= this.goal()) {
            r.place = ++this.finishers;
            r.finishTick = this.clock;
            if (this.closeAt < 0) {
               this.closeAt = this.clock + 1200;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean over(int running) {
      return running == 0 || this.finishers >= this.racers.size() || this.closeAt >= 0 && this.clock >= this.closeAt || this.clock >= 24000;
   }

   public int secondsLeft() {
      return this.countdown > 0
         ? (this.countdown + 19) / 20
         : (this.closeAt >= 0 ? Math.max(0, (this.closeAt - this.clock + 19) / 20) : Math.max(0, (24000 - this.clock + 19) / 20));
   }

   public static String time(int ticks) {
      int cs = ticks * 5;
      return String.format(Locale.ROOT, "%d:%02d.%02d", new Object[]{cs / 6000, cs / 100 % 60, cs % 100});
   }

   public static final class Racer {
      public int passed;
      public Vec3 last;
      public int place;
      public int finishTick;
      public int lastCheckpointTick;

      public boolean finished() {
         return this.place > 0;
      }
   }
}
