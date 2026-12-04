package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.Shockwave;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class SlamBothAttack extends BossAttack {
   public static final float IMPACT = 34.0F;
   public static final float TOTAL = 60.0F;
   public static final float RADIUS = 11.959999F;
   public static final float SHOCK_RADIUS = 28.599998F;
   public static final double FORWARD = 12.999999523162842;
   private Vec3 center;
   private DangerZone zone;

   @Override
   public String animation() {
      return "slam_both";
   }

   @Override
   public float total() {
      return 60.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      Vec3 c = b.position().add(b.forward().scale(12.999999523162842));
      double y = b.groundY(c.x, c.z);
      this.center = new Vec3(c.x, y, c.z);
      this.zone = this.show(b, new DangerShape.Circle(this.center.x, this.center.z, 11.959999F), y, 34.0F, 9.0F, 0);
      this.show(b, new DangerShape.Circle(this.center.x, this.center.z, 28.599998F), y, 34.0F, 14.0F, 6);
      b.sound(ModSounds.ARM_MOVE, 4.0F, 0.6F);
      b.sound(ModSounds.WARNING, 2.5F, 0.6F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 10.0F)) {
         b.sound(ModSounds.ARM_MOVE, 4.0F, 0.5F);
      }

      if (crossed(prev, now, 26.0F)) {
         b.sound(ModSounds.WARNING, 2.5F, 0.9F);
      }

      if (crossed(prev, now, 30.0F)) {
         b.sound(ModSounds.WARNING, 2.5F, 1.2F);
      }

      if (crossed(prev, now, 34.0F)) {
         for (ServerPlayer p : b.zones().playersIn(this.zone)) {
            b.hurtPlayer(p, 20.0F);
            Vec3 away = p.position().subtract(this.center).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 1.0E-4 ? b.forward() : away.normalize();
            p.setDeltaMovement(away.x * 1.0, 0.85, away.z * 1.0);
            p.needsSync = true;
         }

         Vec3 side = b.right().scale(2.8599998950958256);
         Vfx.slamImpact(b.sw(), this.center.add(side));
         Vfx.slamImpact(b.sw(), this.center.subtract(side));

         for (int i = 0; i < 10; i++) {
            double a = (Math.PI * 2) * i / 10.0 + b.rng().nextDouble() * 0.3;
            Vec3 at = this.center.add(Math.cos(a) * 11.959999F * 0.92, 0.0, Math.sin(a) * 11.959999F * 0.92);
            at = new Vec3(at.x, b.groundY(at.x, at.z), at.z);
            b.plants()
               .sprout(
                  Blocks.MANGROVE_ROOTS.defaultBlockState(),
                  at,
                  2.34F,
                  (2.0F + b.rng().nextFloat()) * 2.6F,
                  (b.rng().nextFloat() - 0.5F) * 30.0F,
                  (b.rng().nextFloat() - 0.5F) * 30.0F,
                  b.rng().nextFloat() * 360.0F,
                  0,
                  4,
                  22,
                  8
               );
         }

         b.sound(ModSounds.IMPACT, 6.0F, 0.7F);
         b.heavy(6.0F, 0.7F);
         b.sound(ModSounds.EARTH_CRACK, 4.5F, 0.6F);
         b.shake(20, 0.85F);
         b.addLingering(new Shockwave(this.center, 11.959999F, 28.599998F, b.ticks(12.0F), 7.0F));
      }
   }
}
