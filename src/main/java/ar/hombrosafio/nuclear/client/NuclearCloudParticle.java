package ar.hombrosafio.nuclear.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SmokeParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

final class NuclearCloudParticle extends SmokeParticle {
   NuclearCloudParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
      super(level, x, y, z, vx, vy, vz, 1.0F, sprites);
      this.quadSize = 1.15F + this.random.nextFloat() * 0.75F;
      this.lifetime = 65 + this.random.nextInt(30);
      this.gravity = -0.006F;
      this.friction = 0.97F;
      this.hasPhysics = false;
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      this.updateColour();
   }

   public net.minecraft.client.particle.ParticleRenderType getRenderType() {
      return net.minecraft.client.particle.ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }

   public float getQuadSize(float partial) {
      return this.quadSize * (0.45F + 0.55F * Math.min(1.0F, (this.age + partial) / 12.0F));
   }

   protected int getLightColor(float partial) {
      return this.age < 24 ? 15728880 : super.getLightColor(partial);
   }

   public void tick() {
      super.tick();
      this.updateColour();
   }

   private void updateColour() {
      float heat = Math.max(0.0F, 1.0F - this.age / 38.0F);
      this.rCol = 0.3F + 0.52F * heat;
      this.gCol = 0.35F + 0.59F * heat;
      this.bCol = 0.19F + 0.15F * heat;
      this.alpha = 0.85F * Math.min(1.0F, (this.age + 1) / 5.0F) * Math.min(1.0F, Math.max(0.0F, (this.lifetime - this.age) / 25.0F));
   }

   record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
      public Particle createParticle(
         SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz
      ) {
         RandomSource random = level.random;
         return new NuclearCloudParticle(level, x, y, z, vx, vy, vz, this.sprites);
      }
   }
}
