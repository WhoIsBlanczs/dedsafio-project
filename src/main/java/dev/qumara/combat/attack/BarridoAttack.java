package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Barrido: Qumara pega la mano al suelo y da una vuelta completa, barriendo todo a su alrededor.
 * Usa la animación "barrido" (una sola vuelta) que sale del ciclón.
 */
public class BarridoAttack extends BossAttack {
   public static final float TOTAL = 72.0F;
   public static final float T0 = 20.0F;
   public static final float T1 = 44.0F;
   public static final float PSI0 = -28.0F;
   public static final float R_IN = 7.5F;
   public static final float R_OUT = 49.92F;
   public static final float ALCANCE = 42.12F;
   private DangerZone zone;
   private Vec3 center;
   private final Set<UUID> hit = new HashSet<>();

   @Override
   public String animation() {
      return "barrido";
   }

   @Override
   public float total() {
      return TOTAL;
   }

   private static float smooth(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   /** Ángulo del brazo: el del ciclón comprimido a una vuelta (de -28° a 360°). */
   static float psiAt(float clock) {
      if (clock <= T0) {
         return PSI0;
      }
      if (clock >= T1) {
         return 360.0F;
      }
      float u = (clock - T0) / (T1 - T0);
      float tc = 20.0F + u * 44.0F;
      float ciclon = -28.0F + 748.0F * smooth((tc - 20.0F) / 44.0F);
      return ciclon - 360.0F * u;
   }

   private static Vec3 armDir(QumaraEntity b, float psiDeg) {
      double a = Math.toRadians(psiDeg);
      return b.right().scale(Math.cos(a)).add(b.forward().scale(Math.sin(a)));
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      this.center = b.position();
      double y = b.groundY(this.center.x, this.center.z);
      Vec3 d0 = armDir(b, PSI0);
      Vec3 d1 = armDir(b, PSI0 + 1.0F);
      double a0 = Math.atan2(d0.z, d0.x);
      double a1 = Math.atan2(d1.z, d1.x);
      double sign = Math.signum(Mth.wrapDegrees((float)Math.toDegrees(a1 - a0)));
      this.zone = this.show(
         b, new DangerShape.Arc(this.center.x, this.center.z, R_IN, R_OUT, (float)a0, (float)(sign * Math.PI * 2.0 - sign * 0.001)), y, T0, 28.0F, 10
      );
      b.sound(ModSounds.WARNING, 3.0F, 0.75F);
      b.sound(ModSounds.ARM_MOVE, 4.0F, 0.6F);
   }

   private Vec3 suelo(QumaraEntity b, Vec3 p, double dy) {
      return new Vec3(p.x, b.groundY(p.x, p.z) + dy, p.z);
   }

   /** Media luna blanca grande (el tamaño del barrido va en la velocidad X cuando count = 0). */
   static void mediaLuna(ServerLevel w, double x, double y, double z, double tamano) {
      w.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 0, -2.0 * (tamano - 1.0), 0.0, 0.0, 1.0);
   }

   /** Medias lunas blancas a lo largo del brazo, pegadas al suelo (como el golpe de barrido). */
   private void estela(QumaraEntity b, float psi) {
      ServerLevel w = b.sw();
      Vec3 dir = armDir(b, psi);
      for (double r = 12.0; r <= 48.0; r += 3.0) {
         Vec3 p = this.suelo(b, this.center.add(dir.scale(r)), 0.6);
         mediaLuna(w, p.x, p.y, p.z, 6.0 + b.getRandom().nextDouble() * 2.0);
      }
      Vec3 tip = this.suelo(b, this.center.add(dir.scale(ALCANCE)), 0.0);
      Vfx.drag(w, tip, dir);
      Vfx.drag(w, this.suelo(b, this.center.add(dir.scale(26.52F)), 0.0), dir);
      w.sendParticles(ParticleTypes.CLOUD, tip.x, tip.y + 0.3, tip.z, 2, 0.6, 0.1, 0.6, 0.02);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      ServerLevel w = b.sw();
      if (crossed(prev, now, 10.0F)) {
         Vfx.ring(w, Vfx.DIRT, this.suelo(b, this.center, 0.1), 45.0, 120, 0.1, 0.05);
      }
      if ((int)now % 2 == 0 && now < T1 + 10.0F) {
         Vec3 c0 = this.suelo(b, this.center, 0.5);
         w.sendParticles(ParticleTypes.END_ROD, c0.x, c0.y + 2.0, c0.z, 14, 27.0, 7.5, 27.0, 0.01);
         w.sendParticles(ParticleTypes.FIREWORK, c0.x, c0.y + 1.0, c0.z, 6, 24.0, 4.5, 24.0, 0.01);
      }
      if (crossed(prev, now, 14.0F)) {
         b.sound(ModSounds.WARNING, 3.0F, 1.1F);
      }
      if (crossed(prev, now, T0)) {
         w.playSound(null, this.center.x, this.center.y, this.center.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 4.0F, 0.5F);
         b.sound(ModSounds.ARM_MOVE, 4.0F, 0.5F);
      }

      if (!(now < T0) && !(prev > T1 + 1.0F)) {
         float pp = psiAt(Math.max(prev, T0));
         float pn = psiAt(Math.min(now, T1));
         // trazo entre el ángulo anterior y el actual para que la estela no deje huecos
         int pasos = Math.max(1, (int)Math.ceil(Math.abs(pn - pp) / 8.0F));
         for (int i = 1; i <= pasos; i++) {
            this.estela(b, pp + (pn - pp) * i / pasos);
         }

         if ((int)now % 4 == 0) {
            w.playSound(null, this.center.x, this.center.y, this.center.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 3.0F, 0.55F + 0.35F * smooth((now - T0) / (T1 - T0)));
            b.sound(ModSounds.ARM_MOVE, 2.5F, 0.6F);
         }

         float lo = Math.min(pp, pn) - 10.0F;
         float hi = Math.max(pp, pn) + 10.0F;
         for (ServerPlayer p : b.zones().playersIn(this.zone)) {
            if (this.hit.contains(p.getUUID())) {
               continue;
            }
            Vec3 rel = p.position().subtract(this.center).multiply(1.0, 0.0, 1.0);
            double psiP = Math.toDegrees(Math.atan2(rel.dot(b.forward()), rel.dot(b.right())));
            // el brazo puede ir por encima de 180°: prueba el ángulo del jugador en las dos vueltas posibles
            boolean dentro = false;
            for (int k = -1; k <= 1 && !dentro; k++) {
               double a = psiP + 360.0 * k;
               dentro = a >= lo && a <= hi;
            }
            if (dentro) {
               this.hit.add(p.getUUID());
               b.hurtPlayer(p, 13.0F);
               Vec3 out = rel.lengthSqr() < 1.0E-4 ? b.forward() : rel.normalize();
               double a = Math.toRadians(psiP + 90.0);
               Vec3 tangent = b.right().scale(Math.cos(a)).add(b.forward().scale(Math.sin(a)));
               p.setDeltaMovement(out.x * 1.1 + tangent.x * 1.2, 0.55, out.z * 1.1 + tangent.z * 1.2);
               p.needsSync = true;
               w.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX(), p.getY() + 1.0, p.getZ(), 3, 0.4, 0.3, 0.4, 0.0);
               w.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.0, p.getZ(), 12, 0.4, 0.5, 0.4, 0.3);
               b.sound(ModSounds.IMPACT, 3.0F, 1.2F);
               b.heavy(3.0F, 1.2F);
            }
         }

         if (crossed(prev, now, T1)) {
            // cierre: anillo de medias lunas y polvo alrededor de todo el círculo
            Vec3 c = this.suelo(b, this.center, 0.0);
            for (double r = 15.0; r <= 45.0; r += 7.5) {
               int n = (int)(r * 1.2);
               for (int i = 0; i < n; i++) {
                  double a = Math.PI * 2 * i / n;
                  double px = c.x + Math.cos(a) * r;
                  double pz = c.z + Math.sin(a) * r;
                  mediaLuna(w, px, b.groundY(px, pz) + 0.6, pz, 7.0);
               }
            }
            Vfx.ring(w, Vfx.DIRT, c, 42.0, 100, 0.2, 0.15);
            Vfx.ring(w, Vfx.LEAVES, c, 33.0, 80, 0.6, 0.1);
            Vfx.ring(w, ParticleTypes.CLOUD, c, 39.0, 80, 0.3, 0.05);
            b.shake(12, 0.4F);
            b.sound(ModSounds.IMPACT, 3.5F, 0.7F);
         }
      }
   }
}
