package ar.hombrosafio.gulag;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

public final class GulagRaceRound {
   public static final int COUNTDOWN = 100;
   public static final int AFTER_FIRST = 900;
   public static final int LIMIT = 12000;
   public final Map<UUID, GulagRaceRound.Racer> racers = new LinkedHashMap();
   public final int laps;
   public int countdown = 100;
   public int clock;
   public int closeAt = -1;
   public int finishers;

   public GulagRaceRound(int laps) {
      this.laps = laps;
   }

   public int goal() {
      return this.laps * 16 + 1;
   }

   public static int nextGate(GulagRaceRound.Racer r) {
      return r.passed % 16;
   }

   public int lap(GulagRaceRound.Racer r) {
      return Math.max(1, Math.min(this.laps, (r.passed - 1) / 16 + 1));
   }

   public static double progress(GulagRaceRound.Racer r, Vec3 at) {
      return r.passed * 1000.0 - (at == null ? 999.0 : at.distanceTo(GulagRaceArena.gate(nextGate(r))));
   }

   public boolean advance(GulagRaceRound.Racer r, Vec3 now) {
      Vec3 before = r.last;
      r.last = now;
      if (before != null && !r.finished()) {
         if (!GulagRaceArena.crossed(nextGate(r), before, now)) {
            return false;
         }

         r.passed++;
         if (r.passed >= this.goal()) {
            r.place = ++this.finishers;
            r.finishTick = this.clock;
            if (this.closeAt < 0) {
               this.closeAt = this.clock + 900;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean over(int running) {
      return running == 0 || this.finishers >= this.racers.size() || this.closeAt >= 0 && this.clock >= this.closeAt || this.clock >= 12000;
   }

   public int secondsLeft() {
      return this.countdown > 0
         ? (this.countdown + 19) / 20
         : (this.closeAt >= 0 ? Math.max(0, (this.closeAt - this.clock + 19) / 20) : Math.max(0, (12000 - this.clock + 19) / 20));
   }

   public static final class Racer {
      public int passed;
      public Vec3 last;
      public int place;
      public int finishTick;

      public boolean finished() {
         return this.place > 0;
      }
   }
}
