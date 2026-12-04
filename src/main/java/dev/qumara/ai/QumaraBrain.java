package dev.qumara.ai;

import dev.qumara.combat.attack.AttackType;
import dev.qumara.entity.QumaraEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class QumaraBrain {
   private final QumaraEntity boss;
   private final Map<UUID, Float> aggro = new HashMap<>();
   private final EnumMap<AttackType, Long> readyAt = new EnumMap<>(AttackType.class);
   private final Deque<AttackType> history = new ArrayDeque<>();
   private final Map<UUID, Long> recent = new HashMap<>();
   private ServerPlayer target;

   public QumaraBrain(QumaraEntity boss) {
      this.boss = boss;
   }

   public ServerPlayer target() {
      return this.target;
   }

   public void registerDamage(ServerPlayer p, float amount) {
      this.aggro.merge(p.getUUID(), amount, Float::sum);
   }

   public void tick() {
      long now = this.boss.sw().getGameTime();
      if (now % 20L == 0L) {
         this.aggro.replaceAll((k, v) -> v * 0.93F);
      }

      if (this.target != null && (!this.target.isAlive() || this.target.isSpectator() || !this.boss.players().contains(this.target))) {
         this.target = null;
      }

      if (this.target == null || now % 40L == 0L) {
         this.chooseTarget();
      }
   }

   private void chooseTarget() {
      List<ServerPlayer> ps = this.boss.players();
      if (ps.isEmpty()) {
         this.target = null;
      } else {
         ServerPlayer best = null;
         double bestScore = -1.0;

         for (ServerPlayer p : ps) {
            double d = p.distanceTo(this.boss);
            double s = 20.0 / (d + 3.0)
               + Math.min(this.aggro.getOrDefault(p.getUUID(), 0.0F), 250.0F) * 0.05
               + (p == this.target ? 2.0 : 0.0)
               + this.boss.rng().nextDouble() * 3.0
               - (this.boss.sw().getGameTime() - this.recent.getOrDefault(p.getUUID(), -9999L) < 240L ? 4.5 : 0.0);
            if (s > bestScore) {
               bestScore = s;
               best = p;
            }
         }

         this.target = best;
         if (best != null) {
            this.recent.put(best.getUUID(), this.boss.sw().getGameTime());
         }
      }
   }

   public AttackType pick() {
      if (this.target == null) {
         return null;
      } else {
         long now = this.boss.sw().getGameTime();
         String forzado = System.getProperty("qumara.ataque");
         if (forzado != null) {
            // solo para las pruebas automáticas
            return AttackType.valueOf(forzado);
         }
         double dist = Math.hypot(this.target.getX() - this.boss.getX(), this.target.getZ() - this.boss.getZ());
         List<ServerPlayer> all = this.boss.players();
         int players = all.size();
         int behind = 0;

         for (ServerPlayer p : all) {
            Vec3 rel = p.position().subtract(this.boss.position()).multiply(1.0, 0.0, 1.0);
            if (rel.lengthSqr() > 1.0E-4 && rel.normalize().dot(this.boss.forward()) < -0.2) {
               behind++;
            }
         }

         double fb = players == 0 ? 0.0 : (double)behind / players;
         double total = 0.0;
         EnumMap<AttackType, Double> w = new EnumMap<>(AttackType.class);

         for (AttackType t : AttackType.values()) {
            if (this.readyAt.getOrDefault(t, 0L) <= now) {
               double x = t.weight(dist, players, this.boss.phase());
               if (!(x <= 0.0)) {
                  if (t.area()) {
                     x *= 1.0 + 3.0 * fb;
                  }

                  Iterator<AttackType> it = this.history.descendingIterator();
                  if (it.hasNext() && it.next() == t) {
                     x *= 0.15;
                  } else if (this.history.contains(t)) {
                     x *= 0.6;
                  }

                  w.put(t, x);
                  total += x;
               }
            }
         }

         if (total <= 0.0) {
            return null;
         } else {
            double r = this.boss.rng().nextDouble() * total;

            for (Entry<AttackType, Double> e : w.entrySet()) {
               r -= e.getValue();
               if (r <= 0.0) {
                  return e.getKey();
               }
            }

            return w.keySet().iterator().next();
         }
      }
   }

   public void used(AttackType t) {
      long now = this.boss.sw().getGameTime();
      this.readyAt.put(t, now + (long)(t.cooldownTicks * (this.boss.rage() ? 0.55 : (this.boss.fury() ? 0.7 : 1.0))));
      this.history.addLast(t);

      while (this.history.size() > 3) {
         this.history.removeFirst();
      }
   }
}
