package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.entity.QumaraEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class BossAttack {
   protected final List<DangerZone> zs = new ArrayList<>();

   public abstract String animation();

   public String tongueAnimation() {
      return null;
   }

   public abstract float total();

   public abstract void start(QumaraEntity var1, LivingEntity var2);

   public abstract void tick(QumaraEntity var1, float var2, float var3);

   public BossAttack next(QumaraEntity boss) {
      return null;
   }

   public void end(QumaraEntity boss) {
      for (DangerZone z : this.zs) {
         boss.zones().remove(z);
      }

      this.zs.clear();
   }

   protected DangerZone show(QumaraEntity b, DangerShape shape, double y, float clockImpact, float clockLinger, int style) {
      DangerZone z = b.zones().show(shape, y, b.ticks(clockImpact), b.ticks(clockLinger), style);
      this.zs.add(z);
      return z;
   }

   protected static Vec3 aim(QumaraEntity b, double degRight) {
      double a = Math.toRadians(degRight);
      return b.forward().scale(Math.cos(a)).add(b.right().scale(Math.sin(a)));
   }

   protected static boolean crossed(float prev, float now, float t) {
      return prev < t && now >= t;
   }
}
