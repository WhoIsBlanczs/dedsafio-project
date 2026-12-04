package dev.qumara.cinematic;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;

public final class QumaraCameraEntity extends Entity {
   private static final EntityDataAccessor<Integer> OWNER_ENTITY_ID = SynchedEntityData.defineId(QumaraCameraEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> HAS_OPENING_PLAYER = SynchedEntityData.defineId(QumaraCameraEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Float> OPENING_X = SynchedEntityData.defineId(QumaraCameraEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> OPENING_Y = SynchedEntityData.defineId(QumaraCameraEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> OPENING_Z = SynchedEntityData.defineId(QumaraCameraEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> OPENING_YAW = SynchedEntityData.defineId(QumaraCameraEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> OPENING_PITCH = SynchedEntityData.defineId(QumaraCameraEntity.class, EntityDataSerializers.FLOAT);

   public QumaraCameraEntity(EntityType<? extends QumaraCameraEntity> type, Level world) {
      super(type, world);
      this.setNoGravity(true);
      this.setInvisible(true);
      this.noPhysics = true;
   }

   protected void defineSynchedData(Builder builder) {
      builder.define(OWNER_ENTITY_ID, -1);
      builder.define(HAS_OPENING_PLAYER, false);
      builder.define(OPENING_X, 0.0F);
      builder.define(OPENING_Y, 0.0F);
      builder.define(OPENING_Z, 0.0F);
      builder.define(OPENING_YAW, 0.0F);
      builder.define(OPENING_PITCH, 0.0F);
   }

   public void setOwnerEntityId(int entityId) {
      this.entityData.set(OWNER_ENTITY_ID, entityId);
   }

   public int getOwnerEntityId() {
      return (Integer)this.entityData.get(OWNER_ENTITY_ID);
   }

   public void setOpeningPlayer(double x, double y, double z, float yaw, float pitch) {
      this.entityData.set(OPENING_X, (float)x);
      this.entityData.set(OPENING_Y, (float)y);
      this.entityData.set(OPENING_Z, (float)z);
      this.entityData.set(OPENING_YAW, yaw);
      this.entityData.set(OPENING_PITCH, pitch);
      this.entityData.set(HAS_OPENING_PLAYER, true);
   }

   public boolean hasOpeningPlayer() {
      return (Boolean)this.entityData.get(HAS_OPENING_PLAYER);
   }

   public Vec3 getOpeningPlayerPosition() {
      return new Vec3(
         ((Float)this.entityData.get(OPENING_X)).floatValue(),
         ((Float)this.entityData.get(OPENING_Y)).floatValue(),
         ((Float)this.entityData.get(OPENING_Z)).floatValue()
      );
   }

   public float getOpeningPlayerYaw() {
      return (Float)this.entityData.get(OPENING_YAW);
   }

   public float getOpeningPlayerPitch() {
      return (Float)this.entityData.get(OPENING_PITCH);
   }

   protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput nbt) {
   }

   protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput nbt) {
   }

   @Override
   public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
      return false;
   }
}
