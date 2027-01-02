package ar.hombrosafio.limbo.leviatan;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class LeviatanHazard extends Entity {
   public static final int CHARGE = 0;
   public static final int SPIT = 1;
   public static final int WAVE = 2;
   public static final int TIDE = 3;
   public static final int BURST = 4;
   private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(LeviatanHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(LeviatanHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(LeviatanHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(LeviatanHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> A = SynchedEntityData.defineId(LeviatanHazard.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> B = SynchedEntityData.defineId(LeviatanHazard.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(LeviatanHazard.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Vector3fc> ORIGIN = SynchedEntityData.defineId(LeviatanHazard.class, EntityDataSerializers.VECTOR3);

   public LeviatanHazard(EntityType<? extends LeviatanHazard> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public static LeviatanHazard spawn(ServerLevel l, LeviatanBoss boss, int kind, Vec3 pos, int fuse, int life, float a, float b, float angle) {
      LeviatanHazard e = (LeviatanHazard)Leviatan.HAZARD.create(l, EntitySpawnReason.EVENT);
      if (e == null) {
         return null;
      }

      e.setPos(pos);
      e.entityData.set(KIND, kind);
      e.entityData.set(FUSE, fuse);
      e.entityData.set(LIFE, life);
      e.entityData.set(A, a);
      e.entityData.set(B, b);
      e.entityData.set(ANGLE, angle);
      e.entityData.set(START, (int)l.getGameTime());
      e.addTag(boss.ownerTag());
      l.addFreshEntity(e);
      return e;
   }

   public LeviatanHazard origin(Vec3 point) {
      this.entityData.set(ORIGIN, point.toVector3f());
      return this;
   }

   public int kind() {
      return (Integer)this.entityData.get(KIND);
   }

   public int fuse() {
      return (Integer)this.entityData.get(FUSE);
   }

   public int life() {
      return (Integer)this.entityData.get(LIFE);
   }

   public float a() {
      return (Float)this.entityData.get(A);
   }

   public float b() {
      return (Float)this.entityData.get(B);
   }

   public float angle() {
      return (Float)this.entityData.get(ANGLE);
   }

   public Vec3 origin() {
      Vector3fc p = (Vector3fc)this.entityData.get(ORIGIN);
      return new Vec3(p.x(), p.y(), p.z());
   }

   public float age(float partial) {
      return (int)this.level().getGameTime() - (Integer)this.entityData.get(START) + partial;
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel && this.age(0.0F) >= this.life()) {
         this.discard();
      }
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 48400.0;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      return false;
   }

   protected void defineSynchedData(Builder b) {
      b.define(KIND, 0);
      b.define(FUSE, 0);
      b.define(LIFE, 20);
      b.define(START, 0);
      b.define(A, 0.0F);
      b.define(B, 0.0F);
      b.define(ANGLE, 0.0F);
      b.define(ORIGIN, new Vector3f());
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
   }
}
