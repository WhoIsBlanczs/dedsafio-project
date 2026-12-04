package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.Shockwave;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class SlamAttack extends BossAttack {
   public static final float IMPACT = 29.0F;
   public static final float TOTAL = 52.0F;
   public static final float RADIUS = 7.7999997F;
   public static final float SHOCK_RADIUS = 19.5F;
   public static final double FORWARD = 12.48F;
   public static final double SIDE = 1.8459999322891234;
   private char side;
   private final boolean second;
   private Vec3 center;
   private DangerZone zone;

   public SlamAttack() {
      this(' ', false);
   }

   private SlamAttack(char side, boolean second) {
      this.side = side;
      this.second = second;
   }

   @Override
   public String animation() {
      return "slam_" + this.side;
   }

   @Override
   public float total() {
      return 52.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      if (this.side == ' ') {
         Vec3 d = target == null ? Vec3.ZERO : target.position().subtract(b.position());
         this.side = (char)(d.dot(b.right()) >= 0.0 ? 114 : 108);
      }

      double s = this.side == 'r' ? 1.8459999322891234 : -1.8459999322891234;
      this.center = b.position().add(b.forward().scale(12.48F)).add(b.right().scale(s));
      double y = b.groundY(this.center.x, this.center.z);
      this.center = new Vec3(this.center.x, y, this.center.z);
      this.zone = this.show(b, new DangerShape.Circle(this.center.x, this.center.z, 7.7999997F), y, 29.0F, 8.0F, 0);
      this.show(b, new DangerShape.Circle(this.center.x, this.center.z, 19.5F), y, 29.0F, 12.0F, 6);
      b.sound(ModSounds.ARM_MOVE, 3.0F, 0.8F);
      b.sound(ModSounds.WARNING, 2.0F, 0.7F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 8.0F)) {
         b.sound(ModSounds.ARM_MOVE, 3.0F, 0.6F);
      }

      if (crossed(prev, now, 25.0F)) {
         b.sound(ModSounds.WARNING, 2.0F, 1.1F);
      }

      if (crossed(prev, now, 29.0F)) {
         this.impact(b);
      }
   }

   private void impact(QumaraEntity b) {
      for (ServerPlayer p : b.zones().playersIn(this.zone)) {
         b.hurtPlayer(p, 16.0F);
         Vec3 away = p.position().subtract(this.center).multiply(1.0, 0.0, 1.0);
         away = away.lengthSqr() < 1.0E-4 ? b.forward() : away.normalize();
         p.setDeltaMovement(away.x * 0.8, 0.7, away.z * 0.8);
         p.needsSync = true;
      }

      Vfx.slamImpact(b.sw(), this.center);
      b.sound(ModSounds.IMPACT, 4.0F, 0.9F);
      b.heavy(4.0F, 0.9F);
      b.sound(ModSounds.EARTH_CRACK, 3.0F, 0.8F);
      b.shake(14, 0.55F);
      b.addLingering(new Shockwave(this.center, 7.7999997F, 19.5, b.ticks(10.0F), 7.0F));
   }

   @Override
   public BossAttack next(QumaraEntity b) {
      return b.fury() && !this.second ? new SlamAttack((char)(this.side == 'r' ? 'l' : 'r'), true) : null;
   }
}
