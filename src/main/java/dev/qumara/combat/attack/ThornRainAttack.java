package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class ThornRainAttack extends BossAttack {
   public static final float[] VOLLEY = new float[]{20.0F, 27.0F, 34.0F, 41.0F, 48.0F};
   public static final float FLIGHT = 22.0F;
   public static final float TOTAL = 78.0F;
   public static final float RADIUS = 2.9F;
   private final List<ThornRainAttack.Spike> spikes = new ArrayList<>();

   @Override
   public String animation() {
      return "thorn_rain";
   }

   @Override
   public float total() {
      return 78.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      b.sound(ModSounds.WARNING, 3.0F, 0.8F);
      b.sound(ModSounds.GARDEN_BLOOM, 3.5F, 0.6F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      for (float v : VOLLEY) {
         if (crossed(prev, now, v)) {
            this.volley(b, v);
         }
      }

      for (int i = this.spikes.size() - 1; i >= 0; i--) {
         ThornRainAttack.Spike s = this.spikes.get(i);
         if (now < s.impact && (int)now % 2 == 0) {
            double h = Math.max(0.5, (s.impact - now) * 0.9);
            b.sw().sendParticles(Vfx.GREEN_DUST, s.at.x, s.at.y + h, s.at.z, 3, 0.5, 0.2, 0.5, 0.0);
            b.sw().sendParticles(ParticleTypes.FALLING_SPORE_BLOSSOM, s.at.x, s.at.y + h + 1.5, s.at.z, 1, 0.6, 0.3, 0.6, 0.0);
         }

         if (crossed(prev, now, s.impact)) {
            this.impact(b, s);
            this.spikes.remove(i);
         }
      }
   }

   private void volley(QumaraEntity b, float at) {
      List<ServerPlayer> ps = b.players();
      int n = Math.min(36, 4 + b.phase() * 2 + Math.min(ps.size() / 2, 18));
      List<Vec3> pts = new ArrayList<>();
      int guard = 0;

      while (pts.size() < n && guard++ < 120) {
         Vec3 p;
         if (pts.size() < Math.min(Math.max(2, ps.size() / 6), ps.size())) {
            ServerPlayer t = ps.get(b.rng().nextInt(ps.size()));
            p = t.position().add(t.getDeltaMovement().multiply(b.ticks(22.0F) * 0.5, 0.0, b.ticks(22.0F) * 0.5));
         } else {
            double a = b.rng().nextDouble() * Math.PI * 2.0;
            double r = (3.0 + b.rng().nextDouble() * 10.0) * 2.6F;
            Vec3 base = !ps.isEmpty() && b.rng().nextFloat() < 0.5F ? ps.get(b.rng().nextInt(ps.size())).position() : b.position();
            if (base != b.position()) {
               r = 1.0 + b.rng().nextDouble() * 8.0;
            }

            p = base.add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
         }

         if (!(p.distanceToSqr(b.position().x, p.y, b.position().z) < 25.0)) {
            boolean ok = true;
            Iterator y = pts.iterator();

            while (true) {
               if (y.hasNext()) {
                  Vec3 q = (Vec3)y.next();
                  if (!(q.distanceToSqr(p.x, q.y, p.z) < 21.159999999999997)) {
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
         DangerZone z = this.show(b, new DangerShape.Circle(px.x, px.z, 2.9F), y, 22.0F, 5.0F, 3);
         this.spikes.add(new ThornRainAttack.Spike(z, new Vec3(px.x, y, px.z), at + 22.0F));
      }

      b.sound(ModSounds.WARNING, 2.5F, 1.0F);
      b.sound(ModSounds.VINE_WHIP, 2.0F, 0.8F);
   }

   private void impact(QumaraEntity b, ThornRainAttack.Spike s) {
      Vfx.rootEruption(b.sw(), s.at);
      Vfx.burst(b.sw(), Vfx.GREEN_DUST, s.at.add(0.0, 1.0, 0.0), 20, 1.4, 0.05);
      b.plants().sprout(Blocks.POINTED_DRIPSTONE.defaultBlockState(), s.at, 3.3799996F, 7.7999997F, 0.0F, 0.0F, b.rng().nextFloat() * 360.0F, 0, 3, 26, 8);
      b.plants()
         .sprout(Blocks.POINTED_DRIPSTONE.defaultBlockState(), s.at.add(0.6, 0.0, 0.4), 2.34F, 5.72F, 10.0F, -10.0F, b.rng().nextFloat() * 360.0F, 1, 3, 25, 8);

      for (ServerPlayer p : b.zones().playersIn(s.zone)) {
         b.hurtPlayer(p, 10.0F);
         p.addEffect(new MobEffectInstance(MobEffects.POISON, 80 + b.phase() * 40, 1));
         p.setDeltaMovement(0.0, 0.45, 0.0);
         p.needsSync = true;
      }

      b.sound(ModSounds.ROOTS_GROW, 2.5F, 1.3F);
   }

   private record Spike(DangerZone zone, Vec3 at, float impact) {
   }
}
