package ar.hombrosafio.colossus;

import ar.hombrosafio.dungeon.Dungeons;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AmberColossus extends PathfinderMob implements GeoEntity {
   public static final float CHARGE_DAMAGE = 42.0F;
   public static final float SWEEP_DAMAGE = 44.0F;
   public static final float STOMP_DAMAGE = 47.0F;
   public static final float SHARD_DAMAGE = 26.0F;
   private static final EntityDataAccessor<Boolean> FURY = SynchedEntityData.defineId(AmberColossus.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(AmberColossus.class, EntityDataSerializers.INT);
   public static final DataTicket<Boolean> FURY_TICKET = DataTicket.create("hombrosafio_colossus_fury", Boolean.class);
   public static final DataTicket<Integer> ACTION_TICKET = DataTicket.create("hombrosafio_colossus_action", Integer.class);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final Set<UUID> hit = new HashSet();
   private Vec3 committed = Vec3.ZERO;
   private int elapsed;
   private int cooldown;
   private int cycle;
   private boolean deathStarted;

   public AmberColossus(EntityType<? extends AmberColossus> type, Level level) {
      super(type, level);
      this.xpReward = 140;
      this.setPersistenceRequired();
      this.setAction(AmberColossus.Action.EMERGE);
   }

   public static Builder attributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 380.0)
         .add(Attributes.ATTACK_DAMAGE, 44.0)
         .add(Attributes.MOVEMENT_SPEED, 0.27)
         .add(Attributes.ARMOR, 18.0)
         .add(Attributes.ARMOR_TOUGHNESS, 10.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
         .add(Attributes.FOLLOW_RANGE, 40.0)
         .add(Attributes.STEP_HEIGHT, 1.2);
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
      super.defineSynchedData(b);
      b.define(FURY, false);
      b.define(ACTION, 0);
   }

   public boolean enraged() {
      return (Boolean)this.entityData.get(FURY);
   }

   public AmberColossus.Action action() {
      return AmberColossus.Action.values()[Math.clamp(((Integer)this.entityData.get(ACTION)).intValue(), 0, AmberColossus.Action.values().length - 1)];
   }

   public int elapsed() {
      return this.elapsed;
   }

   public boolean exposed() {
      return this.action() == AmberColossus.Action.STAGGER;
   }

   public int cooldown() {
      return this.cooldown;
   }

   private void setAction(AmberColossus.Action action) {
      this.entityData.set(ACTION, action.ordinal());
      this.elapsed = 0;
      this.hit.clear();
   }

   private boolean busy() {
      return this.action() != AmberColossus.Action.IDLE;
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true) {
         public boolean canUse() {
            return !AmberColossus.this.busy() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !AmberColossus.this.busy() && super.canContinueToUse();
         }

         protected void checkAndPerformAttack(LivingEntity target) {
         }
      });
      this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.7) {
         public boolean canUse() {
            return !AmberColossus.this.busy() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !AmberColossus.this.busy() && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 14.0F));
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal(this, IronGolem.class, true));
   }

   public void tick() {
      if (this.level() instanceof ServerLevel && this.isAlive() && this.busy()) {
         if (this.action() == AmberColossus.Action.CHARGE && this.elapsed >= 19 && this.elapsed < 40) {
            this.smash((ServerLevel)this.level(), this.getBoundingBox().inflate(0.25, 0.0, 0.25).expandTowards(this.committed.scale(1.1)), 24);
         }

         this.getNavigation().stop();
         this.setZza(0.0F);
         this.setXxa(0.0F);
         Vec3 velocity = this.getDeltaMovement();
         if (this.action() == AmberColossus.Action.CHARGE && this.elapsed >= 20 && this.elapsed < 40) {
            this.face(this.committed);
            this.setDeltaMovement(this.committed.scale(this.enraged() ? 0.86 : 0.72).add(0.0, this.isNoGravity() ? 0.0 : velocity.y, 0.0));
         } else {
            this.setDeltaMovement(0.0, velocity.y, 0.0);
         }
      }

      super.tick();
      if (this.level() instanceof ServerLevel level && this.isAlive()) {
         if (this.enraged() && this.tickCount % 8 == 0) {
            this.dust(level, this.position().add(0.0, 2.2, 0.0), 2, 0.55);
         }

         if (!this.enraged() && this.getHealth() <= this.getMaxHealth() * 0.5F && this.action() != AmberColossus.Action.EMERGE) {
            this.entityData.set(FURY, true);
            this.setAction(AmberColossus.Action.ROAR);
            this.getNavigation().stop();
            this.play("roar", 1.5F, 0.86F);
         }

         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (!this.busy()) {
            if (this.horizontalCollision && this.getTarget() != null && this.valid(this.getTarget()) && this.tickCount % 10 == 0) {
               this.smash(
                  level,
                  this.getBoundingBox()
                     .inflate(0.25, 0.0, 0.25)
                     .expandTowards(this.getTarget().position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize()),
                  24
               );
            }

            if (!this.isNoAi()) {
               this.decide();
            }
         } else {
            this.elapsed++;
            switch (this.action()) {
               case EMERGE:
                  if (this.elapsed == 1) {
                     this.play("emerge", 1.25F, 0.9F);
                  }

                  if (this.elapsed % 6 == 0) {
                     this.ring(level, 2.2, 8944987, 20);
                  }
                  break;
               case ROAR:
                  if (this.elapsed % 5 == 0) {
                     this.ring(level, 2.0 + this.elapsed * 0.08, 16096549, 20);
                  }
                  break;
               case CHARGE:
                  this.charge(level);
                  break;
               case SWEEP:
                  if (this.elapsed < 23 && this.elapsed % 5 == 0) {
                     this.ring(level, 5.2, 13351305, 24);
                  }

                  if (this.elapsed == 23) {
                     this.play("sweep", 1.3F, 0.9F);
                     this.smash(level, this.getBoundingBox().inflate(1.3, 0.0, 1.3), 24);

                     for (LivingEntity victim : this.victims(level, 5.2, 2.0)) {
                        if (this.horizontal(victim) <= 5.2 + victim.getBbWidth() / 2.0F
                           && Math.abs(victim.getY() - this.getY()) < 2.0
                           && this.hasLineOfSight(victim)) {
                           this.strike(level, victim, 44.0F, 0.95, 0.25);
                        }
                     }
                  }
                  break;
               case STOMP:
                  this.stomp(level);
                  break;
               case VOLLEY:
                  if (this.elapsed != 18 && this.elapsed != 28 && (!this.enraged() || this.elapsed != 38)) {
                     if (this.elapsed < 18 && this.elapsed % 4 == 0) {
                        this.dust(level, this.position().add(this.forward().scale(1.2)).add(0.0, 2.6, 0.0), 5, 0.2);
                     }
                  } else {
                     this.volley(level);
                  }
                  break;
               case STAGGER:
                  if (this.elapsed % 8 == 0) {
                     this.dust(level, this.position().add(0.0, 1.8, 0.0), 6, 0.4);
                  }
            }

            if (this.elapsed >= this.action().duration) {
               AmberColossus.Action finished = this.action();
               this.setAction(AmberColossus.Action.IDLE);
               this.cooldown = finished == AmberColossus.Action.EMERGE ? 20 : (this.enraged() ? 18 : 30);
            }
         }
      }
   }

   private void decide() {
      LivingEntity target = this.getTarget();
      if (target != null && this.valid(target) && this.cooldown <= 0 && this.hasLineOfSight(target)) {
         double distance = this.horizontal(target);
         if (!(distance > 22.0)) {
            if (distance > 6.0) {
               this.startAttack(this.cycle++ % 2 == 0 && this.onGround() ? AmberColossus.Action.CHARGE : AmberColossus.Action.VOLLEY, target);
            } else {
               AmberColossus.Action selected = switch (this.cycle++ % 3) {
                  case 0 -> AmberColossus.Action.SWEEP;
                  case 1 -> AmberColossus.Action.STOMP;
                  default -> distance > 3.0 && this.onGround() ? AmberColossus.Action.CHARGE : AmberColossus.Action.VOLLEY;
               };
               this.startAttack(selected, target);
            }
         }
      }
   }

   public boolean startAttack(AmberColossus.Action action, LivingEntity target) {
      if (this.isAlive()
         && !this.busy()
         && (
            action == AmberColossus.Action.CHARGE
               || action == AmberColossus.Action.SWEEP
               || action == AmberColossus.Action.STOMP
               || action == AmberColossus.Action.VOLLEY
         )) {
         this.setAction(action);
         this.getNavigation().stop();
         if (target != null) {
            this.setTarget(target);
            Vec3 delta = target.position().subtract(this.position());
            this.committed = new Vec3(delta.x, 0.0, delta.z).normalize();
            this.face(this.committed);
         } else {
            this.committed = this.forward();
         }

         this.play(
            action == AmberColossus.Action.CHARGE
               ? "charge"
               : (action == AmberColossus.Action.STOMP ? "stomp" : (action == AmberColossus.Action.SWEEP ? "sweep" : "volley")),
            0.85F,
            0.78F
         );
         return true;
      } else {
         return false;
      }
   }

   private void charge(ServerLevel level) {
      if (this.elapsed < 20) {
         if (this.elapsed % 4 == 0) {
            this.dust(level, this.position().add(this.committed.scale(1.5)).add(0.0, 0.1, 0.0), 5, 0.25);
         }
      } else if (this.elapsed < 40) {
         if (this.isNoAi()) {
            this.move(MoverType.SELF, this.committed.scale(this.enraged() ? 0.86 : 0.72));
         }

         if (this.horizontalCollision) {
            this.fracture(level);
         } else {
            this.dust(level, this.position().add(0.0, 0.15, 0.0), 3, 0.65);
            AABB box = this.getBoundingBox().inflate(0.25, 0.1, 0.25).expandTowards(this.committed.scale(0.5));

            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, box, this::valid)) {
               if (this.committed.dot(victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0)) >= 0.0
                  && this.hasLineOfSight(victim)
                  && this.hit.add(victim.getUUID())) {
                  damage(level, victim, this.damageSources().mobAttack(this), 42.0F + (this.enraged() ? 2 : 0));
                  victim.push(this.committed.x * 1.2, 0.38, this.committed.z * 1.2);
                  this.fracture(level);
                  return;
               }
            }
         }
      }
   }

   private void smash(ServerLevel level, AABB area, int budget) {
      if (!Dungeons.guardian(this) && (Boolean)level.getGameRules().get(GameRules.MOB_GRIEFING)) {
         int removed = 0;

         for (BlockPos pos : BlockPos.betweenClosed(
            BlockPos.containing(area.minX, Math.max(this.getY() + 0.05, area.minY), area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ)
         )) {
            if (removed >= budget) {
               break;
            }

            if (level.hasChunkAt(pos) && level.getWorldBorder().isWithinBounds(pos)) {
               BlockState state = level.getBlockState(pos);
               if (!state.isAir() && state.getFluidState().isEmpty() && !AmberRuins.protectedBlock(level, pos, state) && level.destroyBlock(pos, false, this)) {
                  removed++;
               }
            }
         }
      }
   }

   private void fracture(ServerLevel level) {
      this.play("fracture", 1.2F, 0.85F);
      this.ring(level, 1.8, 16102195, 24);
      this.setAction(AmberColossus.Action.STAGGER);
      this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
   }

   private void stomp(ServerLevel level) {
      if (this.elapsed < 24) {
         if (this.elapsed % 5 == 0) {
            this.ring(level, 2.6, 15248194, 24);
         }
      } else {
         if (this.elapsed == 24) {
            this.play("impact", 1.4F, 0.75F);
            this.smash(level, this.getBoundingBox().inflate(1.6, 0.0, 1.6), 24);
         }

         if (this.elapsed <= 42 && this.elapsed % 2 == 0) {
            double radius = 1.0 + (this.elapsed - 24) * 0.4;
            this.ring(level, radius, this.enraged() ? 16742441 : 14399356, 32);

            for (LivingEntity victim : this.victims(level, radius + 0.9, 2.0)) {
               double distance = this.horizontal(victim);
               double height = victim.getY() - this.getY();
               if (Math.abs(distance - radius) <= 0.9 && height > -0.8 && height < 0.65 && this.hasLineOfSight(victim) && this.hit.add(victim.getUUID())) {
                  this.strike(level, victim, 47.0F, 0.65, 0.4);
               }
            }
         }
      }
   }

   private void volley(ServerLevel level) {
      LivingEntity target = this.getTarget();
      if (target != null && this.valid(target) && this.hasLineOfSight(target) && !(this.horizontal(target) > 24.0)) {
         this.play("volley", 1.1F, this.enraged() ? 1.1F : 1.0F);
         Vec3 origin = this.position().add(this.forward().scale(1.45)).add(0.0, 2.65, 0.0);
         Vec3 aim = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(origin);
         double distance = aim.horizontalDistance();

         for (int i = -(this.enraged() ? 2 : 1); i <= (this.enraged() ? 2 : 1); i++) {
            AmberShard shard = new AmberShard(AmberColossi.SHARD, level);
            shard.setOwner(this);
            shard.setPos(origin);
            Vec3 vector = aim.yRot((float)Math.toRadians(i * 9));
            shard.shoot(vector.x, vector.y, vector.z, 1.1F, 0.0F);
            level.addFreshEntity(shard);
         }
      }
   }

   private List<LivingEntity> victims(ServerLevel level, double radius, double height) {
      return level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius, height, radius), this::valid);
   }

   public boolean valid(LivingEntity entity) {
      return entity != this
         && entity.isAlive()
         && !(entity instanceof AmberColossus)
         && (!Dungeons.guardian(this) || !entity.entityTags().contains("hs_crypt_member"))
         && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity);
   }

   private double horizontal(Entity entity) {
      return Math.hypot(entity.getX() - this.getX(), entity.getZ() - this.getZ());
   }

   private Vec3 forward() {
      return Vec3.directionFromRotation(0.0F, this.getYRot());
   }

   private void face(Vec3 direction) {
      if (!(direction.horizontalDistanceSqr() < 1.0E-4)) {
         float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
         this.setYRot(yaw);
         this.setYBodyRot(yaw);
         this.setYHeadRot(yaw);
      }
   }

   private void strike(ServerLevel level, LivingEntity victim, float amount, double push, double lift) {
      if (damage(level, victim, this.damageSources().mobAttack(this), amount + (this.enraged() ? 2 : 0))) {
         Vec3 vector = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
         victim.push(vector.x * push, lift, vector.z * push);
      }
   }

   public static boolean damage(ServerLevel level, LivingEntity victim, DamageSource source, float raw) {
      if (Dungeons.guardian(source.getEntity())) {
         raw *= 0.78F;
      }

      if (victim instanceof Player && source.scalesWithDifficulty()) {
         if (level.getDifficulty() == Difficulty.HARD) {
            raw *= 0.6666667F;
         } else if (level.getDifficulty() == Difficulty.EASY) {
            raw = (raw - 1.0F) * 2.0F;
         }
      }

      return victim.hurtServer(level, source, raw);
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      if (this.exposed()) {
         amount *= 1.35F;
      } else if (source.getDirectEntity() instanceof AbstractArrow && source.getEntity() != null) {
         Vec3 incoming = source.getDirectEntity().getDeltaMovement().multiply(-1.0, 0.0, -1.0);
         Vec3 from = incoming.lengthSqr() > 1.0E-4
            ? incoming.normalize()
            : source.getEntity().position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
         if (this.forward().dot(from) > 0.45) {
            amount *= 0.25F;
            this.play("fracture", 0.4F, 1.5F);
         }
      }

      boolean hurt = super.hurt(source, amount);
      if (hurt && this.isAlive() && !this.busy()) {
         this.triggerAnim("reaction", "hurt");
      }

      return hurt;
   }

   public boolean doHurtTarget(Entity entity) {
      net.minecraft.server.level.ServerLevel level = ((net.minecraft.server.level.ServerLevel)this.level());
      return entity instanceof LivingEntity living && this.startAttack(AmberColossus.Action.SWEEP, living);
   }

   public float getSecondsToDisableBlocking() {
      return 3.0F;
   }

   private void play(String sound, float volume, float pitch) {
      this.playSound(AmberColossi.sound(sound), volume, pitch);
   }

   private void dust(ServerLevel level, Vec3 pos, int count, double spread) {
      level.sendParticles(ar.hombrosafio.compat.P.polvo(this.enraged() ? 16741671 : 15511090, 0.85F), pos.x, pos.y, pos.z, count, spread, 0.2, spread, 0.02);
   }

   private void ring(ServerLevel level, double radius, int color, int count) {
      for (int i = 0; i < count; i++) {
         double angle = i * Math.PI * 2.0 / count;
         level.sendParticles(
            ar.hombrosafio.compat.P.polvo(color, 0.7F),
            this.getX() + Math.cos(angle) * radius,
            this.getY() + 0.15,
            this.getZ() + Math.sin(angle) * radius,
            1,
            0.0,
            0.02,
            0.0,
            0.0
         );
      }
   }

   protected SoundEvent getAmbientSound() {
      return AmberColossi.sound("idle");
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return AmberColossi.sound("hurt");
   }

   protected SoundEvent getDeathSound() {
      return AmberColossi.sound("death");
   }

   protected void playStepSound(BlockPos pos, BlockState state) {
      this.play("step", 0.8F, 0.9F + this.random.nextFloat() * 0.12F);
   }

   public void die(DamageSource source) {
      if (!this.deathStarted) {
         this.deathStarted = true;
         this.setAction(AmberColossus.Action.DEATH);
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
      out.putBoolean("AmberFury", this.enraged());
      out.putInt("AmberCycle", this.cycle);
      out.putBoolean("AmberDeath", this.deathStarted);
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
      super.readAdditionalSaveData(in$);
      this.entityData.set(FURY, in.getBooleanOr("AmberFury", false));
      this.cycle = Math.max(0, in.getIntOr("AmberCycle", 0));
      this.deathStarted = in.getBooleanOr("AmberDeath", false);
      this.setAction(this.deathStarted ? AmberColossus.Action.DEATH : AmberColossus.Action.IDLE);
      this.cooldown = 20;
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            "body",
            3,
            state -> {
               int id = (Integer)state.getDataOrDefault(ACTION_TICKET, (Integer)this.entityData.get(ACTION));
               AmberColossus.Action action = AmberColossus.Action.values()[Math.clamp(id, 0, AmberColossus.Action.values().length - 1)];
               if (action == AmberColossus.Action.IDLE) {
                  state.setControllerSpeed(state.getDataOrDefault(FURY_TICKET, false) ? 1.15F : 1.0F);
                  return state.setAndContinue(RawAnimation.begin().thenLoop("animation.amber_colossus." + (state.isMoving() ? "walk" : "idle")));
               } else {
                  state.setControllerSpeed(1.0F);
                  return state.setAndContinue(
                     action == AmberColossus.Action.DEATH
                        ? RawAnimation.begin().thenPlayAndHold("animation.amber_colossus.death")
                        : RawAnimation.begin().thenPlay("animation.amber_colossus." + action.clip)
                  );
               }
            }
         )
      );
      controllers.add(
         new AnimationController("reaction", 1, state -> PlayState.STOP)
            .triggerableAnim("hurt", RawAnimation.begin().thenPlay("animation.amber_colossus.hurt"))
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public enum Action {
      IDLE(0, "idle"),
      EMERGE(50, "emerge"),
      ROAR(42, "roar"),
      CHARGE(44, "charge"),
      SWEEP(38, "tail_sweep"),
      STOMP(52, "stomp"),
      VOLLEY(48, "volley"),
      STAGGER(36, "stagger"),
      DEATH(44, "death");

      public final int duration;
      public final String clip;

      Action(int duration, String clip) {
         this.duration = duration;
         this.clip = clip;
      }
   }
}
