package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CubeCarrier extends CubeDrone {
   public static final float HEALTH = 220.0F;
   public static final int LAUNCH_EVERY = 260;
   public static final int MAX_ESCORT = 6;
   private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Nave nodriza"), BossBarColor.GREEN, BossBarOverlay.NOTCHED_10);
   private int launch;

   public CubeCarrier(EntityType<? extends CubeCarrier> type, Level level) {
      super(type, level);
      this.xpReward = 60;
   }

   protected double near() {
      return 14.0;
   }

   protected double far() {
      return 24.0;
   }

   protected double thrust() {
      return 0.16;
   }

   protected double sidestep() {
      return 0.07;
   }

   protected int sight() {
      return 44;
   }

   protected int charge() {
      return 34;
   }

   protected int reload() {
      return 90 + this.random.nextInt(40);
   }

   protected float damage() {
      return 12.0F;
   }

   protected float beamWidth() {
      return 1.05F;
   }

   protected int beamLife() {
      return 14;
   }

   protected double muzzle() {
      return 4.4;
   }

   public float getVoicePitch() {
      return 0.6F;
   }

   protected float getSoundVolume() {
      return 2.0F;
   }

   protected void chargeSound() {
      this.playSound(SoundEvents.BEACON_POWER_SELECT, 2.5F, 0.7F);
   }

   protected void fireSound() {
      this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.8F, 1.6F);
      this.playSound(SoundEvents.BEACON_DEACTIVATE, 2.0F, 0.8F);
   }

   protected void hunting(ServerLevel level, Player target) {
      if (++this.launch >= 260) {
         this.launch = 0;
         int escort = level.getEntitiesOfClass(CubeDrone.class, this.getBoundingBox().inflate(24.0), e -> e.getType() == Spaceflight.CUBE_DRONE).size();
         Vec3 look = this.getLookAngle();
         Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0));
         side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();

         for (int s = -1; s <= 1 && escort < 6; escort++) {
            Vec3 at = this.position().add(0.0, this.getBbHeight() * 0.5, 0.0).add(side.scale(s * 3.4));
            CubeDrone d = new CubeDrone(Spaceflight.CUBE_DRONE, level);
            P.snapTo(d, at.x, at.y, at.z, this.getYRot(), 0.0F);
            d.setPersistenceRequired();
            d.setDeltaMovement(side.scale(s * 0.5));
            level.addFreshEntity(d);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 15, 0.4, 0.3, 0.4, 0.2);
            s += 2;
         }

         this.playSound(SoundEvents.PISTON_EXTEND, 2.0F, 0.5F);
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide() && this.tickCount % 10 == 0) {
         this.bar.setProgress(this.getHealth() / this.getMaxHealth());

         for (ServerPlayer p : ((ServerLevel)this.level()).players()) {
            boolean show = p.isAlive() && p.distanceToSqr(this) < 2304.0 && (p == this.quarry || p.distanceToSqr(this) < 1024.0 && this.hasLineOfSight(p));
            if (show) {
               if (!this.bar.getPlayers().contains(p)) {
                  this.bar.addPlayer(p);
               }
            } else if (this.bar.getPlayers().contains(p)) {
               this.bar.removePlayer(p);
            }
         }
      }
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      super.stopSeenByPlayer(player);
      this.bar.removePlayer(player);
   }

   public void remove(RemovalReason reason) {
      this.bar.removeAllPlayers();
      super.remove(reason);
   }

   protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
      P.spawnAtLocation(this, level, new ItemStack(Items.DIAMOND, 2 + this.random.nextInt(3)));
      P.spawnAtLocation(this, level, new ItemStack(Spaceflight.STEEL_PLATE, 6 + this.random.nextInt(6)));
      P.spawnAtLocation(this, level, new ItemStack(Items.GOLD_INGOT, 4 + this.random.nextInt(5)));
      if (this.random.nextInt(4) == 0) {
         P.spawnAtLocation(this, level, new ItemStack(Items.NETHERITE_SCRAP));
      }

      P.spawnAtLocation(this, level, new ItemStack(this.random.nextInt(2) == 0 ? OxygenTanks.LARGE : OxygenTanks.MEDIUM));
   }

   public void die(DamageSource source) {
      super.die(source);
      if (this.level() instanceof ServerLevel l) {
         for (int i = 0; i < 5; i++) {
            l.sendParticles(
               ParticleTypes.EXPLOSION_EMITTER,
               this.getX() + (this.random.nextDouble() - 0.5) * 5.0,
               this.getY() + this.getBbHeight() * 0.5,
               this.getZ() + (this.random.nextDouble() - 0.5) * 5.0,
               1,
               0.0,
               0.0,
               0.0,
               0.0
            );
         }

         l.playSound(null, this.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
         ExperienceOrb.award(l, this.position(), 40);
      }
   }
}
