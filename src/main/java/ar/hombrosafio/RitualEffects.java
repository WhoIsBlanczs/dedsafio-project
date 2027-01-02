package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

public final class RitualEffects {
   private RitualEffects() {
   }

   public static void frame(ServerLevel level, BlockPos fire, BlockPos landing, int t) {
      if (t % 4 == 0) {
         double bx = fire.getX() + 0.5;
         double by = fire.getY();
         double bz = fire.getZ() + 0.5;
         if (t >= 88 && t < 310) {
            double ang = t * 0.21;
            double r = 3.2 + t % 12 * 0.14;
            level.sendParticles(
               ParticleTypes.END_ROD, bx + Math.cos(ang) * r, by + 1.4 + Math.sin(t * 0.15) * 1.1, bz + Math.sin(ang) * r, 1, 0.05, 0.05, 0.05, 0.015
            );
         }

         if (t >= 220 && t < 308) {
            double p = RitualTimeline.smooth((t - 220) / 88.0);
            double sy = by + 16.5 - 16.0 * p;
            double sz = bz + 9.0 * p;
            level.sendParticles(ParticleTypes.GLOW, bx, sy + 1.0, sz, 2, 0.45, 0.45, 0.45, 0.01);
            if (t % 8 == 0) {
               level.sendParticles(ParticleTypes.END_ROD, bx, sy + 0.8, sz, 1, 0.35, 0.35, 0.35, 0.02);
            }
         }
      }
   }

   public static void finish(ServerLevel level, BlockPos pos) {
      level.sendParticles(
         P.create(ParticleTypes.FLASH, -6291482), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0
      );
      level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 90, 0.6, 1.0, 0.6, 0.12);
      ring(level, ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, 3.0, 20);
   }

   private static void ring(ServerLevel level, ParticleOptions type, double x, double y, double z, double r, int count) {
      for (int i = 0; i < count; i++) {
         double a = i * Math.PI * 2.0 / count;
         level.sendParticles(type, x + Math.cos(a) * r, y, z + Math.sin(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }
}
