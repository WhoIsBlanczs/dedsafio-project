package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.ToxicCloud;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class PoisonCloudAttack extends BossAttack {
   public static final float BURST = 24.0F;
   public static final float TOTAL = 64.0F;
   public static final double R = 16.899999380111694;

   @Override
   public String animation() {
      return "poison_cloud";
   }

   @Override
   public float total() {
      return 64.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      Vec3 c = b.position();
      this.show(b, new DangerShape.Circle(c.x, c.z, 16.9F), b.groundY(c.x, c.z), 24.0F, 40.0F, 6);
      b.sound(ModSounds.WARNING, 3.5F, 0.6F);
      b.sound(ModSounds.SPAWN_RUMBLE, 4.0F, 0.9F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (now > 4.0F && now < 24.0F && (int)now % 3 == 0) {
         Vfx.burst(b.sw(), Vfx.POISON_DUST, b.position().add(0.0, 7.946249708533287, 0.0), 8, 3.0, 0.02);
      }

      if (crossed(prev, now, 24.0F)) {
         Vec3 c = b.position();
         b.addLingering(
            new ToxicCloud(
               new Vec3(c.x, b.groundY(c.x, c.z), c.z),
               7.7999997F,
               16.899999380111694,
               b.ticks(40.0F),
               b.ticks(110.0F)
            )
         );
         Vfx.poisonBurst(b.sw(), c, 5.0);
         b.sound(ModSounds.FURY, 5.0F, 1.3F);
         b.sound(ModSounds.GARDEN_BLOOM, 4.0F, 0.5F);
         b.shake(20, 0.5F);
      }
   }
}
