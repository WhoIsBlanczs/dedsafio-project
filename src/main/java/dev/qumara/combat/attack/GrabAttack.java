package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.RootedManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class GrabAttack extends BossAttack {
   public static final float SQUEEZE = 20.0F;
   public static final float THROW = 36.0F;
   public static final float TOTAL = 48.0F;
   public static final double FORWARD = 9.09999966621399;
   public static final double SIDE = 1.8459999322891234;
   public static final float RADIUS = 7.7999997F;
   private final LivingEntity victim;
   private char side = 'r';
   private Vec3 center;
   private DangerZone zone;

   public GrabAttack(LivingEntity victim) {
      this.victim = victim;
   }

   @Override
   public String animation() {
      return "grab_" + this.side;
   }

   @Override
   public float total() {
      return 48.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      Vec3 d = this.victim.position().subtract(b.position());
      this.side = (char)(d.dot(b.right()) >= 0.0 ? 114 : 108);
      this.center = b.position()
         .add(b.forward().scale(9.09999966621399))
         .add(b.right().scale(this.side == 'r' ? 1.8459999322891234 : -1.8459999322891234));
      double y = b.groundY(this.center.x, this.center.z);
      this.center = new Vec3(this.center.x, y, this.center.z);
      this.zone = this.show(b, new DangerShape.Circle(this.center.x, this.center.z, 7.7999997F), y, 20.0F, 18.0F, 9);
      b.sound(ModSounds.ARM_MOVE, 3.0F, 0.9F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 20.0F)) {
         for (ServerPlayer p : b.zones().playersIn(this.zone)) {
            b.hurtPlayer(p, 12.0F);
            RootedManager.root(p, b.ticks(16.0F));
         }

         Vfx.burst(b.sw(), Vfx.GREEN_DUST, this.center.add(0.0, 1.2, 0.0), 30, 1.2, 0.02);
         Vfx.burst(b.sw(), Vfx.ROOT, this.center.add(0.0, 1.5, 0.0), 20, 1.0, 0.1);
         b.sound(ModSounds.IMPACT, 3.0F, 1.3F);
         b.heavy(3.0F, 1.3F);
         b.shake(8, 0.3F);
      }

      if (crossed(prev, now, 36.0F)) {
         for (ServerPlayer p : b.zones().playersIn(this.zone)) {
            RootedManager.release(p);
            Vec3 v = b.forward().scale(1.1);
            p.setDeltaMovement(v.x, 0.75, v.z);
            p.needsSync = true;
         }

         b.sound(ModSounds.TONGUE_LASH, 3.0F, 0.7F);
      }
   }
}
