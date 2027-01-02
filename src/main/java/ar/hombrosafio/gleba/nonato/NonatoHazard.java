package ar.hombrosafio.gleba.nonato;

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

public final class NonatoHazard extends Entity {
   public static final int RING = 0;
   public static final int GLOB = 1;
   public static final int CORD = 2;
   public static final int WEDGES = 3;
   public static final int SCREAM = 4;
   public static final int SHELTER = 5;
   public static final int WALL = 6;
   public static final int BURST = 7;
   public static final int LINK = 8;
   public static final int WALL_CLOSE = 130;
   public static final int WALL_HOLD = 70;
   public static final int WALL_OPEN = 50;
   public static final double WALL_FAR = 74.0;
   public static final double WALL_NEAR = 32.0;
   private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> MASK = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> A = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> B = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Vector3fc> ORIGIN = SynchedEntityData.defineId(NonatoHazard.class, EntityDataSerializers.VECTOR3);

   public NonatoHazard(EntityType<? extends NonatoHazard> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public static NonatoHazard spawn(ServerLevel l, NonatoBoss boss, int kind, Vec3 pos, int fuse, int life, float a, float b) {
      NonatoHazard e = (NonatoHazard)Nonato.HAZARD.create(l, EntitySpawnReason.EVENT);
      if (e == null) {
         return null;
      }

      e.setPos(pos);
      e.entityData.set(KIND, kind);
      e.entityData.set(FUSE, fuse);
      e.entityData.set(LIFE, life);
      e.entityData.set(A, a);
      e.entityData.set(B, b);
      e.entityData.set(START, (int)l.getGameTime());
      e.addTag(boss.ownerTag());
      l.addFreshEntity(e);
      return e;
   }

   public NonatoHazard origin(Vec3 point) {
      this.entityData.set(ORIGIN, point.toVector3f());
      return this;
   }

   public NonatoHazard mask(int value) {
      this.entityData.set(MASK, value);
      return this;
   }

   public NonatoHazard target(Entity entity) {
      this.entityData.set(TARGET, entity.getId());
      return this;
   }

   public void life(int value) {
      this.entityData.set(LIFE, value);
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

   public int mask() {
      return (Integer)this.entityData.get(MASK);
   }

   public int targetId() {
      return (Integer)this.entityData.get(TARGET);
   }

   public float a() {
      return (Float)this.entityData.get(A);
   }

   public float b() {
      return (Float)this.entityData.get(B);
   }

   public Vec3 origin() {
      Vector3fc p = (Vector3fc)this.entityData.get(ORIGIN);
      return new Vec3(p.x(), p.y(), p.z());
   }

   public float age(float partial) {
      return (int)this.level().getGameTime() - (Integer)this.entityData.get(START) + partial;
   }

   public static double wallRadius(double age) {
      if (age < 130.0) {
         double t = age / 130.0;
         return 74.0 + -42.0 * (t * t * (3.0 - 2.0 * t));
      }

      if (age < 200.0) {
         return 32.0;
      }

      double t = Math.min(1.0, (age - 130.0 - 70.0) / 50.0);
      return 32.0 + 42.0 * t * t;
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel l) {
         if (this.age(0.0F) >= this.life()) {
            this.discard();
         } else if (this.kind() == 8 && !(l.getEntity(this.targetId()) instanceof NonatoPlacenta placenta && placenta.isAlive())) {
            this.discard();
         }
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
      b.define(MASK, 0);
      b.define(TARGET, -1);
      b.define(START, 0);
      b.define(A, 0.0F);
      b.define(B, 0.0F);
      b.define(ORIGIN, new Vector3f());
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
   }
}
