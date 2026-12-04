package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.Shockwave;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public class RoarAttack extends BossAttack {
   public static final float IMPACT = 44.0F;
   public static final float TOTAL = 80.0F;
   public static final float RADIUS = 109.199994F;

   @Override
   public String animation() {
      return "taunt";
   }

   @Override
   public float total() {
      return 80.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      double y = b.groundY(b.getX(), b.getZ());
      this.show(b, new DangerShape.Circle(b.getX(), b.getZ(), 109.199994F), y, 44.0F, 16.0F, 6);
      b.sound(ModSounds.ARM_MOVE, 4.0F, 0.5F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (crossed(prev, now, 18.0F)) {
         b.sound(ModSounds.IMPACT, 4.0F, 1.4F);
         b.heavy(4.0F, 1.4F);
         b.shake(6, 0.25F);
      }

      if (crossed(prev, now, 32.0F)) {
         b.sound(ModSounds.IMPACT, 4.0F, 1.2F);
         b.heavy(4.0F, 1.2F);
         b.shake(6, 0.3F);
      }

      if (crossed(prev, now, 38.0F)) {
         b.sound(ModSounds.WARNING, 3.0F, 1.2F);
      }

      if (now > 40.0F && now < 44.0F && (int)now % 2 == 0) {
         Vfx.ring(b.sw(), Vfx.PURPLE_DUST, b.position(), 2.5 + (now - 40.0F), 18, 0.4, 0.0);
      }

      if (crossed(prev, now, 44.0F)) {
         b.sound(ModSounds.FURY, 8.0F, 0.95F);
         b.sound(ModSounds.IMPACT, 5.0F, 0.6F);
         b.heavy(5.0F, 0.6F);
         b.shake(30, 0.9F);
         Vfx.slamImpact(b.sw(), b.position().add(b.forward().scale(31.2F)));
         Vfx.ring(b.sw(), Vfx.BROWN_DUST, b.position().add(0.0, 0.2, 0.0), 3.0, 40, 0.2, 0.0);
         b.addLingering(
            new Shockwave(b.position(), 15.6F, 109.199994F, b.ticks(16.0F), 9.0F, p -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1)))
         );
      }
   }
}
