package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.RootedManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import dev.qumara.world.PlantManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display.BlockDisplay;

public class VineAttack extends BossAttack {
   public static final float IMPACT = 30.0F;
   public static final float LOCK = 18.0F;
   public static final float LAUNCH = 22.0F;
   public static final float RETRACT_END = 46.0F;
   public static final float TOTAL = 52.0F;
   public static final float RADIUS = 4.4F;
   private static final int PIECES = 12;
   private int left;
   private LivingEntity target;
   private DangerZone zone;
   private Vec3 center;
   private Vec3 origin;
   private final List<BlockDisplay> pieces = new ArrayList<>();

   public VineAttack() {
      this(-1);
   }

   private VineAttack(int left) {
      this.left = left;
   }

   @Override
   public String animation() {
      return "vine_cast";
   }

   @Override
   public float total() {
      return 52.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity t) {
      List<ServerPlayer> ps = b.players();
      if (this.left < 0) {
         this.left = 1 + Math.min(ps.size() / 8, 4) + (b.fury() ? 1 : 0);
         this.target = t;
      } else {
         this.target = ps.isEmpty() ? t : (LivingEntity)ps.get(b.rng().nextInt(ps.size()));
      }

      Vec3 p = this.target == null ? b.position().add(b.forward().scale(8.0)) : this.target.position();
      this.center = new Vec3(p.x, b.groundY(p.x, p.z), p.z);
      this.zone = this.show(b, new DangerShape.Circle(this.center.x, this.center.z, 4.4F), this.center.y, 30.0F, 10.0F, 5);
      this.origin = b.position()
         .add(b.forward().scale(-3.6399998664855953))
         .add(b.right().scale(-1.3F))
         .add(0.0, 23.96874912083149, 0.0);
      b.sound(ModSounds.WARNING, 2.0F, 0.9F);
      b.sound(ModSounds.VINE_WHIP, 2.5F, 0.6F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (now < 18.0F && this.target != null && this.target.isAlive() && (int)now % 3 == 0) {
         Vec3 goal = new Vec3(this.target.getX(), this.center.y, this.target.getZ());
         Vec3 d = goal.subtract(this.center);
         double step = Math.min(d.length(), 2.6);
         if (d.length() > 0.001) {
            this.center = this.center.add(d.normalize().scale(step));
         }

         this.center = new Vec3(this.center.x, b.groundY(this.center.x, this.center.z), this.center.z);
         this.zone = b.zones().update(this.zone, new DangerShape.Circle(this.center.x, this.center.z, 4.4F), this.center.y);
         this.zs.clear();
         this.zs.add(this.zone);
      }

      if (crossed(prev, now, 22.0F)) {
         for (int i = 0; i < 12; i++) {
            BlockDisplay e = b.plants()
               .createFloating(i % 3 == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.CAVE_VINES_PLANT.defaultBlockState(), this.origin, 1.0F - i * 0.035F);
            if (e != null) {
               this.pieces.add(e);
            }
         }

         b.sound(ModSounds.VINE_WHIP, 3.5F, 0.9F);
      }

      if (now >= 22.0F && now <= 46.0F && !this.pieces.isEmpty()) {
         float p = now <= 30.0F ? (now - 22.0F) / 8.0F : (now <= 34.0F ? 1.0F : 1.0F - (now - 30.0F - 4.0F) / 12.0F);
         this.moveVine(b, Mth.clamp(p, 0.0F, 1.0F), now);
      }

      if (crossed(prev, now, 30.0F)) {
         Vfx.rootEruption(b.sw(), this.center);
         Vfx.burst(b.sw(), Vfx.GREEN_DUST, this.center.add(0.0, 0.8, 0.0), 40, 1.8, 0.05);

         for (ServerPlayer p : b.zones().playersIn(this.zone)) {
            b.hurtPlayer(p, 10.0F);
            RootedManager.root(p, 40);
         }

         b.sound(ModSounds.IMPACT, 3.0F, 1.5F);
         b.heavy(3.0F, 1.5F);
         b.shake(6, 0.2F);
      }
   }

   private void moveVine(QumaraEntity b, float p, float clock) {
      Vec3 end = this.center.add(0.0, 0.4, 0.0);
      Vec3 mid = this.origin.add(end).scale(0.5).add(0.0, 8.32F, 0.0);

      for (int i = 0; i < this.pieces.size(); i++) {
         float u = Math.max(0.0F, p - i * 0.065F);
         Vec3 a = this.origin.lerp(mid, u);
         Vec3 c = mid.lerp(end, u);
         Vec3 pos = a.lerp(c, u);
         double wob = Math.sin(clock * 0.9 + i * 0.8) * 0.5 * (1.0 - Math.abs(u - 0.5) * 1.6);
         pos = pos.add(b.right().scale(wob)).add(0.0, Math.cos(clock * 0.7 + i) * 0.15, 0.0);
         PlantManager.moveFloating(this.pieces.get(i), pos, 1.0F - i * 0.035F, 2);
         if (i == 0 && p > 0.02) {
            Vfx.vineTrail(b.sw(), pos);
         }
      }
   }

   @Override
   public void end(QumaraEntity b) {
      for (BlockDisplay e : this.pieces) {
         b.plants().discardFloating(e);
      }

      this.pieces.clear();
      super.end(b);
   }

   @Override
   public BossAttack next(QumaraEntity b) {
      return this.left > 1 ? new VineAttack(this.left - 1) : null;
   }
}
