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

public class TongueAttack extends BossAttack {
   public static final float IMPACT = 25.0F;
   public static final float PULL_END = 38.0F;
   public static final float TOTAL = 64.0F;
   public static final double START = 4.68F;
   public static final double LENGTH = 18.19999933242798;
   public static final double HALF_WIDTH = 2.8599998950958256;
   public static final double MOUTH_FWD = 3.3799999F;
   private DangerZone zone;
   private Vec3 dir;
   private final List<ServerPlayer> pulled = new ArrayList<>();

   @Override
   public String animation() {
      return "idle";
   }

   @Override
   public String tongueAnimation() {
      return "lengua_atacar";
   }

   @Override
   public float total() {
      return 64.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      this.dir = b.forward();
      Vec3 o = b.position().add(this.dir.scale(4.68F));
      double y = b.groundY(o.x, o.z);
      this.zone = this.show(
         b, new DangerShape.Strip(o.x, o.z, (float)this.dir.x, (float)this.dir.z, 18.199999F, 2.86F), y, 25.0F, 14.0F, 2
      );
      b.sound(ModSounds.WARNING, 2.0F, 0.9F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 14.0F)) {
         b.sound(ModSounds.ARM_MOVE, 2.0F, 1.2F);
      }

      if (crossed(prev, now, 22.0F)) {
         b.sound(ModSounds.TONGUE_LASH, 3.5F, 1.0F);
         b.sound(ModSounds.TONGUE_EXTEND, 3.5F, 0.95F + b.rng().nextFloat() * 0.1F);
      }

      if (crossed(prev, now, 38.0F)) {
         b.sound(ModSounds.TONGUE_RETRACT, 3.0F, 0.9F + b.rng().nextFloat() * 0.2F);
      }

      if (crossed(prev, now, 8.0F) || crossed(prev, now, 16.0F)) {
         b.sound(ModSounds.TONGUE_FLICK, 2.0F, 0.8F + b.rng().nextFloat() * 0.3F);
      }

      if (crossed(prev, now, 25.0F)) {
         Vec3 mouth = b.position().add(this.dir.scale(3.3799999F)).add(0.0, 13.243749514222145, 0.0);
         Vec3 tip = b.position().add(this.dir.scale(22.88F)).add(0.0, 0.8, 0.0);
         Vfx.tongueTrail(b.sw(), mouth, tip);

         for (ServerPlayer p : b.zones().playersIn(this.zone)) {
            b.hurtPlayer(p, 8.0F);
            this.pulled.add(p);
         }

         if (!this.pulled.isEmpty()) {
            b.sound(ModSounds.IMPACT, 2.5F, 1.4F);
         }

         b.heavy(2.5F, 1.4F);
      }

      if (now > 25.0F && now <= 38.0F) {
         Vec3 anchor = b.position().add(this.dir.scale(6.7599998F));

         for (ServerPlayer p : this.pulled) {
            Vec3 d = anchor.subtract(p.position()).multiply(1.0, 0.0, 1.0);
            if (!(d.length() < 0.9)) {
               Vec3 v = d.normalize().scale(1.0);
               p.setDeltaMovement(v.x, Math.max(p.getDeltaMovement().y, 0.08), v.z);
               p.needsSync = true;
            }
         }
      }
   }

   @Override
   public BossAttack next(QumaraEntity b) {
      if (this.pulled.isEmpty()) {
         return null;
      } else {
         boolean any = false;

         for (ServerPlayer p : this.pulled) {
            if (p.isAlive() && p.position().distanceTo(b.position()) < 16.899999380111694) {
               any = true;
            }
         }

         return any ? new GrabAttack((LivingEntity)this.pulled.get(0)) : null;
      }
   }
}
