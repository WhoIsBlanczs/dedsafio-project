package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.dungeon.Dungeons;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class MeteorEntity extends Entity {
   public static final int IMPACT_EFFECT_TICKS = 24;
   private static final EntityDataAccessor<Float> START_X = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> START_Y = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> START_Z = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> TARGET_X = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> TARGET_Y = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> TARGET_Z = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> FLIGHT_TICKS = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> METEOR_SIZE = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> SEED = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> IMPACT_AGE = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.INT);
   private static final ExplosionDamageCalculator METEOR_TERRAIN_BLAST = new ExplosionDamageCalculator() {
      public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
         return false;
      }

      public float getKnockbackMultiplier(Entity entity) {
         return 0.0F;
      }

      public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter level, BlockPos pos, BlockState block, FluidState fluid) {
         return level instanceof Level world && !world.hasChunkAt(pos)
            ? Optional.of(3600000.0F)
            : super.getBlockExplosionResistance(explosion, level, pos, block, fluid);
      }

      public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState block, float power) {
         return level instanceof Level world && world.hasChunkAt(pos) ? !MeteorEntity.isProtectedBlock(world, pos, block) : false;
      }
   };
   private int flightTick;

   public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public MeteorEntity(Level level, Vec3 start, Vec3 target, int flightTicks, float size, float seed) {
      this(MeteorShower.TYPE, level);
      this.entityData.set(START_X, (float)start.x);
      this.entityData.set(START_Y, (float)start.y);
      this.entityData.set(START_Z, (float)start.z);
      this.entityData.set(TARGET_X, (float)target.x);
      this.entityData.set(TARGET_Y, (float)target.y);
      this.entityData.set(TARGET_Z, (float)target.z);
      this.entityData.set(FLIGHT_TICKS, Math.max(10, flightTicks));
      this.entityData.set(METEOR_SIZE, Mth.clamp(size, 0.75F, 2.5F));
      this.entityData.set(SEED, seed);
      this.entityData.set(IMPACT_AGE, -1);
      this.setPos(start);
   }

   protected InterpolationHandler createInterpolationHandler() {
      return LinearInterpolationHandler.create(this, 2);
   }

   protected void defineSynchedData(Builder b) {
      b.define(START_X, 0.0F);
      b.define(START_Y, 120.0F);
      b.define(START_Z, 0.0F);
      b.define(TARGET_X, 0.0F);
      b.define(TARGET_Y, 64.0F);
      b.define(TARGET_Z, 0.0F);
      b.define(FLIGHT_TICKS, 55);
      b.define(METEOR_SIZE, 1.25F);
      b.define(SEED, 0.0F);
      b.define(IMPACT_AGE, -1);
   }

   public Vec3 start() {
      return new Vec3(
         ((Float)this.entityData.get(START_X)).floatValue(),
         ((Float)this.entityData.get(START_Y)).floatValue(),
         ((Float)this.entityData.get(START_Z)).floatValue()
      );
   }

   public Vec3 target() {
      return new Vec3(
         ((Float)this.entityData.get(TARGET_X)).floatValue(),
         ((Float)this.entityData.get(TARGET_Y)).floatValue(),
         ((Float)this.entityData.get(TARGET_Z)).floatValue()
      );
   }

   public int flightTicks() {
      return (Integer)this.entityData.get(FLIGHT_TICKS);
   }

   public float meteorSize() {
      return (Float)this.entityData.get(METEOR_SIZE);
   }

   public float seed() {
      return (Float)this.entityData.get(SEED);
   }

   public int impactAge() {
      return (Integer)this.entityData.get(IMPACT_AGE);
   }

   public Vec3 flightDirection() {
      Vec3 diff = this.target().subtract(this.start());
      return diff.lengthSqr() < 1.0E-6 ? new Vec3(0.0, -1.0, 0.0) : diff.normalize();
   }

   public float flightProgress(float partial) {
      if (this.impactAge() >= 0) {
         return 1.0F;
      }

      Vec3 s = this.start();
      Vec3 t = this.target();
      double total = s.distanceTo(t);
      return total < 1.0E-4 ? 1.0F : Mth.clamp((float)(s.distanceTo(this.getPosition(partial)) / total), 0.0F, 1.0F);
   }

   public void forceImpactForTest() {
      if (this.level() instanceof ServerLevel serverLevel && this.impactAge() < 0) {
         this.impact(serverLevel, this.target());
      }
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide()) {
         this.getInterpolation().interpolate();
         if (this.impactAge() < 0) {
            this.spawnFlightParticles();
         }
      } else {
         ServerLevel serverLevel = (ServerLevel)this.level();
         int age = this.impactAge();
         if (age >= 0) {
            this.setDeltaMovement(Vec3.ZERO);
            if (age >= 24) {
               this.discard();
            } else {
               this.entityData.set(IMPACT_AGE, age + 1);
            }
         } else {
            Vec3 prev = this.position();
            int total = Math.max(1, this.flightTicks());
            this.flightTick++;
            double t = Math.min(1.0, (double)this.flightTick / total);
            double eased = t * (0.78 + 0.22 * t);
            Vec3 target = this.target();
            Vec3 next = this.start().lerp(target, eased);
            if (total - this.flightTick == 18) {
               serverLevel.playSound(null, target.x, target.y, target.z, SoundEvents.BLAZE_SHOOT, SoundSource.WEATHER, 1.8F, 0.55F);
               serverLevel.playSound(null, target.x, target.y, target.z, SoundEvents.FIRECHARGE_USE, SoundSource.WEATHER, 1.5F, 0.65F);
            }

            if (this.flightTick >= 4) {
               BlockPos checkPos = BlockPos.containing(next);
               if (serverLevel.hasChunkAt(checkPos)) {
                  BlockHitResult hit = serverLevel.clip(new ClipContext(prev, next, Block.COLLIDER, Fluid.NONE, this));
                  if (hit.getType() == Type.BLOCK) {
                     this.impact(serverLevel, hit.getLocation());
                     return;
                  }
               }
            }

            this.setPos(next);
            if (this.flightTick >= total) {
               this.impact(serverLevel, target);
            }
         }
      }
   }

   private void spawnFlightParticles() {
      Vec3 dir = this.flightDirection();
      Vec3 back = dir.scale(-1.0);
      float size = this.meteorSize();
      RandomSource random = this.level().getRandom();
      double jx = (random.nextDouble() - 0.5) * 0.65 * size;
      double jy = (random.nextDouble() - 0.5) * 0.65 * size;
      double jz = (random.nextDouble() - 0.5) * 0.65 * size;
      this.level().addParticle(ParticleTypes.FLAME, this.getX() + jx, this.getY() + jy, this.getZ() + jz, back.x * 0.25, back.y * 0.25, back.z * 0.25);
      if (this.tickCount % 3 == 0) {
         this.level()
            .addParticle(
               ParticleTypes.CAMPFIRE_COSY_SMOKE,
               this.getX() + back.x * size,
               this.getY() + back.y * size,
               this.getZ() + back.z * size,
               back.x * 0.08,
               back.y * 0.08 + 0.02,
               back.z * 0.08
            );
         this.level().addParticle(ParticleTypes.LAVA, this.getX(), this.getY(), this.getZ(), back.x * 0.15, back.y * 0.15, back.z * 0.15);
      }
   }

   private void impact(ServerLevel level, Vec3 hit) {
      if (this.impactAge() < 0) {
         this.entityData.set(IMPACT_AGE, 0);
         this.setPos(hit);
         this.setDeltaMovement(Vec3.ZERO);
         float size = this.meteorSize();
         level.explode(
            this,
            null,
            METEOR_TERRAIN_BLAST,
            hit.x,
            hit.y,
            hit.z,
            4.5F * size,
            false,
            ExplosionInteraction.BLOCK,
            ParticleTypes.EXPLOSION,
            ParticleTypes.EXPLOSION_EMITTER,
            WeightedList.builder()
               .add(new ExplosionParticleInfo(ParticleTypes.LARGE_SMOKE, 0.4F, 0.7F))
               .add(new ExplosionParticleInfo(ParticleTypes.FLAME, 0.5F, 0.9F))
               .build(),
            SoundEvents.GENERIC_EXPLODE
         );
         this.scorchCrater(level, hit, size);
         DamageSource meteorDamage = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(MeteorShower.DAMAGE_TYPE));
         double rInner = 3.5 * size;
         double rMid = 8.5 * size;
         double rOuter = 13.0 * size;
         double boxRadius = 13.5 * size;
         AABB box = new AABB(hit.x - boxRadius, hit.y - boxRadius, hit.z - boxRadius, hit.x + boxRadius, hit.y + boxRadius, hit.z + boxRadius);

         for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (target.isAlive()
               && !target.isSpectator()
               && !(target instanceof ServerPlayer sp && (sp.isCreative() || !AuthManager.getInstance().isAuthenticated(sp)))) {
               double dist = target.position().add(0.0, target.getBbHeight() * 0.4, 0.0).distanceTo(hit);
               if (!(dist > rOuter)) {
                  float rawDamage;
                  if (dist <= rInner) {
                     rawDamage = 90.0F * (0.85F + 0.15F * size);
                  } else if (dist <= rMid) {
                     float u = (float)((dist - rInner) / Math.max(0.01, rMid - rInner));
                     rawDamage = 62.0F - u * 44.0F;
                  } else {
                     float u = (float)((dist - rMid) / Math.max(0.01, rOuter - rMid));
                     rawDamage = 18.0F - u * 14.0F;
                  }

                  P.hurtServer(target, level, meteorDamage, rawDamage);
                  target.igniteForSeconds(dist <= rMid ? 5.0F : 2.5F);
                  Vec3 away = target.position().subtract(hit);
                  Vec3 horiz = new Vec3(away.x, 0.0, away.z);
                  Vec3 dir = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : new Vec3(0.0, 0.0, 0.0);
                  float strength = (float)(0.75 * (1.0 - dist / (rOuter + 1.0)));
                  double vy = Mth.clamp(0.35 + strength * 0.4, 0.35, 0.65);
                  target.push(dir.x * strength, vy, dir.z * strength);
                  if (target instanceof ServerPlayer sp) {
                     sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                  }
               }
            }
         }

         level.playSound(null, hit.x, hit.y, hit.z, SoundEvents.GENERIC_EXPLODE, SoundSource.WEATHER, 4.0F, 0.55F);
         level.playSound(null, hit.x, hit.y, hit.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2.5F, 0.8F);
         level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, hit.x, hit.y + 0.5, hit.z, 2, 1.2, 0.6, 1.2, 0.0);
         level.sendParticles(ParticleTypes.FLAME, hit.x, hit.y + 0.6, hit.z, 24, 2.0 * size, 1.0, 2.0 * size, 0.14);
         level.sendParticles(ParticleTypes.LAVA, hit.x, hit.y + 0.5, hit.z, 12, 1.6 * size, 0.7, 1.6 * size, 0.1);
         level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, hit.x, hit.y + 1.0, hit.z, 12, 1.8 * size, 1.0, 1.8 * size, 0.04);
      }
   }

   private void scorchCrater(ServerLevel level, Vec3 hit, float size) {
      BlockPos center = BlockPos.containing(hit);
      int radius = Math.min(5, Math.max(2, (int)Math.ceil(3.5 * size)));
      List<BlockPos> candidates = new ArrayList();

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dz * dz <= radius * radius) {
               for (int dy = -3; dy <= 1; dy++) {
                  BlockPos pos = center.offset(dx, dy, dz);
                  if (level.hasChunkAt(pos)) {
                     BlockState state = level.getBlockState(pos);
                     if (!state.isAir()
                        && P.isSolidRender(state)
                        && !state.hasBlockEntity()
                        && level.getBlockState(pos.above()).isAir()
                        && !state.is(Blocks.MAGMA_BLOCK)
                        && !state.is(Blocks.BLACKSTONE)) {
                        float speed = state.getDestroySpeed(level, pos);
                        if (!(speed < 0.0F) && !(speed >= 10.0F) && !isProtectedBlock(level, pos, state)) {
                           candidates.add(pos);
                        }
                     }
                  }
               }
            }
         }
      }

      if (!candidates.isEmpty()) {
         RandomSource random = level.getRandom();
         Collections.shuffle(candidates, new Random(random.nextLong()));
         int count = Math.min(candidates.size(), 3 + random.nextInt(4));

         for (int i = 0; i < count; i++) {
            BlockPos pos = (BlockPos)candidates.get(i);
            BlockState replacement = random.nextFloat() < 0.55F ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
            level.setBlock(pos, replacement, 3);
         }

         int fireMax = 4 + random.nextInt(4);
         int fires = 0;

         for (int i = 0; i < candidates.size() && fires < fireMax; i++) {
            BlockPos pos = (BlockPos)candidates.get(i);
            BlockPos above = pos.above();
            if (level.getBlockState(above).isAir()) {
               BlockState fire = Blocks.FIRE.defaultBlockState();
               if (!isProtectedBlock(level, above, fire) && fire.canSurvive(level, above)) {
                  level.setBlock(above, fire, 3);
                  fires++;
               }
            }
         }
      }
   }

   static boolean isProtectedBlock(Level world, BlockPos pos, BlockState block) {
      if (block.getDestroySpeed(world, pos) < 0.0F) {
         return true;
      } else if (SpawnProtection.isSpawnArea(world, pos)) {
         return true;
      } else if (ProtectedChests.BLOCK != null && block.is(ProtectedChests.BLOCK)) {
         return true;
      } else if (RefugeBlocks.protectedBlock(block)) {
         return true;
      } else {
         return RedDisasters.BOMB != null && block.is(RedDisasters.BOMB) ? true : Dungeons.building(world, pos);
      }
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 67600.0;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      return false;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
   }
}
