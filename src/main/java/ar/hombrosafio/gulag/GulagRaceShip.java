package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class GulagRaceShip extends Entity {
   public static EntityType<GulagRaceShip> TYPE;
   private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(GulagRaceShip.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> BOOST = SynchedEntityData.defineId(GulagRaceShip.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> LOCKED = SynchedEntityData.defineId(GulagRaceShip.class, EntityDataSerializers.BOOLEAN);
   public static final double MAX = 1.2;
   public static final double BOOST_MAX = 2.0;
   public static final double ACCEL = 0.07;
   public static final double DRAG = 0.97;
   public static final int BOOST_TICKS = 40;

   public GulagRaceShip(EntityType<? extends GulagRaceShip> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   public GulagRaceShip(Level level, Vec3 at, int color) {
      this(TYPE, level);
      this.setPos(at);
      this.entityData.set(COLOR, color & 16777215);
   }

   protected void defineSynchedData(Builder b) {
      b.define(COLOR, 14737632);
      b.define(BOOST, 0);
      b.define(LOCKED, true);
   }

   public int color() {
      return (Integer)this.entityData.get(COLOR);
   }

   public boolean locked() {
      return (Boolean)this.entityData.get(LOCKED);
   }

   public void locked(boolean value) {
      this.entityData.set(LOCKED, value);
   }

   public int boost() {
      return (Integer)this.entityData.get(BOOST);
   }

   public void boost(int ticks) {
      this.entityData.set(BOOST, ticks);
   }

   public LivingEntity getControllingPassenger() {
      return this.getFirstPassenger() instanceof Player p ? p : null;
   }

   protected boolean canAddPassenger(Entity e) {
      return this.getPassengers().isEmpty() && e instanceof Player;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean canBeCollidedWith(Entity e) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      return false;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out$) {
      ValueOutput out = new ValueOutput(out$, this.registryAccess());
   }

   public Vec3 getPassengerRidingPosition(Entity passenger) {
      return this.position().add(0.0, 0.05, 0.0);
   }

   public void tick() {
      super.tick();
      this.setNoGravity(true);
      if (!this.level().isClientSide() && this.boost() > 0) {
         this.boost(this.boost() - 1);
      }

      if (P.isLocalInstanceAuthoritative(this) && this.getControllingPassenger() instanceof Player pilot) {
         this.fly(pilot);
      } else if (!this.level().isClientSide() && this.getControllingPassenger() == null) {
         this.setDeltaMovement(this.getDeltaMovement().scale(0.85));
      }

      if (this.level().isClientSide()) {
         Vec3 v = this.getDeltaMovement();
         if (v.lengthSqr() > 0.04 && this.tickCount % (this.boost() > 0 ? 1 : 2) == 0) {
            Vec3 back = this.position().add(0.0, 0.25, 0.0).subtract(Vec3.directionFromRotation(this.getXRot(), this.getYRot()).scale(0.9));
            this.level()
               .addParticle(this.boost() > 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, back.x, back.y, back.z, -v.x * 0.2, -v.y * 0.2, -v.z * 0.2);
         }
      }
   }

   private void fly(Player pilot) {
      this.setYRot(pilot.getYRot());
      this.setXRot(pilot.getXRot());
      if (this.locked()) {
         this.setDeltaMovement(Vec3.ZERO);
      } else {
         Vec3 look = Vec3.directionFromRotation(pilot.getXRot(), pilot.getYRot());
         Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
         right = right.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
         double forward = pilot.zza;
         double sideways = pilot.xxa;
         boolean boosting = this.boost() > 0;
         Vec3 v = this.getDeltaMovement().scale(0.97);
         if (boosting) {
            v = v.add(look.scale(0.112F));
         } else if (forward > 0.0) {
            v = v.add(look.scale(0.07));
         } else if (forward < 0.0) {
            v = v.scale(0.9);
         }

         v = v.add(right.scale(-sideways * 0.07 * 0.6));
         double top = boosting ? 2.0 : 1.2;
         if (v.length() > top) {
            v = v.normalize().scale(Math.max(top, v.length() * 0.96));
         }

         this.move(MoverType.SELF, v);
         if (this.horizontalCollision || this.verticalCollision) {
            v = v.scale(0.35);
         }

         this.setDeltaMovement(v);
      }
   }
}
