package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class PrimitivePoisonEffect extends MobEffect {
   public PrimitivePoisonEffect() {
      super(MobEffectCategory.HARMFUL, 10768851);
   }

   public boolean shouldApplyEffectTickThisTick(int time, int amplifier) {
      return time % Math.max(5, 20 >> Math.min(amplifier, 2)) == 0;
   }

   public boolean applyEffectTick(LivingEntity entity, int amplifier) {
      net.minecraft.world.level.Level level = entity.level();
      if (entity.getHealth() > 1.0F) {
         P.hurtServer(entity, level, entity.damageSources().magic(), Math.min(2.0F, entity.getHealth() - 1.0F));
      }

      ar.hombrosafio.compat.P.sendParticles(level, 
         ar.hombrosafio.compat.P.polvo(11292637, 0.65F),
         entity.getX(),
         entity.getY() + entity.getBbHeight() * 0.55,
         entity.getZ(),
         4,
         entity.getBbWidth() * 0.35,
         entity.getBbHeight() * 0.25,
         entity.getBbWidth() * 0.35,
         0.025
      );
      return true;
   }
}
