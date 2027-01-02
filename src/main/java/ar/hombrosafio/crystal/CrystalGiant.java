package ar.hombrosafio.crystal;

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

public final class CrystalGiant extends Entity {
   private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CrystalGiant.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(CrystalGiant.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> LEAN = SynchedEntityData.defineId(CrystalGiant.class, EntityDataSerializers.FLOAT);
   private int giant = -1;

   public CrystalGiant(EntityType<? extends CrystalGiant> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public void setup(int giant, CrystalColor color, int seed, float lean, float yaw) {
      this.giant = giant;
      this.entityData.set(COLOR, color.ordinal());
      this.entityData.set(SEED, seed);
      this.entityData.set(LEAN, lean);
      this.setYRot(yaw);
   }

   public CrystalColor color() {
      return CrystalColor.byOrdinal((Integer)this.entityData.get(COLOR));
   }

   public int seed() {
      return (Integer)this.entityData.get(SEED);
   }

   public float lean() {
      return (Float)this.entityData.get(LEAN);
   }

   public int giant() {
      return this.giant;
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide() && this.tickCount % 20 == 0 && !CrystalEvent.standing(this.giant, this)) {
         this.discard();
      }
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 65536.0;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean canBeCollidedWith(Entity other) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      return false;
   }

   protected void defineSynchedData(Builder b) {
      b.define(COLOR, 0);
      b.define(SEED, 0);
      b.define(LEAN, 0.0F);
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
   }
}
