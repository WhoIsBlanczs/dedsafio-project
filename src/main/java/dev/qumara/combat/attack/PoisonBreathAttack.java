package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.VenomManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public class PoisonBreathAttack extends BossAttack {
   public static final float T0 = 16.0F;
   public static final float T1 = 60.0F;
   public static final float TOTAL = 80.0F;
   public static final float START_DEG = -40.0F;
   public static final float END_DEG = 40.0F;
   public static final double HALF_ANGLE = 14.0;
   public static final double R_IN = 5.2F;
   public static final double R_OUT = 23.399999141693115;

   @Override
   public String animation() {
      return "poison_breath";
   }

   @Override
   public float total() {
      return 80.0F;
   }

   private static Vec3 dirAt(QumaraEntity b, float now) {
      double u = Mth.clamp((now - 16.0F) / 44.0F, 0.0F, 1.0F);
      return aim(b, -40.0 + 80.0 * u);
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      Vec3 d0 = aim(b, -40.0);
      Vec3 d1 = aim(b, -39.0);
      double a0 = Math.atan2(d0.z, d0.x);
      double a1 = Math.atan2(d1.z, d1.x);
      double sign = Math.signum(Mth.wrapDegrees((float)Math.toDegrees(a1 - a0)));
      float sweep = (float)(sign * Math.toRadians(80.0));
      this.show(
         b,
         new DangerShape.Arc(b.getX(), b.getZ(), 5.2F, 23.4F, (float)a0, sweep),
         b.groundY(b.getX(), b.getZ()),
         16.0F,
         50.0F,
         1
      );
      b.sound(ModSounds.WARNING, 3.0F, 0.6F);
      b.sound(ModSounds.SPAWN_RUMBLE, 3.5F, 1.1F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (!(now < 16.0F) && !(now > 61.0F)) {
         Vec3 dir = dirAt(b, now);
         Vec3 mouth = b.position().add(dir.scale(4.5)).add(0.0, 11.91937456279993, 0.0);

         for (double d = 0.0; d < 23.399999141693115; d += 2.2) {
            double spread = 0.4 + d * 0.16;
            Vec3 p = mouth.add(dir.scale(d)).add(0.0, -d * 0.18, 0.0);
            b.sw().sendParticles(ParticleTypes.SNEEZE, p.x, p.y, p.z, 1, spread * 0.5, spread * 0.3, spread * 0.5, 0.01);
            if (((int)(d / 2.2) + (int)now) % 2 == 0) {
               b.sw().sendParticles(Vfx.POISON_DUST, p.x, p.y, p.z, 2, spread * 0.4, spread * 0.25, spread * 0.4, 0.0);
            }
         }

         if (crossed(prev, now, 16.0F) || (int)now % 12 == 0 && (int)prev != (int)now) {
            b.sound(ModSounds.TONGUE_LASH, 3.0F, 0.5F);
         }

         if ((int)now % 4 == 0 && (int)prev != (int)now) {
            double cosMax = Math.cos(Math.toRadians(14.0));

            for (ServerPlayer p : b.players()) {
               Vec3 rel = p.position().subtract(b.position()).multiply(1.0, 0.0, 1.0);
               double dist = rel.length();
               if (!(dist < 5.2F)
                  && !(dist > 23.399999141693115)
                  && !(Math.abs(p.getY() - b.groundY(p.getX(), p.getZ())) > 9.0)
                  && !(rel.normalize().dot(dir) < cosMax)) {
                  b.hurtPlayer(p, 3.0F);
                  VenomManager.apply(b, p, 80, 1);
               }
            }
         }
      }
   }
}
