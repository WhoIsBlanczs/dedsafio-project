package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class CubeDrone extends Monster {
   public static final float HEALTH = 14.0F;
   public static final float LASER_DAMAGE = 5.0F;
   public static final int CHARGE = 16;
   public static final int SIGHT = 28;
   private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(CubeDrone.class, EntityDataSerializers.BOOLEAN);
   protected Player quarry;
   private int cooldown;
   private int nextSearch;
   private int strafe = 1;
   private int strafeTicks;
   private int burstLeft;
   private int burstGap;
   private Vec3 post;

   public CubeDrone(EntityType<? extends CubeDrone> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.xpReward = 6;
      this.cooldown = 40;
   }

   protected void defineSynchedData(Builder b) {
      super.defineSynchedData(b);
      b.define(CHARGING, false);
   }

   public boolean charging() {
      return (Boolean)this.entityData.get(CHARGING);
   }

   protected void registerGoals() {
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   public boolean canBreatheUnderwater() {
      return true;
   }

   public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
      return false;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.IRON_GOLEM_HURT;
   }

   protected SoundEvent getDeathSound() {
      return (SoundEvent)SoundEvents.GENERIC_EXPLODE.value();
   }

   public float getVoicePitch() {
      return 1.8F;
   }

   protected float getSoundVolume() {
      return 0.7F;
   }

   protected double near() {
      return 7.0;
   }

   protected double far() {
      return 12.0;
   }

   protected double thrust() {
      return 0.32;
   }

   protected double sidestep() {
      return 0.18;
   }

   protected int sight() {
      return 28;
   }

   protected int charge() {
      return 16;
   }

   protected int reload() {
      return 45 + this.random.nextInt(30);
   }

   protected int burst() {
      return 1;
   }

   protected int burstGap() {
      return 6;
   }

   protected float damage() {
      return 5.0F;
   }

   protected float beamWidth() {
      return 0.34F;
   }

   protected int beamLife() {
      return 8;
   }

   protected double[] guns() {
      return new double[]{0.0};
   }

   protected double muzzle() {
      return 1.2;
   }

   protected void hunting(ServerLevel level, Player target) {
   }

   private boolean eligible(Player p) {
      return p != null
         && p.isAlive()
         && !p.isRemoved()
         && p.level() == this.level()
         && !p.isCreative()
         && !p.isSpectator()
         && this.distanceToSqr(p) < this.sight() * this.sight();
   }

   public void tick() {
      super.tick();
      this.setNoGravity(true);
      this.resetFallDistance();
      if (this.level().isClientSide()) {
         if (this.charging()) {
            for (double g : this.guns()) {
               Vec3 nose = this.muzzlePos(g);
               this.level().addParticle(ar.hombrosafio.compat.P.polvo(8126315, this.beamWidth() * 3.2F), nose.x, nose.y, nose.z, 0.0, 0.0, 0.0);
            }
         }
      } else if (this.level() instanceof ServerLevel l && this.isAlive() && !this.isNoAi()) {
         if (this.post == null) {
            this.post = this.position();
         }

         if (!this.eligible(this.quarry)) {
            this.quarry = null;
         }

         if (this.tickCount >= this.nextSearch) {
            this.nextSearch = this.tickCount + 15 + this.random.nextInt(10);
            if (this.quarry == null) {
               Player p = l.getNearestPlayer(
                  this.getX(), this.getY(), this.getZ(), this.sight(), e -> e instanceof Player pl && this.eligible(pl) && this.hasLineOfSight(pl)
               );
               if (p != null) {
                  this.quarry = p;
               }
            }
         }

         Vec3 desired;
         if (this.quarry != null) {
            Vec3 to = this.quarry.getEyePosition().subtract(this.getEyePosition());
            double dist = to.length();
            Vec3 dir = dist < 0.01 ? Vec3.ZERO : to.scale(1.0 / dist);
            this.look(dir);
            if (++this.strafeTicks > 50 + this.random.nextInt(40)) {
               this.strafeTicks = 0;
               if (this.random.nextInt(3) == 0) {
                  this.strafe = -this.strafe;
               }
            }

            Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0));
            side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
            double toward = dist > this.far() ? 1.0 : (dist < this.near() ? -1.0 : 0.0);
            desired = dir.scale(toward * this.thrust()).add(side.scale(this.strafe * this.sidestep())).add(0.0, Math.sin(this.tickCount * 0.07) * 0.05, 0.0);
            this.post = this.position();
            boolean sight = this.hasLineOfSight(this.quarry);
            if (this.burstLeft > 0) {
               if (--this.burstGap <= 0) {
                  this.burstGap = this.burstGap();
                  this.burstLeft--;
                  if (sight) {
                     this.fire(l, this.quarry, this.burst() - this.burstLeft - 1);
                  }

                  if (this.burstLeft == 0) {
                     this.entityData.set(CHARGING, false);
                  }
               }
            } else {
               if (this.cooldown > 0) {
                  this.cooldown--;
               }

               if (this.cooldown == this.charge() && sight) {
                  this.entityData.set(CHARGING, true);
                  this.chargeSound();
               }

               if (this.cooldown <= 0) {
                  this.cooldown = this.reload();
                  if (sight) {
                     this.burstLeft = this.burst() - 1;
                     this.burstGap = this.burstGap();
                     this.fire(l, this.quarry, 0);
                  }

                  if (this.burstLeft == 0) {
                     this.entityData.set(CHARGING, false);
                  }
               }
            }

            this.hunting(l, this.quarry);
         } else {
            this.entityData.set(CHARGING, false);
            this.burstLeft = 0;
            if (this.cooldown < this.charge() + 2) {
               this.cooldown = this.charge() + 2;
            }

            Vec3 back = this.post.subtract(this.position());
            desired = back.lengthSqr() > 9.0
               ? back.normalize().scale(0.12)
               : new Vec3(
                  Math.sin(this.tickCount * 0.03 + this.getId()) * 0.04,
                  Math.sin(this.tickCount * 0.05) * 0.03,
                  Math.cos(this.tickCount * 0.03 + this.getId()) * 0.04
               );
            Vec3 v = this.getDeltaMovement();
            if (v.horizontalDistanceSqr() > 4.0E-4) {
               this.look(v.normalize());
            }
         }

         if (this.horizontalCollision || this.verticalCollision) {
            desired = desired.add((this.random.nextDouble() - 0.5) * 0.2, (this.random.nextDouble() - 0.5) * 0.2, (this.random.nextDouble() - 0.5) * 0.2);
            this.strafe = -this.strafe;
         }

         this.setDeltaMovement(this.getDeltaMovement().scale(0.8).add(desired.scale(0.2)));
      }
   }

   protected void chargeSound() {
      this.playSound(SoundEvents.BEACON_ACTIVATE, 0.6F, 2.0F);
   }

   protected void fireSound() {
      this.playSound(SoundEvents.BEACON_DEACTIVATE, 1.0F, 2.0F);
      this.playSound(SoundEvents.BLAZE_SHOOT, 0.6F, 2.0F);
   }

   private void look(Vec3 dir) {
      float yaw = (float)(-Math.toDegrees(Math.atan2(dir.x, dir.z)));
      float pitch = (float)(-Math.toDegrees(Math.asin(Math.clamp(dir.y, -1.0, 1.0))));
      this.setYRot(yaw);
      this.yBodyRot = yaw;
      this.yHeadRot = yaw;
      this.setXRot(pitch);
   }

   protected Vec3 muzzlePos(double sideways) {
      Vec3 look = this.getLookAngle();
      Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0));
      side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
      return this.position().add(0.0, this.getBbHeight() * 0.5, 0.0).add(look.scale(this.muzzle())).add(side.scale(sideways));
   }

   private void fire(ServerLevel l, Player target, int shot) {
      double[] guns = this.guns();
      Vec3 from = this.muzzlePos(guns[shot % guns.length]);
      double spread = 0.12 + Math.min(0.9, target.getDeltaMovement().length() * 2.5);
      Vec3 aimAt = target.getEyePosition()
         .subtract(0.0, 0.35, 0.0)
         .add(this.random.nextGaussian() * spread, this.random.nextGaussian() * spread, this.random.nextGaussian() * spread);
      Vec3 dir = aimAt.subtract(from).normalize();
      Vec3 to = from.add(dir.scale(this.sight() + 4));
      BlockHitResult block = l.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, this));
      if (block.getType() != Type.MISS) {
         to = block.getLocation();
      }

      double reach = this.beamWidth() * 0.5;
      EntityHitResult hit = ProjectileUtil.getEntityHitResult(
         this,
         from,
         to,
         new AABB(from, to).inflate(1.0 + reach),
         e -> e instanceof LivingEntity && e.isAlive() && !(e instanceof CubeDrone) && !(e instanceof CubeReactor) && !e.isSpectator(),
         from.distanceToSqr(to)
      );
      if (hit != null) {
         to = hit.getLocation();
         LivingEntity victim = (LivingEntity)hit.getEntity();
         P.hurtServer(victim, l, this.damageSources().mobAttack(this), this.damage());
         l.playSound(null, victim.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.6F, 1.8F);
      }

      l.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, (int)(10.0F + this.beamWidth() * 20.0F), 0.08 + reach, 0.08 + reach, 0.08 + reach, 0.2);
      l.addFreshEntity(new LaserBolt(l, from, to, this.beamWidth(), this.beamLife()));
      this.fireSound();
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      boolean hurt = super.hurt(source, amount);
      if (hurt) {
         level.sendParticles(
            ParticleTypes.ELECTRIC_SPARK,
            this.getX(),
            this.getY() + this.getBbHeight() * 0.5,
            this.getZ(),
            8,
            this.getBbWidth() * 0.3,
            0.2,
            this.getBbWidth() * 0.3,
            0.1
         );
         if (source.getEntity() instanceof Player p && this.quarry == null && this.eligible(p)) {
            this.quarry = p;
         }
      }

      return hurt;
   }

   protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
      super.dropCustomDeathLoot(level, source, killedByPlayer);
      P.spawnAtLocation(this, level, new ItemStack(Items.IRON_NUGGET, 2 + this.random.nextInt(4)));
      if (this.random.nextInt(2) == 0) {
         P.spawnAtLocation(this, level, new ItemStack(Items.REDSTONE, 1 + this.random.nextInt(3)));
      }

      if (this.random.nextInt(5) == 0) {
         P.spawnAtLocation(this, level, new ItemStack(Spaceflight.STEEL_PLATE));
      }
   }

   public void die(DamageSource source) {
      super.die(source);
      if (this.level() instanceof ServerLevel l) {
         l.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
      }
   }
}
