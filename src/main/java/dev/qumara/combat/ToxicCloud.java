package dev.qumara.combat;

import dev.qumara.entity.QumaraEntity;
import dev.qumara.vfx.Vfx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import dev.qumara.net.NubePayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class ToxicCloud implements Lingering {
   private static final net.minecraft.core.particles.ParticleOptions MORADO = new net.minecraft.core.particles.DustParticleOptions(0x9B2BE0, 2.2F);
   private static final net.minecraft.core.particles.ParticleOptions CHISPA = new net.minecraft.core.particles.DustParticleOptions(0xF7A8E8, 0.7F);
   private final Vec3 c;
   private final double r0;
   private final double rMax;
   private final int grow;
   private final int life;
   private int t = 0;

   public ToxicCloud(Vec3 center, double r0, double rMax, int growTicks, int lifeTicks) {
      this.c = center;
      this.r0 = r0;
      this.rMax = rMax;
      this.grow = Math.max(1, growTicks);
      this.life = lifeTicks;
   }

   @Override
   public boolean tick(QumaraEntity b) {
      this.t++;
      if (this.t == 1) {
         NubePayload pkt = new NubePayload(this.c.x, this.c.y, this.c.z, (float)this.r0, (float)this.rMax, this.grow, this.life);
         for (ServerPlayer p : PlayerLookup.around(b.sw(), this.c, 384.0)) {
            ServerPlayNetworking.send(p, pkt);
         }
      }
      double u = Math.min(1.0, (double)this.t / this.grow);
      double r = this.r0 + (this.rMax - this.r0) * (1.0 - (1.0 - u) * (1.0 - u));
      if (this.t % 2 == 0) {
         Vfx.ring(b.sw(), MORADO, this.c, r, (int)(r * 3.0), 0.3 + 1.2 * b.rng().nextDouble(), 0.01);

         for (int i = 0; i < Math.max(2, (int)(10.0 * Vfx.density)); i++) {
            double a = b.rng().nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(b.rng().nextDouble()) * r;
            b.sw()
               .sendParticles(
                  i % 2 == 0 ? ParticleTypes.WITCH : CHISPA,
                  this.c.x + Math.cos(a) * d,
                  this.c.y + 0.4 + b.rng().nextDouble() * 3.0,
                  this.c.z + Math.sin(a) * d,
                  1,
                  0.1,
                  0.1,
                  0.1,
                  0.01
               );
         }
      }

      if (this.t % 10 == 0) {
         for (ServerPlayer p : b.players()) {
            if (Math.hypot(p.getX() - this.c.x, p.getZ() - this.c.z) <= r
               && Math.abs(p.getY() - this.c.y) < 8.0) {
               VenomManager.apply(b, p, 80, 1);
               b.hurtPlayer(p, 2.5F);
            }
         }
      }

      return this.t >= this.grow + this.life;
   }
}
