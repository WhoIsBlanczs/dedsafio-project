package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public class CycloneAttack extends BossAttack {
   public static final float TOTAL = 92.0F;
   public static final float T0 = 20.0F;
   public static final float T1 = 64.0F;
   public static final float PSI0 = -28.0F;
   public static final float PSI1 = 720.0F;
   public static final float R_IN = 7.2799997F;
   public static final float R_OUT = 16.64F;
   private DangerZone zone;
   private Vec3 center;
   private final Map<UUID, Long> lastHit = new HashMap<>();

   @Override
   public String animation() {
      return "cyclone";
   }

   @Override
   public float total() {
      return 92.0F;
   }

   private static float smooth(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float psiAt(float clock) {
      return -28.0F + 748.0F * smooth((clock - 20.0F) / 44.0F);
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      this.center = b.position();
      double y = b.groundY(this.center.x, this.center.z);
      Vec3 d0 = armDir(b, -28.0F);
      Vec3 d1 = armDir(b, -27.0F);
      double a0 = Math.atan2(d0.z, d0.x);
      double a1 = Math.atan2(d1.z, d1.x);
      double sign = Math.signum(Mth.wrapDegrees((float)Math.toDegrees(a1 - a0)));
      this.zone = this.show(
         b,
         new DangerShape.Arc(this.center.x, this.center.z, 7.2799997F, 16.64F, (float)a0, (float)(sign * Math.PI * 2.0 - sign * 0.001)),
         y,
         20.0F,
         52.0F,
         1
      );
      b.sound(ModSounds.WARNING, 3.0F, 0.7F);
      b.sound(ModSounds.ARM_MOVE, 4.0F, 0.6F);
   }

   private static Vec3 armDir(QumaraEntity b, float psiDeg) {
      double a = Math.toRadians(psiDeg);
      return b.right().scale(Math.cos(a)).add(b.forward().scale(Math.sin(a)));
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 14.0F)) {
         b.sound(ModSounds.WARNING, 3.0F, 1.1F);
      }

      if (!(now < 20.0F) && !(prev > 65.0F)) {
         float pn = psiAt(Math.min(now, 64.0F));
         float pp = psiAt(Math.max(prev, 20.0F));
         float lo = Math.min(pp, pn) - 8.0F;
         float width = Math.abs(pn - pp) + 16.0F;
         long t = b.sw().getGameTime();

         for (int arm = 0; arm < 2; arm++) {
            float psi = pn + arm * 180.0F;
            Vec3 tip = this.center.add(armDir(b, psi).scale(14.039999485015871));
            Vfx.drag(b.sw(), new Vec3(tip.x, b.groundY(tip.x, tip.z), tip.z), armDir(b, psi));
            Vfx.drag(b.sw(), this.center.add(armDir(b, psi).scale(8.839999675750732)), armDir(b, psi));
         }

         if ((int)now % 6 == 0) {
            b.sound(ModSounds.ARM_MOVE, 2.5F, 0.55F + 0.3F * smooth((now - 20.0F) / 44.0F));
         }

         for (ServerPlayer p : b.zones().playersIn(this.zone)) {
            Long last = this.lastHit.get(p.getUUID());
            if (last == null || t - last >= b.ticks(15.0F)) {
               Vec3 rel = p.position().subtract(this.center).multiply(1.0, 0.0, 1.0);
               double psiP = Math.toDegrees(Math.atan2(rel.dot(b.forward()), rel.dot(b.right())));

               for (int arm = 0; arm < 2; arm++) {
                  double diff = ((psiP - arm * 180.0 - lo) % 360.0 + 360.0) % 360.0;
                  if (!(diff > width)) {
                     this.lastHit.put(p.getUUID(), t);
                     b.hurtPlayer(p, 11.0F);
                     Vec3 out = rel.lengthSqr() < 1.0E-4 ? b.forward() : rel.normalize();
                     double a = Math.toRadians(psiP + 90.0);
                     Vec3 tangent = b.right().scale(Math.cos(a)).add(b.forward().scale(Math.sin(a)));
                     p.setDeltaMovement(out.x * 0.7 + tangent.x * 0.9, 0.5, out.z * 0.7 + tangent.z * 0.9);
                     p.needsSync = true;
                     b.sound(ModSounds.IMPACT, 3.0F, 1.2F);
                     b.heavy(3.0F, 1.2F);
                     break;
                  }
               }
            }
         }

         if (crossed(prev, now, 64.0F)) {
            b.shake(12, 0.4F);
         }
      }
   }
}
