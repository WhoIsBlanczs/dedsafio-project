package ar.hombrosafio.gulag;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class GulagDeathmatchRound {
   public static final int COUNTDOWN = 100;
   public static final int RESPAWN_TICKS = 60;
   public static final int SHIELD_TICKS = 50;
   public static final int REGEN_DELAY = 100;
   public static final int REGEN_STEP = 10;
   public static final int KILL_ATTRIBUTION_TICKS = 200;
   public static final float SIPHON_HEALTH = 4.0F;
   public final Map<UUID, GulagDeathmatchRound.Fighter> fighters = new LinkedHashMap();
   public final int durationTicks;
   public final int goal;
   public int countdown = 100;
   public int clock;

   public GulagDeathmatchRound(Collection<UUID> ids, int seconds, int goal) {
      this.durationTicks = seconds * 20;
      this.goal = goal;

      for (UUID id : ids) {
         this.fighters.put(id, new GulagDeathmatchRound.Fighter());
      }
   }

   public boolean started() {
      return this.countdown <= 0;
   }

   public boolean activeFighter(UUID id) {
      GulagDeathmatchRound.Fighter f = (GulagDeathmatchRound.Fighter)this.fighters.get(id);
      return f != null && f.respawnAt == 0;
   }

   public boolean shielded(UUID id) {
      GulagDeathmatchRound.Fighter f = (GulagDeathmatchRound.Fighter)this.fighters.get(id);
      return f != null && this.clock < f.shieldUntil;
   }

   public void dropShield(UUID id) {
      GulagDeathmatchRound.Fighter f = (GulagDeathmatchRound.Fighter)this.fighters.get(id);
      if (f != null) {
         f.shieldUntil = 0;
      }
   }

   public void recordHit(UUID victim, UUID attacker) {
      GulagDeathmatchRound.Fighter f = (GulagDeathmatchRound.Fighter)this.fighters.get(victim);
      if (f != null && !victim.equals(attacker)) {
         f.lastHitTick = this.clock;
         f.lastAttacker = attacker;
         f.lastAttackerTick = this.clock;
      }
   }

   public GulagDeathmatchRound.KillResult recordDeath(UUID victim, UUID directKiller) {
      GulagDeathmatchRound.Fighter vf = (GulagDeathmatchRound.Fighter)this.fighters.get(victim);
      if (vf == null) {
         return new GulagDeathmatchRound.KillResult(null, 0, 0);
      } else {
         UUID killer = directKiller != null && !directKiller.equals(victim) && this.fighters.containsKey(directKiller)
            ? directKiller
            : (vf.lastAttacker != null && this.clock - vf.lastAttackerTick <= 200 && this.fighters.containsKey(vf.lastAttacker) ? vf.lastAttacker : null);
         vf.deaths++;
         vf.streak = 0;
         vf.shieldUntil = 0;
         vf.lastAttacker = null;
         vf.respawnAt = this.clock + 60;
         if (killer != null) {
            GulagDeathmatchRound.Fighter kf = (GulagDeathmatchRound.Fighter)this.fighters.get(killer);
            kf.kills++;
            kf.streak++;
            kf.bestStreak = Math.max(kf.bestStreak, kf.streak);
            return new GulagDeathmatchRound.KillResult(killer, kf.kills, kf.streak);
         } else {
            return new GulagDeathmatchRound.KillResult(null, 0, 0);
         }
      }
   }

   public boolean readyToRespawn(UUID id) {
      GulagDeathmatchRound.Fighter f = (GulagDeathmatchRound.Fighter)this.fighters.get(id);
      return f != null && f.respawnAt > 0 && this.clock >= f.respawnAt;
   }

   public void markRespawned(UUID id) {
      GulagDeathmatchRound.Fighter f = (GulagDeathmatchRound.Fighter)this.fighters.get(id);
      if (f != null) {
         f.respawnAt = 0;
         f.shieldUntil = this.clock + 50;
         f.lastHitTick = this.clock;
         f.lastRegenTick = this.clock;
         f.lastAttacker = null;
      }
   }

   public boolean reachedGoal() {
      if (this.goal <= 0) {
         return false;
      }

      for (GulagDeathmatchRound.Fighter f : this.fighters.values()) {
         if (f.kills >= this.goal) {
            return true;
         }
      }

      return false;
   }

   public boolean over() {
      return this.clock >= this.durationTicks || this.reachedGoal();
   }

   public int secondsLeft() {
      return this.countdown > 0 ? (this.countdown + 19) / 20 : Math.max(0, (this.durationTicks - this.clock + 19) / 20);
   }

   public static final class Fighter {
      public int kills;
      public int deaths;
      public int streak;
      public int bestStreak;
      public int respawnAt;
      public int shieldUntil;
      public int lastHitTick;
      public int lastRegenTick;
      public UUID lastAttacker;
      public int lastAttackerTick = -200;
   }

   public record KillResult(UUID killer, int killerKills, int killerStreak) {
   }
}
