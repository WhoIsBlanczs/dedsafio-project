package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class DevourAttack extends BossAttack {
   public static final float SUCK0 = 20.0F;
   public static final float CHOMP = 62.0F;
   public static final float TOTAL = 80.0F;
   public static final float R_IN = 2.6F;
   public static final float R_OUT = 22.099998F;
   public static final float HALF_ANGLE = 55.0F;
   public static final double PULL_RANGE = 38.999998569488525;
   private DangerZone zone;
   private Vec3 mouth;

   @Override
   public String animation() {
      return "devour";
   }

   @Override
   public String tongueAnimation() {
      return "lengua_devorar";
   }

   @Override
   public float total() {
      return 80.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      Vec3 f = b.forward();
      double a = Math.atan2(f.z, f.x);
      double half = Math.toRadians(55.0);
      double y = b.groundY(b.getX(), b.getZ());
      this.zone = this.show(
         b, new DangerShape.Arc(b.getX(), b.getZ(), 2.6F, 22.099998F, (float)(a - half), (float)(2.0 * half)), y, 62.0F, 10.0F, 9
      );
      this.mouth = b.position().add(f.scale(4.16F)).add(0.0, 13.243749514222145, 0.0);
      b.sound(ModSounds.WARNING, 3.0F, 0.6F);
      b.sound(ModSounds.SPAWN_RUMBLE, 4.0F, 0.7F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (now >= 20.0F && now < 62.0F) {
         double progress = (now - 20.0F) / 42.0F;
         double strength = 0.1 + 0.08 * progress;

         for (ServerPlayer p : b.players()) {
            Vec3 d = this.mouth.subtract(p.position()).multiply(1.0, 0.0, 1.0);
            double dist = d.length();
            if (!(dist > 38.999998569488525) && !(dist < 1.2)) {
               Vec3 v = d.normalize().scale(strength);
               Vec3 cur = p.getDeltaMovement();
               double hx = cur.x + v.x;
               double hz = cur.z + v.z;
               double sp = Math.hypot(hx, hz);
               if (sp > 0.55) {
                  hx *= 0.55 / sp;
                  hz *= 0.55 / sp;
               }

               p.setDeltaMovement(hx, cur.y, hz);
               p.needsSync = true;
            }
         }

         if ((int)now % 2 == 0) {
            for (int ring = 0; ring < 3; ring++) {
               double r = 22.099998F * (1.0 - (progress * 3.0 + ring / 3.0) % 1.0) + 0.8;
               Vec3 f = b.forward();
               double a0 = Math.atan2(f.z, f.x);

               for (int k = -4; k <= 4; k++) {
                  double a = a0 + Math.toRadians(55.0) * k / 4.0;
                  double x = b.getX() + Math.cos(a) * r;
                  double z = b.getZ() + Math.sin(a) * r;
                  b.sw().sendParticles(Vfx.GREEN_DUST, x, b.groundY(x, z) + 0.4 + (1.0 - r / 22.099998F) * 3.0, z, 1, 0.05, 0.05, 0.05, 0.0);
               }
            }

            b.sw().sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, this.mouth.x, this.mouth.y, this.mouth.z, 4, 0.8, 0.8, 0.8, 0.0);
         }

         if (crossed(prev, now, 40.0F)) {
            b.sound(ModSounds.SPAWN_RUMBLE, 4.0F, 0.9F);
         }

         if (crossed(prev, now, 56.0F)) {
            b.sound(ModSounds.WARNING, 3.0F, 1.3F);
         }
      }

      if (crossed(prev, now, 62.0F)) {
         for (ServerPlayer px : b.zones().playersIn(this.zone)) {
            b.hurtPlayer(px, 22.0F);
            if (px.position().distanceTo(b.position()) < 8.32F) {
               b.hurtPlayer(px, 10.0F);
            }

            Vec3 f = b.forward();
            px.setDeltaMovement(f.x * 1.5, 0.7, f.z * 1.5);
            px.needsSync = true;
         }

         Vfx.burst(b.sw(), Vfx.GREEN_DUST, this.mouth, 50, 2.2, 0.05);
         Vfx.burst(b.sw(), Vfx.LEAVES, this.mouth, 40, 2.5, 0.2);
         b.sw().sendParticles(ParticleTypes.CRIT, this.mouth.x, this.mouth.y - 0.5, this.mouth.z, 30, 1.6, 0.6, 1.6, 0.3);
         b.sound(ModSounds.IMPACT, 6.0F, 1.0F);
         b.heavy(6.0F, 1.0F);
         b.sound(ModSounds.FURY, 4.0F, 1.2F);
         b.shake(16, 0.7F);
      }
   }
}
