package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.Lingering;
import dev.qumara.combat.PoisonPool;
import dev.qumara.combat.RootedManager;
import dev.qumara.combat.Shockwave;
import dev.qumara.combat.VenomManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class GripAttack extends BossAttack {
   public static final float CATCH = 23.0F;
   public static final float THROW = 56.0F;
   public static final float TOTAL = 78.0F;
   public static final float[] SHAKE = new float[]{40.0F, 44.0F, 48.0F};
   public static final float SLAM1 = 41.0F;
   public static final float SLAM2 = 57.0F;
   public static final float TOSS = 67.0F;
   public static final double FORWARD_BLOCKS = 9.0;
   public static final float RADIUS = 17.16F;
   private final boolean slam;
   private final List<ServerPlayer> held = new ArrayList<>();
   private DangerZone zone;
   private Vec3 center;

   public GripAttack(boolean slam) {
      this.slam = slam;
   }

   @Override
   public String animation() {
      return this.slam ? "grip_slam" : "grip_throw";
   }

   @Override
   public float total() {
      return 78.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      this.center = b.position().add(b.forward().scale(9.0));
      double y = b.groundY(this.center.x, this.center.z);
      this.center = new Vec3(this.center.x, y, this.center.z);
      this.zone = this.show(b, new DangerShape.Circle(this.center.x, this.center.z, 17.16F), y, 23.0F, 14.0F, 9);
      b.sound(ModSounds.ARM_MOVE, 3.5F, 0.6F);
      b.sound(ModSounds.WARNING, 3.0F, 0.7F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 19.0F)) {
         b.sound(ModSounds.WARNING, 3.0F, 1.2F);
      }

      if (crossed(prev, now, 23.0F)) {
         List<ServerPlayer> in = new ArrayList<>(b.zones().playersIn(this.zone));
         in.sort(Comparator.comparingDouble(px -> px.distanceToSqr(this.center)));

         for (int i = 0; i < Math.min(in.size(), 1 + b.phase()); i++) {
            ServerPlayer p = in.get(i);
            this.held.add(p);
            b.hurtPlayer(p, 8.0F);
            RootedManager.root(p, b.ticks((this.slam ? 67.0F : 56.0F) - 23.0F) + 20);
         }

         Vfx.burst(b.sw(), Vfx.GREEN_DUST, this.center.add(0.0, 1.2, 0.0), 30, 1.6, 0.03);
         b.sound(ModSounds.IMPACT, 4.0F, 1.2F);
         b.heavy(4.0F, 1.2F);
         b.shake(10, 0.4F);
      }

      float carryEnd = this.slam ? 67.0F : 56.0F;
      if (now > 23.0F && now < carryEnd) {
         this.carry(b, now);
      }

      if (!this.slam) {
         for (float t : SHAKE) {
            if (crossed(prev, now, t)) {
               this.squeeze(b);
            }
         }

         if (crossed(prev, now, 56.0F)) {
            this.release(b, b.forward().scale(2.0), 0.9);
         }
      } else {
         if (crossed(prev, now, 41.0F) || crossed(prev, now, 57.0F)) {
            this.smash(b, now);
         }

         if (crossed(prev, now, 67.0F)) {
            this.release(b, b.right().scale(1.8), 0.8);
         }
      }
   }

   private void carry(QumaraEntity b, float now) {
      Vec3 h = b.handPos(this.animation(), now);
      if (h != null) {
         for (ServerPlayer p : this.held) {
            if (p.isAlive()) {
               p.teleportTo(h.x, h.y - 1.6, h.z);
               p.setDeltaMovement(Vec3.ZERO);
               p.needsSync = true;
               p.fallDistance = 0.0F;
            }
         }

         if ((int)now % 3 == 0) {
            Vfx.burst(b.sw(), Vfx.GREEN_DUST, h, 3, 0.8, 0.0);
         }
      }
   }

   private void squeeze(QumaraEntity b) {
      for (ServerPlayer p : this.held) {
         if (p.isAlive()) {
            b.hurtPlayer(p, 5.0F);
            VenomManager.apply(b, p, 80, 1);
         }
      }

      b.sound(ModSounds.IMPACT, 2.5F, 1.5F);
      b.heavy(2.5F, 1.5F);
      b.shake(6, 0.25F);
   }

   private void smash(QumaraEntity b, float now) {
      Vec3 h = b.handPos(this.animation(), now);
      Vec3 at = h == null ? this.center : new Vec3(h.x, b.groundY(h.x, h.z), h.z);

      for (ServerPlayer p : this.held) {
         if (p.isAlive()) {
            p.teleportTo(at.x, at.y + 0.1, at.z);
            b.hurtPlayer(p, 20.0F);
            VenomManager.apply(b, p, 100, 1);
         }
      }

      Vfx.slamImpact(b.sw(), at);
      b.sound(ModSounds.IMPACT, 5.0F, 0.8F);
      b.heavy(5.0F, 0.8F);
      b.sound(ModSounds.EARTH_CRACK, 4.0F, 0.8F);
      b.shake(16, 0.7F);
      b.addLingering(new Shockwave(at, 2.0, 31.2F, b.ticks(10.0F), 7.0F));
   }

   private void release(QumaraEntity b, Vec3 dir, double up) {
      for (ServerPlayer p : this.held) {
         RootedManager.release(p);
         if (p.isAlive()) {
            p.setDeltaMovement(dir.x, up, dir.z);
            p.needsSync = true;
            b.addLingering(new GripAttack.ThrowImpact(p));
         }
      }

      this.held.clear();
      b.sound(ModSounds.TONGUE_LASH, 4.0F, 0.6F);
      b.shake(8, 0.3F);
   }

   @Override
   public void end(QumaraEntity b) {
      for (ServerPlayer p : this.held) {
         RootedManager.release(p);
      }

      this.held.clear();
      super.end(b);
   }

   private static final class ThrowImpact implements Lingering {
      private final ServerPlayer p;
      private int t = 0;

      ThrowImpact(ServerPlayer p) {
         this.p = p;
      }

      @Override
      public boolean tick(QumaraEntity b) {
         this.t++;
         if (this.p.isAlive() && !this.p.isRemoved() && this.t <= 100) {
            if (this.t % 2 == 0) {
               Vfx.burst(b.sw(), Vfx.GREEN_DUST, this.p.position().add(0.0, 1.0, 0.0), 3, 0.4, 0.0);
            }

            if (this.t < 4 || !this.p.onGround() && !this.p.horizontalCollision) {
               return false;
            } else {
               b.hurtPlayer(this.p, 16.0F);
               VenomManager.apply(b, this.p, 100, 1);
               Vfx.poisonBurst(b.sw(), this.p.position(), 3.0);
               b.sound(ModSounds.IMPACT, 3.0F, 1.0F);
               b.heavy(3.0F, 1.0F);
               b.addLingering(new PoisonPool(new Vec3(this.p.getX(), this.p.getY(), this.p.getZ()), 9.6, 120));
               return true;
            }
         } else {
            return true;
         }
      }
   }
}
