package ar.hombrosafio.gleba;

import ar.hombrosafio.auth.AuthManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GlebaDevourer extends PathfinderMob {
   public static final float MELEE_DAMAGE = 30.0F;
   public static final float BLOOD_DAMAGE = 24.0F;
   public static final float GRAB_DAMAGE = 18.0F;
   public static final int ESCAPE_PRESSES = 40;
   public static final double BLOOD_RADIUS = 3.0;
   private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(GlebaDevourer.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ELAPSED = SynchedEntityData.defineId(GlebaDevourer.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> FURY = SynchedEntityData.defineId(GlebaDevourer.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(GlebaDevourer.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> LIFT_BASE = SynchedEntityData.defineId(GlebaDevourer.class, EntityDataSerializers.FLOAT);
   private final Set<UUID> hit = new HashSet();
   private final List<Vec3> marks = new ArrayList();
   private Vec3 committed = Vec3.ZERO;
   private int elapsed;
   private int cooldown;
   private int cycle;
   private boolean dying;
   private UUID grabSession;
   private int escapePresses;
   private int escapeSequence;
   private boolean escapeHeld;
   private long lastEscapeTick = Long.MIN_VALUE;

   public GlebaDevourer(EntityType<? extends GlebaDevourer> type, Level level) {
      super(type, level);
      this.xpReward = 160;
      this.setPersistenceRequired();
      this.setAction(GlebaDevourer.Action.EMERGE);
   }

   public static Builder attributes() {
      return Monster.createMonsterAttributes()
         .add(Attributes.MAX_HEALTH, 800.0)
         .add(Attributes.ATTACK_DAMAGE, 30.0)
         .add(Attributes.MOVEMENT_SPEED, 0.26)
         .add(Attributes.ARMOR, 10.0)
         .add(Attributes.ARMOR_TOUGHNESS, 4.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
         .add(Attributes.ATTACK_KNOCKBACK, 1.5)
         .add(Attributes.FOLLOW_RANGE, 36.0)
         .add(Attributes.STEP_HEIGHT, 1.2);
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
      super.defineSynchedData(b);
      b.define(ACTION, 0);
      b.define(ELAPSED, 0);
      b.define(FURY, false);
      b.define(HELD, -1);
      b.define(LIFT_BASE, 0.0F);
   }

   public GlebaDevourer.Action action() {
      return GlebaDevourer.Action.values()[Math.clamp(((Integer)this.entityData.get(ACTION)).intValue(), 0, GlebaDevourer.Action.values().length - 1)];
   }

   public int actionTicks() {
      return this.level().isClientSide() ? (Integer)this.entityData.get(ELAPSED) : this.elapsed;
   }

   public boolean enraged() {
      return (Boolean)this.entityData.get(FURY);
   }

   public static boolean isHeld(Player player) {
      return player.getVehicle() instanceof GlebaDevourer boss && boss.action() == GlebaDevourer.Action.GRAB;
   }

   public int heldEntityId() {
      return (Integer)this.entityData.get(HELD);
   }

   public UUID grabSession() {
      return this.grabSession;
   }

   public int escapePresses() {
      return this.escapePresses;
   }

   public List<Vec3> bloodMarks() {
      return List.copyOf(this.marks);
   }

   private boolean busy() {
      return this.action() != GlebaDevourer.Action.IDLE;
   }

   private void setAction(GlebaDevourer.Action value) {
      if (value != GlebaDevourer.Action.GRAB && (Integer)this.entityData.get(HELD) >= 0) {
         this.releaseGrab();
      }

      this.entityData.set(ACTION, value.ordinal());
      this.entityData.set(ELAPSED, 0);
      this.elapsed = 0;
      this.hit.clear();
      this.marks.clear();
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.05, true) {
         public boolean canUse() {
            return !GlebaDevourer.this.busy() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !GlebaDevourer.this.busy() && super.canContinueToUse();
         }

         protected void checkAndPerformAttack(LivingEntity target) {
         }
      });
      this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.65) {
         public boolean canUse() {
            return !GlebaDevourer.this.busy() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !GlebaDevourer.this.busy() && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 18.0F));
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
         public boolean canUse() {
            return GlebaDevourer.this.getLastHurtByMob() != null && GlebaDevourer.this.valid(GlebaDevourer.this.getLastHurtByMob()) && super.canUse();
         }
      });
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal(this, IronGolem.class, true));
   }

   public void tick() {
      if (this.level() instanceof ServerLevel && this.isAlive() && this.busy()) {
         this.getNavigation().stop();
         this.setZza(0.0F);
         this.setXxa(0.0F);
         double y = this.getDeltaMovement().y;
         if (this.action() == GlebaDevourer.Action.GRAB) {
            this.face(this.committed);
         }

         if (this.action() == GlebaDevourer.Action.CHARGE && this.elapsed >= 20 && this.elapsed < 43) {
            this.face(this.committed);
            this.setDeltaMovement(this.committed.scale(this.enraged() ? 0.85 : 0.65).add(0.0, y, 0.0));
         } else {
            this.setDeltaMovement(0.0, y, 0.0);
         }
      }

      super.tick();
      if (this.level() instanceof ServerLevel level && this.isAlive()) {
         if (this.action() != GlebaDevourer.Action.GRAB && this.isVehicle()) {
            this.ejectPassengers();
         }

         if (!this.enraged()
            && this.getHealth() <= this.getMaxHealth() * 0.5F
            && this.action() != GlebaDevourer.Action.EMERGE
            && this.action() != GlebaDevourer.Action.GRAB) {
            this.entityData.set(FURY, true);
            this.setAction(GlebaDevourer.Action.ROAR);
            this.playSound(GlebaSounds.of(this, "roar"), 1.8F, 1.0F);
         }

         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (!this.busy()) {
            if (!this.isNoAi()) {
               this.decide();
            }
         } else {
            this.elapsed++;
            if (this.elapsed % 2 == 0) {
               this.entityData.set(ELAPSED, this.elapsed);
            }

            switch (this.action()) {
               case EMERGE:
                  if (this.elapsed == 1) {
                     this.playSound(GlebaSounds.of(this, "idle"), 2.0F, 1.0F);
                  }

                  if (this.elapsed % 5 == 0) {
                     ring(level, this.position(), 2.1, 14138489, 20);
                  }
                  break;
               case ROAR:
                  if (this.elapsed % 4 == 0) {
                     ring(level, this.position(), 2.0 + this.elapsed * 0.09, 10428741, 28);
                     this.playSound(GlebaSounds.of(this, "heartbeat"), 0.75F, 1.0F);
                  }
                  break;
               case SWIPE:
                  if (this.elapsed < 18 && this.elapsed % 4 == 0) {
                     ring(level, this.position(), 4.5, 11874120, 26);
                  }

                  if (this.elapsed == 18) {
                     this.playSound(GlebaSounds.of(this, "attack"), 1.6F, 1.0F);

                     for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.5, 1.0, 4.5), this::valid)) {
                        Vec3 direction = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
                        if (direction.horizontalDistance() <= 4.5
                           && Math.abs(victim.getY() - this.getY()) < 2.5
                           && this.forward().dot(direction.normalize()) >= -0.1
                           && this.hasLineOfSight(victim)) {
                           this.strike(level, victim, 30.0F, 1.0, 0.3);
                        }
                     }
                  }
                  break;
               case CHARGE:
                  this.charge(level);
                  break;
               case SPILL:
                  this.spill(level);
                  break;
               case GRAB:
                  this.grab(level);
                  break;
               case STAGGER:
                  if (this.elapsed % 6 == 0) {
                     particles(level, this.position().add(0.0, 2.0, 0.0), 14993284, 7, 0.6);
                  }
            }

            if (this.action() != GlebaDevourer.Action.GRAB && this.elapsed >= this.action().duration) {
               this.setAction(GlebaDevourer.Action.IDLE);
               this.cooldown = this.enraged() ? 22 : 36;
            }
         }
      }
   }

   private void decide() {
      LivingEntity target = this.getTarget();
      if (this.cooldown <= 0 && target != null && this.valid(target) && this.hasLineOfSight(target)) {
         double distance = target.position().subtract(this.position()).horizontalDistance();
         if (!(distance > 26.0)) {
            int choice = this.cycle++;
            GlebaDevourer.Action next = distance <= 4.5
               ? (
                  distance <= 3.6 && target instanceof ServerPlayer && !target.isPassenger() && choice % 4 == 1
                     ? GlebaDevourer.Action.GRAB
                     : (choice % 4 == 3 ? GlebaDevourer.Action.SPILL : GlebaDevourer.Action.SWIPE)
               )
               : (choice % 2 == 0 && this.onGround() ? GlebaDevourer.Action.CHARGE : GlebaDevourer.Action.SPILL);
            this.startAttack(next, target);
         }
      }
   }

   public boolean startAttack(GlebaDevourer.Action value, LivingEntity target) {
      if (this.isAlive()
         && !this.busy()
         && (
            value == GlebaDevourer.Action.SWIPE
               || value == GlebaDevourer.Action.CHARGE
               || value == GlebaDevourer.Action.SPILL
               || value == GlebaDevourer.Action.GRAB
         )) {
         if (target != null && !this.valid(target)) {
            return false;
         }

         if (value != GlebaDevourer.Action.GRAB || target instanceof ServerPlayer && !target.isPassenger()) {
            this.setAction(value);
            this.getNavigation().stop();
            if (target != null) {
               this.setTarget(target);
            }

            this.committed = target == null ? this.forward() : target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
            this.face(this.committed);
            if (value == GlebaDevourer.Action.SPILL && this.level() instanceof ServerLevel level) {
               ArrayList<LivingEntity> victims = new ArrayList(
                  level.players().stream().filter(this::valid).filter(p -> p.distanceToSqr(this) <= 676.0 && this.hasLineOfSight(p)).toList()
               );
               victims.sort(Comparator.comparingDouble(v -> v.distanceToSqr(this)));
               if (victims.isEmpty() && target != null) {
                  victims.add(target);
               }

               for (LivingEntity victim : victims.subList(0, Math.min(6, victims.size()))) {
                  double x = victim.getX() + (this.random.nextDouble() - 0.5) * 1.5;
                  double z = victim.getZ() + (this.random.nextDouble() - 0.5) * 1.5;
                  BlockPos floor = BlockPos.containing(x, victim.getY(), z);

                  for (int depth = 0; depth < 5 && level.getBlockState(floor.below()).isAir(); depth++) {
                     floor = floor.below();
                  }

                  this.marks.add(new Vec3(x, floor.getY() + 0.08, z));
               }

               for (Vec3 mark : this.marks) {
                  ring(level, mark, 3.0, 15942245, 28);
               }
            }

            this.playSound(GlebaSounds.of(this, value == GlebaDevourer.Action.SPILL ? "spill" : "roar"), 1.2F, 1.0F);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void grab(ServerLevel level) {
      if (this.elapsed == 12
         && this.getTarget() instanceof ServerPlayer player
         && this.valid(player)
         && !player.isPassenger()
         && player.distanceToSqr(this) <= 14.44
         && this.hasLineOfSight(player)) {
         this.entityData.set(LIFT_BASE, (float)Math.max(0.0, player.getY() - this.getY()));
         if (player.startRiding(this, true, true)) {
            this.entityData.set(HELD, player.getId());
            player.setLastClientInput(Input.EMPTY);
            player.setShiftKeyDown(false);
            player.resetFallDistance();
            this.positionRider(player);
            this.grabSession = UUID.randomUUID();
            this.escapePresses = 0;
            this.escapeSequence = 0;
            this.escapeHeld = false;
            this.lastEscapeTick = Long.MIN_VALUE;
            this.sendGrab(player, true);
            this.playSound(GlebaSounds.of(this, "attack"), 1.6F, 1.0F);
         }
      }

      if (this.elapsed > 12 && (Integer)this.entityData.get(HELD) < 0) {
         if (this.elapsed >= 32) {
            this.setAction(GlebaDevourer.Action.STAGGER);
         }
      } else {
         if ((Integer)this.entityData.get(HELD) >= 0) {
            if (!(level.getEntity((Integer)this.entityData.get(HELD)) instanceof ServerPlayer player) || !this.valid(player) || player.getVehicle() != this) {
               this.releaseGrab();
               this.setAction(GlebaDevourer.Action.STAGGER);
               return;
            }

            player.resetFallDistance();
            if (this.elapsed >= 40 && (this.elapsed - 40) % 25 == 0) {
               player.hurtServer(level, this.damageSources().mobAttack(this), 18.0F);
               this.playSound(GlebaSounds.of(this, "grab"), 1.1F, 1.0F);
               particles(level, player.position().add(0.0, 0.9, 0.0), 10953794, 16, 0.3);
               if (!player.isAlive()) {
                  this.releaseGrab();
                  this.setAction(GlebaDevourer.Action.STAGGER);
                  return;
               }
            }
         }
      }
   }

   public Vec3 getPassengerRidingPosition(Entity passenger) {
      float progress = Math.clamp((this.actionTicks() - 12) / 18.0F, 0.0F, 1.0F);
      double start = ((Float)this.entityData.get(LIFT_BASE)).floatValue();
      double end = Math.max(0.5, this.getEyeHeight() - passenger.getEyeHeight());
      return this.position().add(this.forward().scale(2.15)).add(0.0, start + (end - start) * progress, 0.0).add(passenger.getVehicleAttachmentPoint(this));
   }

   protected boolean canAddPassenger(Entity passenger) {
      return this.action() == GlebaDevourer.Action.GRAB && passenger instanceof ServerPlayer && this.getPassengers().isEmpty();
   }

   public boolean showVehicleHealth() {
      return false;
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      return passenger.position();
   }

   protected void removePassenger(Entity passenger) {
      super.removePassenger(passenger);
      if (!this.level().isClientSide() && (Integer)this.entityData.get(HELD) == passenger.getId()) {
         if (passenger instanceof ServerPlayer player) {
            this.sendGrab(player, false);
         }

         this.grabSession = null;
         this.entityData.set(HELD, -1);
         if (this.isAlive() && this.action() == GlebaDevourer.Action.GRAB) {
            this.setAction(GlebaDevourer.Action.STAGGER);
         }
      }
   }

   public void releaseGrab() {
      int id = (Integer)this.entityData.get(HELD);
      this.entityData.set(HELD, -1);

      for (Entity passenger : List.copyOf(this.getPassengers())) {
         if (passenger.getId() == id) {
            if (passenger instanceof ServerPlayer player) {
               this.sendGrab(player, false);
            }

            passenger.resetFallDistance();
            passenger.stopRiding();
         }
      }

      this.grabSession = null;
   }

   public void pressEscape(ServerPlayer player, DevourerEscapePayload packet) {
      if (player.getVehicle() == this
         && (Integer)this.entityData.get(HELD) == player.getId()
         && this.grabSession != null
         && this.grabSession.equals(packet.session())
         && AuthManager.getInstance().isAuthenticated(player)
         && packet.sequence() == this.escapeSequence + 1) {
         this.escapeSequence = packet.sequence();
         if (!packet.down()) {
            this.escapeHeld = false;
         } else if (!this.escapeHeld) {
            this.escapeHeld = true;
            long tick = this.level().getGameTime();
            if (tick > this.lastEscapeTick) {
               this.lastEscapeTick = tick;
               if (++this.escapePresses >= 40) {
                  this.releaseGrab();
                  this.setAction(GlebaDevourer.Action.STAGGER);
               } else {
                  this.sendGrab(player, true);
               }
            }
         }
      }
   }

   private void sendGrab(ServerPlayer player, boolean active) {
      if (this.grabSession != null && ServerPlayNetworking.canSend(player, DevourerGrabPayload.TYPE)) {
         ServerPlayNetworking.send(player, new DevourerGrabPayload(this.grabSession, this.escapePresses, active));
      }
   }

   private void charge(ServerLevel level) {
      if (this.elapsed < 20) {
         if (this.elapsed % 4 == 0) {
            particles(level, this.position().add(this.committed.scale(2.0)).add(0.0, 0.2, 0.0), 14334329, 7, 0.35);
         }
      } else if (this.elapsed < 43) {
         if (this.isNoAi()) {
            this.move(MoverType.SELF, this.committed.scale(this.enraged() ? 0.85 : 0.65));
         }

         if (this.horizontalCollision) {
            this.setAction(GlebaDevourer.Action.STAGGER);
            this.playSound(GlebaSounds.of(this, "impact"), 1.5F, 1.0F);
         } else {
            for (LivingEntity victim : level.getEntitiesOfClass(
               LivingEntity.class, this.getBoundingBox().inflate(0.3, 0.2, 0.3).expandTowards(this.committed.scale(0.7)), this::valid
            )) {
               if (this.hit.add(victim.getUUID()) && this.hasLineOfSight(victim)) {
                  this.strike(level, victim, 30.0F, 1.6, 0.4);
               }
            }

            if (this.elapsed % 3 == 0) {
               particles(level, this.position().add(0.0, 0.3, 0.0), 10953794, 4, 0.8);
            }
         }
      }
   }

   private void spill(ServerLevel level) {
      if (this.elapsed <= 30) {
         if (this.elapsed % 4 == 0) {
            for (Vec3 mark : this.marks) {
               ring(level, mark, 3.0, 15942245, 28);
            }
         }

         if (this.elapsed >= 6 && this.elapsed <= 28 && this.elapsed % 2 == 0) {
            double t = (this.elapsed - 6) / 22.0;
            Vec3 mouth = this.position().add(this.forward().scale(1.2)).add(0.0, 2.9, 0.0);

            for (Vec3 mark : this.marks) {
               Vec3 arc = mouth.lerp(mark, t).add(0.0, Math.sin(t * Math.PI) * 3.0, 0.0);
               particles(level, arc, 11869765, 3, 0.12);
            }
         }
      }

      if (this.elapsed == 30) {
         for (Vec3 mark : this.marks) {
            particles(level, mark.add(0.0, 0.45, 0.0), 12330319, 32, 1.4);
            level.playSound(null, mark.x, mark.y, mark.z, GlebaSounds.of(this, "impact"), SoundSource.HOSTILE, 1.5F, 1.0F);

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(mark.add(-3.0, -1.5, -3.0), mark.add(3.0, 3.0, 3.0)), this::valid)) {
               if (victim.position().subtract(mark).horizontalDistance() <= 3.0
                  && this.hit.add(victim.getUUID())
                  && this.hasLineOfSight(victim)
                  && this.strike(level, victim, 24.0F, 0.45, 0.15)) {
                  victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0));
               }
            }
         }
      }
   }

   public boolean valid(LivingEntity entity) {
      return entity != this
         && entity.isAlive()
         && (entity instanceof Player || entity instanceof IronGolem)
         && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity);
   }

   private boolean strike(ServerLevel level, LivingEntity victim, float damage, double strength, double lift) {
      if (!victim.hurtServer(level, this.damageSources().mobAttack(this), damage)) {
         return false;
      }

      Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
      victim.push(away.x * strength, lift, away.z * strength);
      return true;
   }

   private Vec3 forward() {
      return Vec3.directionFromRotation(0.0F, this.getYRot());
   }

   private void face(Vec3 vector) {
      if (!(vector.horizontalDistanceSqr() < 1.0E-4)) {
         float yaw = (float)Math.toDegrees(Math.atan2(-vector.x, vector.z));
         this.setYRot(yaw);
         this.setYBodyRot(yaw);
         this.setYHeadRot(yaw);
      }
   }

   private static void particles(ServerLevel level, Vec3 pos, int color, int count, double spread) {
      level.sendParticles(ar.hombrosafio.compat.P.polvo(color, 0.85F), pos.x, pos.y, pos.z, count, spread, 0.18, spread, 0.01);
   }

   private static void ring(ServerLevel level, Vec3 pos, double radius, int color, int count) {
      for (int i = 0; i < count; i++) {
         double a = i * Math.PI * 2.0 / count;
         particles(level, pos.add(Math.cos(a) * radius, 0.08, Math.sin(a) * radius), color, 1, 0.0);
      }
   }

   public boolean doHurtTarget(Entity entity) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
      return entity instanceof LivingEntity target && this.startAttack(GlebaDevourer.Action.SWIPE, target);
   }

   public float getSecondsToDisableBlocking() {
      return 3.0F;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      return super.hurt(source, this.action() == GlebaDevourer.Action.STAGGER ? amount * 1.25F : amount);
   }

   protected SoundEvent getAmbientSound() {
      return GlebaSounds.of(this, "idle");
   }

   public int getAmbientSoundInterval() {
      return 260;
   }

   public SoundSource getSoundSource() {
      return SoundSource.HOSTILE;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return GlebaSounds.of(this, "hurt");
   }

   protected SoundEvent getDeathSound() {
      return GlebaSounds.of(this, "death");
   }

   protected void playStepSound(BlockPos p, BlockState state) {
      this.playSound(GlebaSounds.of(this, "step"), 0.8F, 1.0F);
   }

   public void die(DamageSource source) {
      if (!this.dying) {
         this.dying = true;
         this.setAction(GlebaDevourer.Action.DEATH);
         super.die(source);
      }
   }

   protected void tickDeath() {
      if (++this.deathTime >= 44 && this.level() instanceof ServerLevel) {
         this.remove(RemovalReason.KILLED);
      }
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out$) {
      ValueOutput out = new ValueOutput(out$, this.registryAccess());
      super.addAdditionalSaveData(out$);
      out.putBoolean("GlebaFury", this.enraged());
      out.putInt("GlebaCycle", this.cycle);
      out.putBoolean("GlebaDying", this.dying);
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
      super.readAdditionalSaveData(in$);
      this.entityData.set(FURY, in.getBooleanOr("GlebaFury", false));
      this.cycle = Math.max(0, in.getIntOr("GlebaCycle", 0));
      this.dying = in.getBooleanOr("GlebaDying", false);
      this.setAction(this.dying ? GlebaDevourer.Action.DEATH : GlebaDevourer.Action.IDLE);
      this.cooldown = 30;
   }

   public enum Action {
      IDLE(0),
      EMERGE(40),
      ROAR(36),
      SWIPE(34),
      CHARGE(52),
      SPILL(54),
      GRAB(0),
      STAGGER(32),
      DEATH(44);

      public final int duration;

      Action(int duration) {
         this.duration = duration;
      }
   }
}
