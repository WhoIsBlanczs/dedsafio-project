package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class CubeGunship extends CubeDrone {
   public static final float HEALTH = 50.0F;

   public CubeGunship(EntityType<? extends CubeGunship> type, Level level) {
      super(type, level);
      this.xpReward = 20;
   }

   protected double near() {
      return 9.0;
   }

   protected double far() {
      return 16.0;
   }

   protected double thrust() {
      return 0.24;
   }

   protected double sidestep() {
      return 0.13;
   }

   protected int sight() {
      return 34;
   }

   protected int charge() {
      return 20;
   }

   protected int reload() {
      return 70 + this.random.nextInt(30);
   }

   protected int burst() {
      return 3;
   }

   protected int burstGap() {
      return 5;
   }

   protected float damage() {
      return 4.0F;
   }

   protected float beamWidth() {
      return 0.5F;
   }

   protected int beamLife() {
      return 9;
   }

   protected double[] guns() {
      return new double[]{0.5, -0.5};
   }

   protected double muzzle() {
      return 1.9;
   }

   public float getVoicePitch() {
      return 1.1F;
   }

   protected float getSoundVolume() {
      return 1.0F;
   }

   protected void fireSound() {
      this.playSound(SoundEvents.BEACON_DEACTIVATE, 1.2F, 1.5F);
      this.playSound(SoundEvents.BLAZE_SHOOT, 0.9F, 1.4F);
   }

   protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
      P.spawnAtLocation(this, level, new ItemStack(Items.IRON_INGOT, 2 + this.random.nextInt(4)));
      P.spawnAtLocation(this, level, new ItemStack(Items.REDSTONE, 3 + this.random.nextInt(5)));
      P.spawnAtLocation(this, level, new ItemStack(Spaceflight.STEEL_PLATE, 1 + this.random.nextInt(3)));
      if (this.random.nextInt(6) == 0) {
         P.spawnAtLocation(this, level, new ItemStack(Items.DIAMOND));
      }
   }

   public void die(DamageSource source) {
      super.die(source);
      if (this.level() instanceof ServerLevel l) {
         l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
         ExperienceOrb.award(l, this.position(), 10);
      }
   }
}
