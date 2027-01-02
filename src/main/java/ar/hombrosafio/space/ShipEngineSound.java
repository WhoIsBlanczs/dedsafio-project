package ar.hombrosafio.space;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

final class ShipEngineSound extends AbstractTickableSoundInstance {
   private final Spaceship ship;
   private float level;

   ShipEngineSound(Spaceship ship) {
      super(ShipSounds.ENGINE, SoundSource.NEUTRAL, RandomSource.create());
      this.ship = ship;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.01F;
      this.x = ship.getX();
      this.y = ship.getY();
      this.z = ship.getZ();
   }

   boolean follows(Spaceship s) {
      return s == this.ship;
   }

   public void tick() {
      boolean on = !this.ship.isRemoved() && this.ship.flying();
      float speed = (float)this.ship.getDeltaMovement().length();
      float target = on ? (this.ship.phase() == 15 ? 0.45F + 0.55F * Math.clamp(speed / 1.5F, 0.0F, 1.0F) : 1.0F) : 0.0F;
      this.level = this.level + Math.clamp(target - this.level, -0.05F, 0.05F);
      if (!on && this.level <= 0.0F) {
         this.stop();
      } else {
         this.volume = Math.max(0.01F, this.level * 1.4F);
         this.pitch = 0.8F + 0.35F * Math.clamp(speed / 1.5F, 0.0F, 1.0F);
         this.x = this.ship.getX();
         this.y = this.ship.getY();
         this.z = this.ship.getZ();
      }
   }

   public boolean canStartSilent() {
      return true;
   }
}
