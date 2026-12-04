package dev.qumara.combat;

import dev.qumara.entity.QumaraEntity;
import dev.qumara.vfx.Vfx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

public class PoisonPool implements Lingering {
   private final Vec3 c;
   private final double r;
   private int left;

   public PoisonPool(Vec3 center, double radius, int ticks) {
      this.c = center;
      this.r = radius;
      this.left = ticks;
   }

   @Override
   public boolean tick(QumaraEntity b) {
      this.left--;
      if (this.left % 3 == 0) {
         for (int i = 0; i < Math.max(2, (int)(this.r * 1.2 * Vfx.density)); i++) {
            double a = b.rng().nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(b.rng().nextDouble()) * this.r;
            b.sw()
               .sendParticles(
                  Vfx.POISON_DUST, this.c.x + Math.cos(a) * d, this.c.y + 0.15, this.c.z + Math.sin(a) * d, 1, 0.05, 0.02, 0.05, 0.0
               );
         }

         b.sw().sendParticles(ParticleTypes.ITEM_SLIME, this.c.x, this.c.y + 0.3, this.c.z, 1, this.r * 0.5, 0.1, this.r * 0.5, 0.0);
      }

      if (this.left % 10 == 0) {
         for (ServerPlayer p : b.players()) {
            if (Math.hypot(p.getX() - this.c.x, p.getZ() - this.c.z) <= this.r
               && Math.abs(p.getY() - this.c.y) < 3.0) {
               VenomManager.apply(b, p, 60, 1);
               b.hurtPlayer(p, 1.5F);
            }
         }
      }

      return this.left <= 0;
   }
}
