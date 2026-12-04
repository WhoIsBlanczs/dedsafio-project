package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.RootedManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class DragAttack extends BossAttack {
   public static final double Z_BLOCKS = 22.5;
   public static final double X0_RIGHT = 11.0;
   public static final double X1_RIGHT = -2.0;
   public static final float T0 = 25.0F;
   public static final float T1 = 51.0F;
   public static final float TOTAL = 72.0F;
   public static final float HALF = 7.8F;
   public static final double REACH_ALONG = 9.6;
   public static final float DAMAGE = 15.0F;
   private final boolean reverse;
   private DangerZone zone;
   private Vec3 origin;
   private Vec3 dir;
   private double length;
   private final Set<UUID> hit = new HashSet<>();
   private final Map<UUID, ServerPlayer> dragged = new HashMap<>();
   private double lastSprout = -99.0;

   public DragAttack() {
      this(false);
   }

   public DragAttack(boolean reverse) {
      this.reverse = reverse;
   }

   @Override
   public String animation() {
      return this.reverse ? "drag_back" : "drag";
   }

   @Override
   public String tongueAnimation() {
      return "lengua_rugir";
   }

   @Override
   public float total() {
      return 72.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      double x0 = this.reverse ? -2.0 : 11.0;
      double x1 = this.reverse ? 11.0 : -2.0;
      this.origin = b.position().add(b.right().scale(x0)).add(b.forward().scale(22.5));
      this.dir = b.right().scale(Math.signum(x1 - x0)).normalize();
      this.length = Math.abs(x1 - x0);
      double y = b.groundY(this.origin.x, this.origin.z);
      this.origin = new Vec3(this.origin.x, y, this.origin.z);
      this.zone = this.show(
         b,
         new DangerShape.Strip(this.origin.x, this.origin.z, (float)this.dir.x, (float)this.dir.z, (float)this.length, 7.8F),
         y,
         25.0F,
         34.0F,
         1
      );
      b.sound(ModSounds.WARNING, 3.0F, 0.7F);
      b.sound(ModSounds.ARM_WHOOSH, 3.5F, 0.6F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 4.0F)) {
         b.sound(ModSounds.PLANT_GROW, 2.5F, 0.6F);
      }

      if (crossed(prev, now, 22.0F)) {
         b.sound(ModSounds.WARNING, 3.0F, 1.2F);
      }

      if (crossed(prev, now, 25.0F)) {
         Vec3 h = this.ground(b, now);
         Vfx.slamImpact(b.sw(), h);
         b.sound(ModSounds.IMPACT, 4.5F, 0.9F);
         b.heavy(4.5F, 0.9F);
         b.sound(ModSounds.EARTH_CRACK, 3.5F, 0.8F);
         b.shake(12, 0.5F);
      }

      if (now >= 25.0F && now <= 52.0F) {
         Vec3 h = this.ground(b, now);
         double along = h.subtract(this.origin).dot(this.dir);
         int t = (int)now;
         Vfx.drag(b.sw(), h, this.dir);
         Vfx.burst(b.sw(), Vfx.DIRT, h.add(this.dir.scale(-1.5)).add(0.0, 0.3, 0.0), 6, 1.4, 0.12);
         if (t % 5 == 0 && t != (int)prev) {
            Vfx.burst(b.sw(), Vfx.PODZOL, h.add(0.0, 0.5, 0.0), 10, 2.0, 0.25);
         }

         if (along - this.lastSprout >= 8.4 && along <= this.length) {
            this.lastSprout = along;
            Vfx.rootEruption(b.sw(), h);
            b.plants().sprout(Blocks.MANGROVE_ROOTS.defaultBlockState(), h, 2.86F, 5.72F, 0.0F, 0.0F, 0.0F, 0, 4, 20, 8);
            b.sound(ModSounds.ROOT_BURST, 2.5F, 0.8F + b.rng().nextFloat() * 0.4F);
         }

         Vec3 follow = h.add(this.dir.scale(-0.72));
         double followY = b.groundY(follow.x, follow.z);

         for (ServerPlayer p : this.dragged.values()) {
            if (p.isAlive() && !p.isRemoved() && p.level() == b.sw()) {
               p.teleportTo(follow.x, followY, follow.z);
               p.setDeltaMovement(Vec3.ZERO);
               p.needsSync = true;
               p.fallDistance = 0.0F;
               RootedManager.root(p, 4);
            }
         }

         if (t != (int)prev && t % 3 == 0) {
            b.sound(ModSounds.DRAG_SCRAPE, 3.5F, 0.7F + b.rng().nextFloat() * 0.3F);
         }

         if (t != (int)prev && t % 8 == 0) {
            b.shake(8, 0.3F);
         }

         for (ServerPlayer px : b.zones().playersIn(this.zone)) {
            if (!this.hit.contains(px.getUUID())) {
               double ap = px.position().subtract(this.origin).dot(this.dir);
               if (!(Math.abs(ap - along) > 9.6) && !(px.getY() - b.groundY(px.getX(), px.getZ()) > 1.4)) {
                  this.hit.add(px.getUUID());
                  this.dragged.put(px.getUUID(), px);
                  b.hurtPlayer(px, 15.0F);
                  RootedManager.root(px, 8);
                  Vec3 push = this.dir.scale(1.1);
                  px.setDeltaMovement(push.x, 0.55, push.z);
                  px.needsSync = true;
                  Vfx.burst(b.sw(), Vfx.DIRT, px.position().add(0.0, 0.5, 0.0), 24, 1.0, 0.3);
                  b.sound(ModSounds.IMPACT, 3.0F, 1.3F);
               }
            }
         }
      }

      if (crossed(prev, now, 51.0F)) {
         for (ServerPlayer pxx : this.dragged.values()) {
            RootedManager.release(pxx);
            if (pxx.isAlive() && !pxx.isRemoved()) {
               Vec3 release = this.dir.scale(0.85);
               pxx.setDeltaMovement(release.x, 0.5, release.z);
               pxx.needsSync = true;
            }
         }

         b.sound(ModSounds.ROOT_BURST, 3.0F, 0.6F);
         b.sound(ModSounds.STEP_HEAVY, 3.0F, 0.8F);
         b.shake(10, 0.35F);
         Vfx.slamImpact(b.sw(), this.ground(b, now));
      }
   }

   private Vec3 ground(QumaraEntity b, float now) {
      Vec3 h = b.handPos(this.animation(), now);
      if (h == null) {
         h = this.origin;
      }

      return new Vec3(h.x, b.groundY(h.x, h.z), h.z);
   }

   @Override
   public void end(QumaraEntity b) {
      for (ServerPlayer p : this.dragged.values()) {
         RootedManager.release(p);
      }

      this.dragged.clear();
      super.end(b);
   }

   @Override
   public BossAttack next(QumaraEntity b) {
      return b.fury() && !this.reverse && b.rng().nextFloat() < 0.75F ? new DragAttack(true) : null;
   }
}
