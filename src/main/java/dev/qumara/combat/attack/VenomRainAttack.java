package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.PoisonPool;
import dev.qumara.combat.VenomManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class VenomRainAttack extends BossAttack {
   public static final float[] VOLLEY = new float[]{16.0F, 26.0F, 36.0F, 46.0F};
   public static final float FLIGHT = 22.0F;
   public static final float TOTAL = 72.0F;
   public static final float RADIUS = 7.8F;
   private final List<VenomRainAttack.Drop> drops = new ArrayList<>();

   @Override
   public String animation() {
      return "venom_rain";
   }

   @Override
   public float total() {
      return 72.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      b.sound(ModSounds.WARNING, 3.0F, 0.7F);
      b.sound(ModSounds.GARDEN_BLOOM, 3.5F, 0.5F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      for (float v : VOLLEY) {
         if (crossed(prev, now, v)) {
            this.volley(b, v);
         }
      }

      for (int i = this.drops.size() - 1; i >= 0; i--) {
         VenomRainAttack.Drop d = this.drops.get(i);
         if (now < d.impact && (int)now % 2 == 0) {
            double h = Math.max(0.5, (d.impact - now) * 1.2);
            b.sw().sendParticles(Vfx.POISON_DUST, d.at.x, d.at.y + h, d.at.z, 3, 0.4, 0.2, 0.4, 0.0);
            b.sw().sendParticles(ParticleTypes.ITEM_SLIME, d.at.x, d.at.y + h, d.at.z, 1, 0.3, 0.2, 0.3, 0.0);
         }

         if (crossed(prev, now, d.impact)) {
            this.impact(b, d);
            this.drops.remove(i);
         }
      }
   }

   private void volley(QumaraEntity b, float at) {
      List<ServerPlayer> ps = b.players();
      int n = Math.min(30, 4 + b.phase() * 2 + Math.min(ps.size() / 2, 16));
      List<Vec3> pts = new ArrayList<>();
      int guard = 0;

      while (pts.size() < n && guard++ < 120) {
         Vec3 p;
         if (!ps.isEmpty() && pts.size() < Math.min(Math.max(2, ps.size() / 3), ps.size())) {
            ServerPlayer t = ps.get(b.rng().nextInt(ps.size()));
            p = t.position().add(t.getDeltaMovement().multiply(b.ticks(22.0F) * 0.5, 0.0, b.ticks(22.0F) * 0.5));
         } else {
            double a = b.rng().nextDouble() * Math.PI * 2.0;
            double r = (3.0 + b.rng().nextDouble() * 5.0) * 7.8F;
            p = b.position().add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
         }

         if (!(p.distanceToSqr(b.position().x, p.y, b.position().z) < 324.0)) {
            boolean ok = true;
            Iterator y = pts.iterator();

            while (true) {
               if (y.hasNext()) {
                  Vec3 q = (Vec3)y.next();
                  if (!(q.distanceToSqr(p.x, q.y, p.z) < 225.0)) {
                     continue;
                  }

                  ok = false;
               }

               if (ok) {
                  pts.add(p);
               }
               break;
            }
         }
      }

      for (Vec3 px : pts) {
         double y = b.groundY(px.x, px.z);
         DangerZone z = this.show(b, new DangerShape.Circle(px.x, px.z, 7.8F), y, 22.0F, 5.0F, 3);
         this.drops.add(new VenomRainAttack.Drop(z, new Vec3(px.x, y, px.z), at + 22.0F));
      }

      b.sound(ModSounds.WARNING, 2.5F, 1.0F);
      b.sound(ModSounds.VINE_WHIP, 2.0F, 0.6F);
   }

   private void impact(QumaraEntity b, VenomRainAttack.Drop d) {
      for (ServerPlayer p : b.zones().playersIn(d.zone)) {
         b.hurtPlayer(p, 9.0F);
         VenomManager.apply(b, p, 100 + 20 * b.phase(), 1);
         p.setDeltaMovement(0.0, 0.4, 0.0);
         p.needsSync = true;
      }

      Vfx.poisonBurst(b.sw(), d.at, 7.8F);
      b.addLingering(new PoisonPool(d.at, 7.8F, 100));
      b.sound(ModSounds.ROOTS_GROW, 2.0F, 1.6F);
   }

   private record Drop(DangerZone zone, Vec3 at, float impact) {
   }
}
