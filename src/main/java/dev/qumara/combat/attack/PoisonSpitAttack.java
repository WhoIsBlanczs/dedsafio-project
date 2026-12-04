package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.PoisonPool;
import dev.qumara.combat.VenomManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class PoisonSpitAttack extends BossAttack {
   public static final float[] SPIT = new float[]{20.0F, 26.0F, 32.0F, 38.0F, 44.0F};
   public static final float FLIGHT = 18.0F;
   public static final float TOTAL = 70.0F;
   public static final float RADIUS = 3.8999999F;
   private final List<PoisonSpitAttack.Glob> globs = new ArrayList<>();
   private LivingEntity target;
   private int count;

   @Override
   public String animation() {
      return "poison_spit";
   }

   @Override
   public String tongueAnimation() {
      return "lengua_veneno";
   }

   @Override
   public float total() {
      return 70.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      this.target = target;
      this.count = Math.min(SPIT.length, 3 + b.phase());
      b.sound(ModSounds.WARNING, 3.0F, 0.7F);
      b.sound(ModSounds.GARDEN_BLOOM, 3.0F, 0.5F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      for (int i = 0; i < this.count; i++) {
         if (crossed(prev, now, SPIT[i])) {
            this.launch(b, i, SPIT[i]);
         }
      }

      for (int ix = this.globs.size() - 1; ix >= 0; ix--) {
         PoisonSpitAttack.Glob g = this.globs.get(ix);
         if (now >= g.launch && now < g.impact) {
            double u = (now - g.launch) / (g.impact - g.launch);
            Vec3 p = g.from.lerp(g.at, u).add(0.0, 4.0 * u * (1.0 - u) * (g.from.distanceTo(g.at) * 0.4 + 2.0), 0.0);
            Vfx.glob(b.sw(), p);
         }

         if (crossed(prev, now, g.impact)) {
            this.impact(b, g);
            this.globs.remove(ix);
         }
      }
   }

   private void launch(QumaraEntity b, int i, float at) {
      Vec3 base = this.target != null && this.target.isAlive()
         ? this.target.position().add(this.target.getDeltaMovement().multiply(b.ticks(18.0F) * 0.6, 0.0, b.ticks(18.0F) * 0.6))
         : b.position().add(b.forward().scale(25.999999046325684));
      Vec3 dir = base.subtract(b.position()).multiply(1.0, 0.0, 1.0);
      dir = dir.lengthSqr() < 0.001 ? b.forward() : dir.normalize();
      Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
      double spread = (i - (this.count - 1) / 2.0) * 4.5;
      Vec3 p = base.add(side.scale(spread)).add(dir.scale(i % 2 == 0 ? 0.0 : 3.0));
      double y = b.groundY(p.x, p.z);
      Vec3 from = b.position().add(b.forward().scale(5.0)).add(0.0, 14.743749514222145, 0.0);
      DangerZone z = this.show(b, new DangerShape.Circle(p.x, p.z, 3.8999999F), y, 18.0F, 6.0F, 3);
      this.globs.add(new PoisonSpitAttack.Glob(z, from, new Vec3(p.x, y, p.z), at, at + 18.0F));
      b.sound(ModSounds.VINE_WHIP, 2.5F, 0.6F + 0.1F * i);
      Vfx.burst(b.sw(), Vfx.POISON_DUST, from, 12, 0.8, 0.1);
   }

   private void impact(QumaraEntity b, PoisonSpitAttack.Glob g) {
      for (ServerPlayer p : b.zones().playersIn(g.zone)) {
         b.hurtPlayer(p, 10.0F);
         VenomManager.apply(b, p, 100 + 20 * b.phase(), 1);
         p.setDeltaMovement(0.0, 0.4, 0.0);
         p.needsSync = true;
      }

      Vfx.poisonBurst(b.sw(), g.at, 3.8999999F);
      b.addLingering(new PoisonPool(g.at, 3.8999999F, 140));
      b.sound(ModSounds.ROOTS_GROW, 2.5F, 1.6F);
   }

   private record Glob(DangerZone zone, Vec3 from, Vec3 at, float launch, float impact) {
   }
}
