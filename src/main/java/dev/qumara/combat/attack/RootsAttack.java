package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.RootedManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class RootsAttack extends BossAttack {
   public static final float IMPACT = 26.0F;
   public static final float TOTAL = 48.0F;
   public static final float RADIUS = 2.3F;
   private final List<DangerZone> roots = new ArrayList<>();

   @Override
   public String animation() {
      return "roots_cast";
   }

   @Override
   public float total() {
      return 48.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      List<ServerPlayer> ps = b.players();
      List<Vec3> pts = new ArrayList<>();
      int total = Math.min(40, (b.phase() >= 2 ? 14 : (b.fury() ? 11 : 7)) + Math.min(ps.size() / 2, 24));
      List<ServerPlayer> shuffled = new ArrayList<>(ps);
      Collections.shuffle(shuffled, b.rng());

      for (int i = 0; i < Math.min(Math.max(3, ps.size() / 5), shuffled.size()); i++) {
         ServerPlayer p = shuffled.get(i);
         Vec3 lead = p.position().add(p.getDeltaMovement().multiply(b.ticks(26.0F) * 0.5, 0.0, b.ticks(26.0F) * 0.5));
         this.tryAdd(pts, new Vec3(lead.x, p.getY(), lead.z), b, 2.0);
      }

      int guard = 0;

      while (pts.size() < total && guard++ < 80) {
         Vec3 c = ps.isEmpty() ? b.position() : ps.get(b.rng().nextInt(ps.size())).position();
         double a = b.rng().nextDouble() * Math.PI * 2.0;
         double r = (2.5 + b.rng().nextDouble() * 6.5) * 2.6F;
         this.tryAdd(pts, new Vec3(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r), b, 3.2);
      }

      for (Vec3 p : pts) {
         double y = b.groundY(p.x, p.z);
         this.roots.add(this.show(b, new DangerShape.Circle(p.x, p.z, 2.3F), y, 26.0F, 8.0F, 3));
      }

      b.sound(ModSounds.WARNING, 2.0F, 0.8F);
      b.sound(ModSounds.EARTH_CRACK, 2.5F, 1.2F);
   }

   private void tryAdd(List<Vec3> pts, Vec3 p, QumaraEntity b, double minSep) {
      if (!(p.distanceToSqr(b.position().x, p.y, b.position().z) < 27.040000000000003)
         && !(p.distanceToSqr(b.position().x, p.y, b.position().z) > 1024.0)) {
         for (Vec3 q : pts) {
            if (q.distanceToSqr(p.x, q.y, p.z) < minSep * minSep) {
               return;
            }
         }

         pts.add(p);
      }
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 10.0F)) {
         b.sound(ModSounds.ROOTS_GROW, 2.5F, 0.7F);
      }

      if (now < 26.0F && (int)now % 3 == 0) {
         for (DangerZone z : this.roots) {
            if (z.shape() instanceof DangerShape.Circle c) {
               Vfx.burst(b.sw(), Vfx.DIRT, new Vec3(c.x(), z.y() + 0.1, c.z()), 2, 0.7, 0.03);
            }
         }
      }

      if (crossed(prev, now, 26.0F)) {
         for (DangerZone zx : this.roots) {
            DangerShape.Circle c = (DangerShape.Circle)zx.shape();
            Vec3 at = new Vec3(c.x(), zx.y(), c.z());
            Vfx.rootEruption(b.sw(), at);
            float[] h = new float[]{3.2F, 2.5F, 2.0F};
            float[] tx = new float[]{0.0F, 16.0F, -10.0F};
            float[] tz = new float[]{0.0F, -8.0F, 18.0F};
            float[] yaw = new float[]{0.0F, 120.0F, 240.0F};

            for (int i = 0; i < 3; i++) {
               b.plants()
                  .sprout(
                     Blocks.MANGROVE_ROOTS.defaultBlockState(),
                     at.add(Math.cos(Math.toRadians(yaw[i])) * 0.45 * i, 0.0, Math.sin(Math.toRadians(yaw[i])) * 0.45 * i),
                     (1.1F - 0.15F * i) * 2.6F,
                     h[i] * 2.6F,
                     tx[i],
                     tz[i],
                     yaw[i],
                     0,
                     5,
                     36,
                     10
                  );
            }

            for (ServerPlayer p : b.zones().playersIn(zx)) {
               b.hurtPlayer(p, 9.0F);
               RootedManager.root(p, 50);
               p.setDeltaMovement(0.0, 0.25, 0.0);
               p.needsSync = true;
            }
         }

         b.sound(ModSounds.ROOTS_GROW, 3.5F, 0.9F);
         b.sound(ModSounds.EARTH_CRACK, 3.0F, 1.0F);
         b.shake(10, 0.3F);
      }
   }
}
