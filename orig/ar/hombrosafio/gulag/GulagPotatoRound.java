package ar.hombrosafio.gulag;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class GulagPotatoRound {
   public static final int COUNTDOWN = 100;
   public static final int INTERMISSION = 60;
   public static final int PASS_GUARD = 20;
   public static final int MIN_FUSE_SECONDS = 15;
   public static final int FUSE_STEP_SECONDS = 3;
   public final Set<UUID> holders = new LinkedHashSet();
   private final Map<UUID, Integer> guarded = new HashMap();
   private final int firstFuseSeconds;
   public int wave;
   public int fuse;
   public int pause = 100;
   public int clock;

   public GulagPotatoRound(int firstFuseSeconds) {
      this.firstFuseSeconds = firstFuseSeconds;
   }

   public static int holdersFor(int alive, int winners) {
      return Math.max(1, Math.min(alive / 4, alive - winners));
   }

   public static int fuseSeconds(int first, int wave) {
      return Math.max(Math.min(first, 15), first - (wave - 1) * 3);
   }

   public void beginWave() {
      this.wave++;
      this.fuse = fuseSeconds(this.firstFuseSeconds, this.wave) * 20;
      this.pause = 0;
   }

   public int secondsLeft() {
      return ((this.pause > 0 ? this.pause : this.fuse) + 19) / 20;
   }

   public void receive(UUID player) {
      this.holders.add(player);
      this.guarded.put(player, this.clock + 20);
   }

   public boolean canPass(UUID from, UUID to) {
      return this.holders.contains(from) && !this.holders.contains(to) && this.clock >= (Integer)this.guarded.getOrDefault(from, 0);
   }

   public boolean beep() {
      int interval = this.fuse > 200 ? 20 : (this.fuse > 100 ? 10 : 5);
      return this.fuse % interval == 0;
   }
}
