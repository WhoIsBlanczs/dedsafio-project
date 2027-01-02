package ar.hombrosafio.nuclear.client;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.nuclear.NuclearCreepers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class NuclearExplosionParticle extends NoRenderParticle {
   private final double scale;
   private static final ParticleOptions GLOW = ar.hombrosafio.compat.P.polvo(14417776, 5732650, 3.2F);
   private static final ParticleOptions RING = ar.hombrosafio.compat.P.polvo(15138752, 2.5F);

   NuclearExplosionParticle(ClientLevel level, double x, double y, double z, double scale) {
      super(level, x, y, z);
      this.scale = scale;
      this.lifetime = 70;
      this.hasPhysics = false;
   }

   public void tick() {
      if (this.age == 0) {
         this.emit(P.create(ParticleTypes.FLASH, -2752648), 0.0, 1.0, 0.0, 0.0, 0.0, 0.0);
         this.level.playLocalSound(this.x, this.y, this.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F, 0.55F, false);
      }

      if (this.age <= 12 && this.age % 4 == 0) {
         double radius = 0.8 + this.age * 1.05;
         this.ring(RING, radius, 0.4 + this.age * 0.025, 20, 0.07);
         this.ring(NuclearCreepers.CLOUD, radius * 0.85, 0.6, 16, 0.1);
      }

      if (this.age >= 4 && this.age <= 36 && this.age % 4 == 0) {
         double progress = (this.age - 4) / 32.0;
         double height = 3.0 + progress * 9.0;
         double radius = 2.0 + progress * 5.5;
         this.ring(NuclearCreepers.CLOUD, radius, height, 16, 0.015);
         this.ring(NuclearCreepers.CLOUD, radius * 0.5, height + 1.3, 8, 0.008);

         for (int i = 0; i < 7; i++) {
            double theta = this.random.nextDouble() * Math.PI * 2.0;
            double r = this.random.nextDouble() * (0.5 + progress * 0.8);
            this.emit(NuclearCreepers.CLOUD, Math.cos(theta) * r, i * height / 7.0, Math.sin(theta) * r, 0.0, 0.055, 0.0);
         }

         this.ring(GLOW, radius * 0.7, height - 0.6, 6, 0.015);
      }

      if (this.age > 12 && this.age % 5 == 0) {
         for (int i = 0; i < 5; i++) {
            this.emit(
               ParticleTypes.ASH,
               (this.random.nextDouble() - 0.5) * 18.0,
               4.0 + this.random.nextDouble() * 14.0,
               (this.random.nextDouble() - 0.5) * 18.0,
               0.0,
               -0.015,
               0.0
            );
         }
      }

      if (++this.age >= this.lifetime) {
         this.remove();
      }
   }

   private void ring(ParticleOptions type, double radius, double height, int count, double speed) {
      double offset = this.random.nextDouble() * Math.PI * 2.0;

      for (int i = 0; i < count; i++) {
         double angle = offset + (Math.PI * 2) * i / count;
         double c = Math.cos(angle);
         double s = Math.sin(angle);
         this.emit(type, c * radius, height + (this.random.nextDouble() - 0.5) * 0.45, s * radius, c * speed, 0.025, s * speed);
      }
   }

   private void emit(ParticleOptions type, double dx, double dy, double dz, double vx, double vy, double vz) {
      this.level.addParticle(type, true, false, this.x + dx * this.scale, this.y + dy * this.scale, this.z + dz * this.scale, vx, vy, vz);
   }

   public record Provider(double scale) implements ParticleProvider<SimpleParticleType> {
      public Particle createParticle(
         SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz, RandomSource random
      ) {
         return new NuclearExplosionParticle(level, x, y, z, this.scale);
      }
   }
}
