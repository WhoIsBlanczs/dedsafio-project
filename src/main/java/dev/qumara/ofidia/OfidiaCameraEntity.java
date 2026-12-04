package dev.qumara.ofidia;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData.Builder;

public final class OfidiaCameraEntity extends Entity {
   public OfidiaCameraEntity(EntityType<? extends OfidiaCameraEntity> type, Level world) {
      super(type, world);
      this.setNoGravity(true);
      this.setInvisible(true);
      this.noPhysics = true;
   }

   protected void defineSynchedData(Builder builder) {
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
