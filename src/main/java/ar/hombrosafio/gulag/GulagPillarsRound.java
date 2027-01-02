package ar.hombrosafio.gulag;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class GulagPillarsRound {
   public static final long SECOND = 1000000000L;
   public static final long HIT_WINDOW = 10000000000L;
   public final Set<UUID> alive = new LinkedHashSet();
   private final Set<UUID> roster;
   private final Map<UUID, GulagPillarsRound.Hit> hits = new HashMap();
   public final long starts;
   public final long deadline;
   private long nextDrop;

   public GulagPillarsRound(Collection<UUID> players, int seconds, long now) {
      if (players.size() < 2 || players.size() > 60 || new HashSet(players).size() != players.size()) {
         throw new IllegalArgumentException("Entre 2 y 60 jugadores distintos.");
      }

      if (seconds >= 30 && seconds <= 1800) {
         this.alive.addAll(players);
         this.roster = Set.copyOf(players);
         this.starts = now + ColiseoGulag.cuenta(5000000000L);
         this.deadline = this.starts + seconds * 1000000000L;
         this.nextDrop = this.starts;
      } else {
         throw new IllegalArgumentException("Duración entre 30 y 1800 segundos.");
      }
   }

   public boolean started(long now) {
      return now >= this.starts;
   }

   public int segundosNormal(long now) {
      return (int)Math.max(0L, ((now < this.starts ? this.starts : this.deadline) - now + 1000000000L - 1L) / 1000000000L);
   }

   public boolean dropDue(long now) {
      if (ColiseoGulag.activo()) {
         return false;
      }

      if (now < this.nextDrop) {
         return false;
      }

      this.nextDrop = now + 5000000000L;
      return true;
   }

   public void hit(UUID victim, UUID attacker, long now) {
      if (this.started(now) && this.alive.contains(victim) && this.alive.contains(attacker) && !victim.equals(attacker)) {
         this.hits.put(victim, new GulagPillarsRound.Hit(attacker, now));
      }
   }

   public GulagPillarsRound.Elimination eliminarNormal(UUID victim, long now) {
      if (!this.alive.remove(victim)) {
         return new GulagPillarsRound.Elimination(false, null);
      }

      GulagPillarsRound.Hit hit = (GulagPillarsRound.Hit)this.hits.remove(victim);
      return new GulagPillarsRound.Elimination(
         true, hit != null && now - hit.at <= 10000000000L && now >= hit.at && this.roster.contains(hit.attacker) ? hit.attacker : null
      );
   }

   public int seconds(long var1) {
      return ColiseoGulag.segundos(this, var1);
   }

   public GulagPillarsRound.Elimination eliminate(UUID var1, long var2) {
      return ColiseoGulag.eliminar(this, var1, var2);
   }

   public record Elimination(boolean removed, UUID killer) {
   }

   private record Hit(UUID attacker, long at) {
   }
}
