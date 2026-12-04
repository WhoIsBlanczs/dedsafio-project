package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.RootedManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class RootWaveAttack extends BossAttack {
   public static final float IMPACT = 24.0F;
   public static final float TOTAL = 60.0F;
   public static final float WAVE_TICKS = 14.0F;
   public static final double START = 5.719999790191651;
   public static final double LENGTH = 28.599998950958252;
   public static final double HALF = 3.8999999F;
   private final List<RootWaveAttack.Lane> lanes = new ArrayList<>();
   private final Set<UUID> hit = new HashSet<>();
   private float lastFront = 0.0F;

   @Override
   public String animation() {
      return "root_wave";
   }

   @Override
   public float total() {
      return 60.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      int n = b.phase() >= 2 ? 7 : (b.fury() ? 5 : 3);
      double spread = n >= 5 ? 24.0 : 30.0;

      for (int i = 0; i < n; i++) {
         double ang = (i - (n - 1) / 2.0) * spread;
         Vec3 dir = aim(b, ang);
         Vec3 o = b.position().add(dir.scale(5.719999790191651));
         double y = b.groundY(o.x, o.z);
         DangerZone z = this.show(
            b, new DangerShape.Strip(o.x, o.z, (float)dir.x, (float)dir.z, 28.599998F, 3.8999999F), y, 24.0F, 22.0F, 3
         );
         this.lanes.add(new RootWaveAttack.Lane(z, new Vec3(o.x, y, o.z), dir));
      }

      b.sound(ModSounds.WARNING, 2.5F, 0.7F);
      b.sound(ModSounds.EARTH_CRACK, 3.0F, 0.8F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (now < 24.0F && (int)now % 4 == 0) {
         for (RootWaveAttack.Lane l : this.lanes) {
            Vfx.burst(b.sw(), Vfx.DIRT, l.origin.add(l.dir.scale(14.299999475479126)).add(0.0, 0.2, 0.0), 3, 1.4, 0.02);
         }
      }

      if (crossed(prev, now, 24.0F)) {
         b.sound(ModSounds.IMPACT, 4.5F, 0.8F);
         b.heavy(4.5F, 0.8F);
         b.shake(14, 0.5F);
      }

      if (!(now < 24.0F)) {
         float f = Math.min(1.0F, (now - 24.0F) / 14.0F);
         if (!(f <= this.lastFront) || !(f < 1.0F)) {
            double from = this.lastFront * 28.599998950958252;
            double to = f * 28.599998950958252;

            for (RootWaveAttack.Lane l : this.lanes) {
               for (double d = Math.floor(from / 3.0) * 3.0 + 3.0; d <= to + 1.0E-6 && d <= 28.599998950958252; d += 3.0) {
                  Vec3 at = l.origin.add(l.dir.scale(d));
                  at = new Vec3(at.x, b.groundY(at.x, at.z), at.z);
                  Vfx.rootEruption(b.sw(), at);

                  for (int k = 0; k < 2; k++) {
                     b.plants()
                        .sprout(
                           Blocks.MANGROVE_ROOTS.defaultBlockState(),
                           at.add(l.dir.scale(0.3 * k)),
                           (1.2F - 0.3F * k) * 2.6F,
                           (2.6F - 0.6F * k) * 2.6F,
                           k == 0 ? 0 : 14,
                           k == 0 ? 0 : -12,
                           k * 140.0F,
                           0,
                           4,
                           20,
                           8
                        );
                  }
               }

               for (ServerPlayer p : b.zones().playersIn(l.zone)) {
                  if (!this.hit.contains(p.getUUID())) {
                     double along = p.position().subtract(l.origin).dot(l.dir);
                     if (!(along > to + 1.0)) {
                        this.hit.add(p.getUUID());
                        b.hurtPlayer(p, 12.0F);
                        RootedManager.root(p, 45);
                        p.setDeltaMovement(0.0, 0.55, 0.0);
                        p.needsSync = true;
                     }
                  }
               }
            }

            if (to > from) {
               b.sound(ModSounds.ROOTS_GROW, 3.0F, 0.8F + 0.4F * f);
            }

            this.lastFront = f;
         }
      }
   }

   private record Lane(DangerZone zone, Vec3 origin, Vec3 dir) {
   }
}
