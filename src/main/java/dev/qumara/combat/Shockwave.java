package dev.qumara.combat;

import dev.qumara.entity.QumaraEntity;
import dev.qumara.vfx.Vfx;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class Shockwave implements Lingering {
   private final Vec3 center;
   private final double r0;
   private final double r1;
   private final int ticks;
   private final float damage;
   private final Set<UUID> hit = new HashSet<>();
   private final Consumer<ServerPlayer> onHit;
   private int t = 0;

   public Shockwave(Vec3 center, double r0, double r1, int ticks, float damage) {
      this(center, r0, r1, ticks, damage, null);
   }

   public Shockwave(Vec3 center, double r0, double r1, int ticks, float damage, Consumer<ServerPlayer> onHit) {
      this.center = center;
      this.r0 = r0;
      this.r1 = r1;
      this.ticks = Math.max(1, ticks);
      this.damage = damage;
      this.onHit = onHit;
   }

   @Override
   public boolean tick(QumaraEntity boss) {
      this.t++;
      double r = this.r0 + (this.r1 - this.r0) * Math.min(1.0, (double)this.t / this.ticks);
      Vfx.ring(boss.sw(), Vfx.DIRT, this.center, r, (int)(r * 7.0), 0.25, 0.04);
      Vfx.ring(boss.sw(), Vfx.BROWN_DUST, this.center, r, (int)(r * 3.0), 0.5, 0.0);

      for (ServerPlayer p : boss.sw().players()) {
         if (!p.isSpectator() && p.isAlive() && !this.hit.contains(p.getUUID())) {
            double d = Math.hypot(p.getX() - this.center.x, p.getZ() - this.center.z);
            if (Math.abs(d - r) <= 1.2 && p.onGround() && Math.abs(p.getY() - this.center.y) < 2.5) {
               this.hit.add(p.getUUID());
               if (this.damage > 0.0F) {
                  boss.hurtPlayer(p, this.damage);
               }

               if (this.onHit != null) {
                  this.onHit.accept(p);
               }

               Vec3 away = new Vec3(p.getX() - this.center.x, 0.0, p.getZ() - this.center.z).normalize();
               p.setDeltaMovement(away.x * 0.9, 0.55, away.z * 0.9);
               p.needsSync = true;
            }
         }
      }

      return this.t >= this.ticks + 2;
   }
}
