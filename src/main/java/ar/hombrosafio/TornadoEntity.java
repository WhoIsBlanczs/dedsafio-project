package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TornadoEntity extends Entity {
   public static final float HEIGHT = 64.0F;
   public static final float BASE_RADIUS = 4.0F;
   public static final float TOP_RADIUS = 18.0F;
   public static final double PULL_RADIUS = 32.0;
   public static final double CORE_RADIUS = 6.5;
   public static final int BREAK_RADIUS = 9;
   public static final int MAX_BLOCKS_PER_CYCLE = 12;
   private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> SEED = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> INTENSITY = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.FLOAT);
   private double moveAngle;
   private int idleTicks;
   private boolean manual;

   public TornadoEntity(EntityType<? extends TornadoEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public TornadoEntity(Level level, Vec3 pos, float scale, float seed) {
      this(TornadoEvent.TYPE, level);
      this.entityData.set(SCALE, Mth.clamp(scale, 0.6F, 2.0F));
      this.entityData.set(SEED, seed);
      this.entityData.set(INTENSITY, 0.05F);
      this.moveAngle = level.getRandom().nextDouble() * Math.PI * 2.0;
      this.setPos(pos);
   }

   public TornadoEntity markManual() {
      this.manual = true;
      return this;
   }

   public boolean isManual() {
      return this.manual;
   }

   private final ar.hombrosafio.compat.Interpolador interpolacion = new ar.hombrosafio.compat.Interpolador(this, 3);

   public void lerpTo(double x, double y, double z, float yr, float xr, int pasos) {
      this.interpolacion.objetivo(x, y, z, yr, xr);
   }

   protected void defineSynchedData(Builder b) {
      b.define(SCALE, 1.0F);
      b.define(SEED, 0.0F);
      b.define(INTENSITY, 0.0F);
   }

   public float tornadoScale() {
      return (Float)this.entityData.get(SCALE);
   }

   public float seed() {
      return (Float)this.entityData.get(SEED);
   }

   public float intensity() {
      return (Float)this.entityData.get(INTENSITY);
   }

   public void setFullIntensityForTest() {
      this.entityData.set(INTENSITY, 1.0F);
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide()) {
         this.interpolacion.interpolate();
         this.spawnBaseParticles();
      } else {
         ServerLevel serverLevel = (ServerLevel)this.level();
         float curIntensity = this.intensity();
         if (curIntensity < 1.0F) {
            this.entityData.set(INTENSITY, Math.min(1.0F, curIntensity + 0.025F));
         }

         boolean keepAlive = this.manual ? this.hasNearbyObserver(serverLevel, 160.0) : this.findNearestEligible(serverLevel, 160.0) != null;
         if (!keepAlive) {
            if (++this.idleTicks >= 200) {
               this.discard();
               return;
            }
         } else {
            this.idleTicks = 0;
         }

         ServerPlayer target = this.findNearestEligible(serverLevel, 140.0);
         if (target != null) {
            double desired = Math.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) + Math.sin(this.tickCount * 0.05 + this.seed()) * 0.35;
            double delta = Mth.wrapDegrees(Math.toDegrees(desired - this.moveAngle));
            this.moveAngle = this.moveAngle + Math.toRadians(Mth.clamp(delta, -2.3, 2.3));
         } else {
            this.moveAngle = this.moveAngle + Math.sin(this.tickCount * 0.03 + this.seed()) * 0.025;
         }

         double speed = 0.22;
         double nextX = this.getX() + Math.cos(this.moveAngle) * speed;
         double nextZ = this.getZ() + Math.sin(this.moveAngle) * speed;
         BlockPos nextCol = BlockPos.containing(nextX, this.getY(), nextZ);
         if (serverLevel.hasChunkAt(nextCol) && serverLevel.getWorldBorder().isWithinBounds(nextCol)) {
            if (SpawnProtection.isSpawnArea(serverLevel, nextCol)) {
               BlockPos spawn = P.getRespawnData(serverLevel).pos();
               this.moveAngle = Math.atan2(this.getZ() - spawn.getZ(), this.getX() - spawn.getX());
               nextX = this.getX() + Math.cos(this.moveAngle) * speed;
               nextZ = this.getZ() + Math.sin(this.moveAngle) * speed;
               nextCol = BlockPos.containing(nextX, this.getY(), nextZ);
            }

            if (serverLevel.hasChunkAt(nextCol) && serverLevel.getWorldBorder().isWithinBounds(nextCol)) {
               int groundY = Math.clamp(
                  serverLevel.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, nextCol.getX(), nextCol.getZ()), P.getMinY(serverLevel) + 1, P.getMaxY(serverLevel) - 2
               );
               double nextY = Mth.lerp(0.25, this.getY(), groundY);
               this.setPos(nextX, nextY, nextZ);
            }
         }

         this.pullEntities(serverLevel);
         if (this.tickCount % 3 == 0) {
            this.shredBlocks(serverLevel);
         }

         if (this.tickCount % 22 == 0) {
            serverLevel.playSound(
               null, this.getX(), this.getY() + 6.0, this.getZ(), (SoundEvent)SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.WEATHER, 2.2F, 0.45F
            );
         }

         if (this.tickCount % 90 == 0) {
            serverLevel.playSound(null, this.getX(), this.getY() + 24.0, this.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.4F, 0.7F);
         }
      }
   }

   private boolean hasNearbyObserver(ServerLevel level, double maxDist) {
      double maxSq = maxDist * maxDist;

      for (ServerPlayer player : level.players()) {
         if (player.isAlive() && !player.hasDisconnected() && player.distanceToSqr(this) < maxSq) {
            return true;
         }
      }

      return false;
   }

   private ServerPlayer findNearestEligible(ServerLevel level, double maxDist) {
      ServerPlayer best = null;
      double bestSq = maxDist * maxDist;

      for (ServerPlayer player : level.players()) {
         if (TornadoEvent.eligible(player) && !SpawnProtection.isSpawnArea(level, player.blockPosition())) {
            double dSq = player.distanceToSqr(this);
            if (dSq < bestSq) {
               bestSq = dSq;
               best = player;
            }
         }
      }

      return best;
   }

   private void pullEntities(ServerLevel level) {
      double scale = this.tornadoScale();
      double pullR = 32.0 * scale;
      double coreR = 6.5 * scale;
      double height = 64.0 * scale;
      AABB box = new AABB(this.getX() - pullR, this.getY() - 4.0, this.getZ() - pullR, this.getX() + pullR, this.getY() + height, this.getZ() + pullR);
      boolean doCoreDamage = this.tickCount % 12 == 0;
      DamageSource tornadoDamage = doCoreDamage
         ? new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(TornadoEvent.DAMAGE_TYPE))
         : null;

      for (Entity entity : level.getEntities(this, box, e -> (e instanceof LivingEntity || e instanceof ItemEntity) && e.isAlive())) {
         if (!entity.isSpectator() && !(entity instanceof ServerPlayer sp && !TornadoEvent.eligible(sp))) {
            double dx = this.getX() - entity.getX();
            double dz = this.getZ() - entity.getZ();
            double dist = Math.hypot(dx, dz);
            if (!(dist > pullR)) {
               double dirX = dist > 1.0E-4 ? dx / dist : 1.0;
               double dirZ = dist > 1.0E-4 ? dz / dist : 0.0;
               double falloff = 1.0 - dist / pullR;
               double inward = 0.08 + 0.32 * falloff * falloff;
               double tangent = 0.06 + 0.24 * falloff;
               double vx = dirX * inward - dirZ * tangent;
               double vz = dirZ * inward + dirX * tangent;
               double vy = 0.0;
               double dy = entity.getY() - this.getY();
               if (dist < coreR) {
                  if (dy > 26.0) {
                     vx = -dirX * 0.48 - dirZ * 0.35;
                     vz = -dirZ * 0.48 + dirX * 0.35;
                     vy = 0.06;
                     entity.fallDistance = (float)(Math.min(entity.fallDistance, 14.0));
                  } else {
                     double heightRatio = Mth.clamp(dy / 32.0, 0.0, 1.0);
                     vy = 0.14 + 0.18 * (1.0 - heightRatio);
                     entity.fallDistance = (float)(Math.min(entity.fallDistance, 4.0));
                  }
               }

               Vec3 nextVel = entity.getDeltaMovement().add(vx, vy, vz);
               if (nextVel.lengthSqr() > 2.1025) {
                  nextVel = nextVel.normalize().scale(1.45);
               }

               entity.setDeltaMovement(nextVel);
               entity.hasImpulse = true;
               if (entity instanceof ServerPlayer sp) {
                  sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
               }

               if (doCoreDamage && entity instanceof LivingEntity living && dist < coreR && dy <= 34.0) {
                  P.hurtServer(living, level, tornadoDamage, 3.5F);
               }
            }
         }
      }
   }

   private void shredBlocks(ServerLevel level) {
      RandomSource random = level.getRandom();
      BlockPos base = this.blockPosition();
      int broken = 0;

      for (int attempt = 0; attempt < 36 && broken < 12; attempt++) {
         double angle = random.nextDouble() * Math.PI * 2.0;
         double r = 1.5 + random.nextDouble() * 7.5;
         int dy = random.nextInt(15);
         int bx = base.getX() + Mth.floor(Math.cos(angle) * r);
         int by = base.getY() + dy;
         int bz = base.getZ() + Mth.floor(Math.sin(angle) * r);
         BlockPos pos = new BlockPos(bx, by, bz);
         if (level.hasChunkAt(pos) && !level.isOutsideBuildHeight(pos)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity()) {
               float speed = state.getDestroySpeed(level, pos);
               if (!(speed < 0.0F) && !(speed >= 12.0F) && !MeteorEntity.isProtectedBlock(level, pos, state)) {
                  level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                  broken++;
               }
            }
         }
      }
   }

   private void spawnBaseParticles() {
      RandomSource random = this.level().getRandom();
      float scale = this.tornadoScale();

      for (int i = 0; i < 2; i++) {
         double angle = this.tickCount * 0.35 + i * Math.PI + random.nextDouble() * 0.8;
         double r = (2.5 + random.nextDouble() * 4.5) * scale;
         double px = this.getX() + Math.cos(angle) * r;
         double pz = this.getZ() + Math.sin(angle) * r;
         double py = this.getY() + 0.4 + random.nextDouble() * 2.5;
         double vx = -Math.sin(angle) * 0.28;
         double vz = Math.cos(angle) * 0.28;
         this.level().addParticle(i == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD, px, py, pz, vx, 0.14, vz);
      }
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 102400.0;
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
