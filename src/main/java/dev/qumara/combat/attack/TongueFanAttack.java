package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class TongueFanAttack extends BossAttack {
   public static final float[] HIT = new float[]{30.0F, 54.0F, 78.0F};
   public static final float[] SHOW = new float[]{0.0F, 30.0F, 54.0F};
   public static final double[] YAW_RIGHT_DEG = new double[]{22.0, -22.0, 0.0};
   public static final float TOTAL = 100.0F;
   private final DangerZone[] zones = new DangerZone[3];
   private final Vec3[] dirs = new Vec3[3];
   private final List<ServerPlayer> pulled = new ArrayList<>();
   private float pullUntil = -1.0F;
   private Vec3 pullDir;

   @Override
   public String animation() {
      return "idle";
   }

   @Override
   public String tongueAnimation() {
      return "lengua_abanico";
   }

   @Override
   public float total() {
      return 100.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      this.show(b, 0);
   }

   private void show(QumaraEntity b, int i) {
      Vec3 dir = aim(b, YAW_RIGHT_DEG[i]);
      this.dirs[i] = dir;
      Vec3 o = b.position().add(dir.scale(4.68F));
      double y = b.groundY(o.x, o.z);
      this.zones[i] = this.show(
         b, new DangerShape.Strip(o.x, o.z, (float)dir.x, (float)dir.z, 18.199999F, 2.86F), y, HIT[i] - SHOW[i], 12.0F, 2
      );
      b.sound(ModSounds.WARNING, 2.5F, 0.9F + 0.15F * i);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      for (int i = 1; i < 3; i++) {
         if (crossed(prev, now, SHOW[i])) {
            this.show(b, i);
         }
      }

      for (int ix = 0; ix < 3; ix++) {
         if (crossed(prev, now, HIT[ix] - 4.0F)) {
            b.sound(ModSounds.TONGUE_LASH, 3.5F, 0.9F + 0.1F * ix);
            b.sound(ModSounds.TONGUE_EXTEND, 3.0F, 0.95F + 0.08F * ix);
         }

         if (crossed(prev, now, HIT[ix] + 14.0F)) {
            b.sound(ModSounds.TONGUE_RETRACT, 2.5F, 0.9F + 0.1F * ix);
         }

         if (crossed(prev, now, HIT[ix])) {
            Vec3 mouth = b.position().add(this.dirs[ix].scale(3.3799999F)).add(0.0, 13.243749514222145, 0.0);
            Vec3 tip = b.position().add(this.dirs[ix].scale(22.88F)).add(0.0, 0.8, 0.0);
            Vfx.tongueTrail(b.sw(), mouth, tip);

            for (ServerPlayer p : b.zones().playersIn(this.zones[ix])) {
               b.hurtPlayer(p, 9.0F);
               if (!this.pulled.contains(p)) {
                  this.pulled.add(p);
               }

               this.pullUntil = now + 8.0F;
            }

            b.sound(ModSounds.IMPACT, 2.5F, 1.5F);
            b.heavy(2.5F, 1.5F);
            b.shake(5, 0.2F);
         }
      }

      if (now < this.pullUntil) {
         Vec3 anchor = b.position().add(b.forward().scale(7.7999997F));

         for (ServerPlayer p : this.pulled) {
            Vec3 d = anchor.subtract(p.position()).multiply(1.0, 0.0, 1.0);
            if (!(d.length() < 1.0)) {
               Vec3 v = d.normalize().scale(0.75);
               p.setDeltaMovement(v.x, Math.max(p.getDeltaMovement().y, 0.05), v.z);
               p.needsSync = true;
            }
         }
      } else if (!this.pulled.isEmpty()) {
         this.pulled.clear();
      }
   }
}
