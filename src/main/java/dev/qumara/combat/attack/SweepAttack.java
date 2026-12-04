package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public class SweepAttack extends BossAttack {
   public static final float PSI0 = -15.0F;
   public static final float PSI1 = 150.0F;
   public static final float T0 = 20.0F;
   public static final float T1 = 40.0F;
   public static final float TOTAL = 68.0F;
   public static final float R_IN = 7.2799997F;
   public static final float R_OUT = 16.64F;
   public static final double SIDE = 1.8459999322891234;
   public static final double BACK = 1.3F;
   private char side;
   private final boolean second;
   private Vec3 shoulder;
   private final Set<UUID> hit = new HashSet<>();
   private DangerZone zone;

   public SweepAttack() {
      this(' ', false);
   }

   private SweepAttack(char side, boolean second) {
      this.side = side;
      this.second = second;
   }

   @Override
   public String animation() {
      return "sweep_" + this.side;
   }

   @Override
   public float total() {
      return 68.0F;
   }

   private Vec3 dir(QumaraEntity b, float psiDeg) {
      double s = this.side == 'r' ? 1.0 : -1.0;
      double a = Math.toRadians(psiDeg);
      return b.right().scale(s * Math.cos(a)).add(b.forward().scale(Math.sin(a)));
   }

   private static float smooth(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float psiAt(float clock) {
      return -15.0F + 165.0F * smooth((clock - 20.0F) / 20.0F);
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      if (this.side == ' ') {
         Vec3 d = target == null ? Vec3.ZERO : target.position().subtract(b.position());
         this.side = (char)(d.dot(b.right()) >= 0.0 ? 108 : 114);
      }

      double s = this.side == 'r' ? 1.8459999322891234 : -1.8459999322891234;
      this.shoulder = b.position().add(b.right().scale(s)).add(b.forward().scale(-1.3F));
      double y = b.groundY(this.shoulder.x, this.shoulder.z);
      this.shoulder = new Vec3(this.shoulder.x, y, this.shoulder.z);
      Vec3 d0 = this.dir(b, -15.0F);
      Vec3 d1 = this.dir(b, -14.0F);
      double a0 = Math.atan2(d0.z, d0.x);
      double a1 = Math.atan2(d1.z, d1.x);
      double sign = Math.signum(Mth.wrapDegrees((float)Math.toDegrees(a1 - a0)));
      float sweep = (float)(sign * Math.toRadians(165.0));
      this.zone = this.show(
         b, new DangerShape.Arc(this.shoulder.x, this.shoulder.z, 7.2799997F, 16.64F, (float)a0, sweep), y, 20.0F, 26.0F, 1
      );
      b.sound(ModSounds.ARM_MOVE, 3.0F, 0.7F);
      b.sound(ModSounds.WARNING, 2.0F, 0.8F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 15.0F)) {
         b.sound(ModSounds.WARNING, 2.0F, 1.1F);
      }

      if (crossed(prev, now, 20.0F)) {
         b.sound(ModSounds.ARM_MOVE, 3.5F, 0.5F);
      }

      if (!(now < 20.0F) && !(prev > 41.0F)) {
         float p0 = psiAt(Math.max(prev, 20.0F));
         float p1 = psiAt(Math.min(now, 40.0F));
         float lo = Math.min(p0, p1) - 7.0F;
         float hi = Math.max(p0, p1) + 7.0F;
         double s = this.side == 'r' ? 1.0 : -1.0;
         Vec3 tip = this.shoulder.add(this.dir(b, p1).scale(14.039999485015871));
         Vfx.drag(b.sw(), new Vec3(tip.x, b.groundY(tip.x, tip.z), tip.z), this.dir(b, p1));
         Vfx.drag(b.sw(), this.shoulder.add(this.dir(b, p1).scale(9.36F)), this.dir(b, p1));
         if (now > 22.0F && (int)now % 4 == 0) {
            b.sound(ModSounds.ARM_MOVE, 2.0F, 0.6F);
         }

         for (ServerPlayer pl : b.zones().playersIn(this.zone)) {
            if (!this.hit.contains(pl.getUUID())) {
               Vec3 rel = pl.position().subtract(this.shoulder).multiply(1.0, 0.0, 1.0);
               double psi = Math.toDegrees(Math.atan2(rel.dot(b.forward()), rel.dot(b.right().scale(s))));
               if (!(psi < lo) && !(psi > hi)) {
                  this.hit.add(pl.getUUID());
                  b.hurtPlayer(pl, 12.0F);
                  double a = Math.toRadians(psi);
                  Vec3 tangent = b.right().scale(-s * Math.sin(a)).add(b.forward().scale(Math.cos(a)));
                  pl.setDeltaMovement(tangent.x * 1.5, 0.45, tangent.z * 1.5);
                  pl.needsSync = true;
                  b.sound(ModSounds.IMPACT, 2.5F, 1.2F);
                  b.heavy(2.5F, 1.2F);
               }
            }
         }

         if (crossed(prev, now, 40.0F)) {
            b.shake(8, 0.3F);
         }
      }
   }

   @Override
   public BossAttack next(QumaraEntity b) {
      return b.fury() && !this.second ? new SweepAttack((char)(this.side == 'r' ? 'l' : 'r'), true) : null;
   }
}
