package ar.hombrosafio.space;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class LaserBolt extends Entity {
   public static final int LIFE = 8;
   private static final EntityDataAccessor<Float> EX = SynchedEntityData.defineId(LaserBolt.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> EY = SynchedEntityData.defineId(LaserBolt.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> EZ = SynchedEntityData.defineId(LaserBolt.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(LaserBolt.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> TICKS = SynchedEntityData.defineId(LaserBolt.class, EntityDataSerializers.INT);

   public LaserBolt(EntityType<? extends LaserBolt> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public LaserBolt(Level level, Vec3 from, Vec3 to) {
      this(level, from, to, 0.34F, 8);
   }

   public LaserBolt(Level level, Vec3 from, Vec3 to, float width, int life) {
      this(Spaceflight.LASER_BOLT, level);
      this.setPos(from);
      this.end(to);
      this.entityData.set(WIDTH, width);
      this.entityData.set(TICKS, life);
   }

   protected void defineSynchedData(Builder b) {
      b.define(EX, 0.0F);
      b.define(EY, 0.0F);
      b.define(EZ, 0.0F);
      b.define(WIDTH, 0.34F);
      b.define(TICKS, 8);
   }

   public void end(Vec3 to) {
      this.entityData.set(EX, (float)to.x);
      this.entityData.set(EY, (float)to.y);
      this.entityData.set(EZ, (float)to.z);
   }

   public Vec3 end() {
      return new Vec3(
         ((Float)this.entityData.get(EX)).floatValue(), ((Float)this.entityData.get(EY)).floatValue(), ((Float)this.entityData.get(EZ)).floatValue()
      );
   }

   public float width() {
      return (Float)this.entityData.get(WIDTH);
   }

   public int life() {
      return (Integer)this.entityData.get(TICKS);
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide() && this.tickCount >= this.life()) {
         this.discard();
      }
   }

   public boolean isPickable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      return false;
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out$) {
      ValueOutput out = new ValueOutput(out$, this.registryAccess());
   }

   public boolean shouldBeSaved() {
      return false;
   }
}
