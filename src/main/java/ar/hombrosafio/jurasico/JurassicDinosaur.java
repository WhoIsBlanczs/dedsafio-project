package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import ar.hombrosafio.dungeon.DungeonMobs;
import ar.hombrosafio.jurasico.DinosaurDimensions.Profile;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class JurassicDinosaur extends PathfinderMob implements GeoEntity, RangedAttackMob {
   public static final float MINION_DAMAGE = QueenHazard.ancestralDamage(6.0F);
   private static final EntityDataAccessor<Boolean> CHASING = SynchedEntityData.defineId(JurassicDinosaur.class, EntityDataSerializers.BOOLEAN);
   public static final DataTicket<Boolean> CHASING_ANIMATION = P.create("hombrosafio_dinosaur_chasing", Boolean.class);
   public static final DataTicket<Float> MOTION_RATE_ANIMATION = P.create("hombrosafio_dinosaur_motion_rate", Float.class);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private int poopTimer;
   private int queuedDung;
   private int flyAttackCooldown;
   private int meleeWindup;
   private int meleeTarget;
   private int shotWindup;
   private int shotTarget;
   private Player flyTarget;
   private int nextFlyTargetCheck;
   private int nextIdlePlayerCheck;
   private boolean idlePlayerNearby;
   private String cachedSpecies;
   private Profile cachedDimensions;

   public JurassicDinosaur(EntityType<? extends JurassicDinosaur> type, Level l) {
      super(type, l);
      this.xpReward = 8;
      if (this.species().equals("ancient_mosquito")) {
         this.setNoGravity(true);
      }
   }

   public void setTarget(LivingEntity target) {
      super.setTarget(target instanceof CarnivorousQueen ? null : target);
   }

   public boolean canAttack(LivingEntity target) {
      return !(target instanceof CarnivorousQueen) && super.canAttack(target);
   }

   public String species() {
      if (this.cachedSpecies == null) {
         this.cachedSpecies = JurassicEntities.name(this);
      }

      return this.cachedSpecies;
   }

   protected AABB makeBoundingBox() {
      Vec3 pos = this.position();
      if (this.cachedDimensions == null) {
         this.cachedDimensions = DinosaurDimensions.profile(this.species());
      }

      return this.cachedDimensions == null ? super.makeBoundingBox() : this.cachedDimensions.box(this, pos);
   }

   public void setYBodyRot(float yaw) {
      super.setYBodyRot(yaw);
      this.setBoundingBox(this.makeBoundingBox(this.position()));
   }

   public boolean isChasing() {
      return (Boolean)this.entityData.get(CHASING);
   }

   protected void defineSynchedData(Builder builder) {
      super.defineSynchedData(builder);
      builder.define(CHASING, false);
   }

   protected void registerGoals() {
      String s = this.species();
      this.goalSelector.addGoal(0, new FloatGoal(this));
      if (s.equals("titanodon")) {
         this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, false) {
            protected void checkAndPerformAttack(LivingEntity target) {
               if (this.canPerformAttack(target)) {
                  this.resetAttackCooldown();
                  JurassicDinosaur.this.beginMeleeAttack(target);
               }
            }
         });
         this.goalSelector.addGoal(2, new JurassicDinosaur.HerdFollowGoal());
         this.goalSelector.addGoal(3, new JurassicDinosaur.IdleStrollGoal(0.6));
         this.goalSelector.addGoal(4, new JurassicDinosaur.IdleLookGoal(12.0F));
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      } else if (!s.equals("ancient_mosquito")) {
         if (!s.equals("toxilofo") && !s.equals("espinotor")) {
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false) {
               protected void checkAndPerformAttack(LivingEntity target) {
                  if (this.canPerformAttack(target)) {
                     this.resetAttackCooldown();
                     JurassicDinosaur.this.beginMeleeAttack(target);
                  }
               }
            });
         } else {
            this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 45, 24.0F));
         }

         this.goalSelector.addGoal(3, new JurassicDinosaur.IdleStrollGoal(0.8));
         this.goalSelector.addGoal(4, new JurassicDinosaur.IdleLookGoal(10.0F));
         this.goalSelector.addGoal(5, new RandomLookAroundGoal(this) {
            public boolean canUse() {
               return JurassicDinosaur.this.idleWorkAllowed() && super.canUse();
            }

            public boolean canContinueToUse() {
               return JurassicDinosaur.this.idleWorkAllowed() && super.canContinueToUse();
            }
         });
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
      }
   }

   public void tick() {
      super.tick();
      this.setBoundingBox(this.makeBoundingBox(this.position()));
      if (this.level() instanceof ServerLevel l) {
         this.entityData.set(CHASING, this.getTarget() != null && this.isAlive());
         if (!this.isAlive()) {
            this.meleeWindup = this.shotWindup = 0;
         } else {
            if (this.meleeWindup > 0
               && --this.meleeWindup == 0
               && l.getEntity(this.meleeTarget) instanceof LivingEntity target
               && target.isAlive()
               && this.isWithinMeleeAttackRange(target)
               && this.getSensing().hasLineOfSight(target)) {
               this.strike(l, target);
            }

            if (this.shotWindup > 0
               && --this.shotWindup == 0
               && l.getEntity(this.shotTarget) instanceof LivingEntity target
               && target.isAlive()
               && this.getSensing().hasLineOfSight(target)) {
               this.launchProjectile(l, target);
            }

            if (this.poopTimer > 0 && --this.poopTimer == 0) {
               Direction back = Direction.fromYRot(this.getYRot()).getOpposite();
               BlockPos p = this.blockPosition().relative(back, 3);
               boolean placed = false;

               label168:
               for (int radius = 0; radius <= 2; radius++) {
                  for (int dx = -radius; dx <= radius; dx++) {
                     for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == radius) {
                           for (int dy = 2; dy >= -3; dy--) {
                              BlockPos q = p.offset(dx, dy, dz);
                              if (l.getBlockState(q).canBeReplaced() && l.getBlockState(q.below()).isFaceSturdy(l, q.below(), Direction.UP)) {
                                 l.setBlock(q, JurassicContent.block("ancestral_dung").defaultBlockState(), 3);
                                 placed = true;
                                 break label168;
                              }
                           }
                        }
                     }
                  }
               }

               if (!placed) {
                  P.spawnAtLocation(this, l, new ItemStack(JurassicContent.block("ancestral_dung")));
               }

               this.triggerAnim("action", "poop");
               l.playSound(null, p, JurassicDinosaurSounds.event("titanodon", "poop"), SoundSource.NEUTRAL, 1.0F, 1.0F);
               this.queuedDung = Math.max(0, this.queuedDung - 1);
               if (this.queuedDung > 0) {
                  this.poopTimer = 50;
               }
            }

            if (this.species().equals("ancient_mosquito") && !this.isNoAi()) {
               if (this.flyAttackCooldown > 0) {
                  this.flyAttackCooldown--;
               }

               Player player = this.flyTarget;
               boolean valid = player != null
                  && player.isAlive()
                  && !player.isRemoved()
                  && player.level() == this.level()
                  && !player.isCreative()
                  && !player.isSpectator()
                  && this.distanceToSqr(player) <= 324.0;
               if (!valid || this.tickCount >= this.nextFlyTargetCheck) {
                  if (!valid && this.tickCount < this.nextFlyTargetCheck) {
                     player = null;
                  } else {
                     player = l.getNearestPlayer(
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        18.0,
                        candidate -> candidate instanceof Player eligible && eligible.isAlive() && !eligible.isCreative() && !eligible.isSpectator()
                     );
                     this.nextFlyTargetCheck = this.tickCount + 5;
                  }

                  this.flyTarget = player;
               }

               if (player != null && !player.isCreative() && !player.isSpectator()) {
                  Vec3 dir = player.getEyePosition().subtract(this.position()).normalize().scale(0.19);
                  this.setDeltaMovement(this.meleeWindup > 0 ? this.getDeltaMovement().scale(0.5) : this.getDeltaMovement().scale(0.65).add(dir.scale(0.35)));
                  Vec3 velocity = this.getDeltaMovement();
                  if (velocity.horizontalDistanceSqr() > 1.0E-4) {
                     this.setYRot((float)(-Math.toDegrees(Math.atan2(velocity.x, velocity.z))));
                     this.yBodyRot = this.getYRot();
                     this.yHeadRot = this.getYRot();
                  }

                  this.getLookControl().setLookAt(player);
                  if (this.distanceToSqr(player) < 2.8 && this.flyAttackCooldown == 0) {
                     this.beginMeleeAttack(player);
                     this.flyAttackCooldown = 35;
                  }
               } else if (this.tickCount % 30 == 0) {
                  this.setDeltaMovement(
                     new Vec3((this.random.nextDouble() - 0.5) * 0.2, (this.random.nextDouble() - 0.4) * 0.1, (this.random.nextDouble() - 0.5) * 0.2)
                  );
               }

               if (this.horizontalCollision) {
                  this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.1, 0.0));
               }
            }
         }
      }
   }

   public boolean doHurtTarget(Entity target) {
      net.minecraft.server.level.ServerLevel l = ((net.minecraft.server.level.ServerLevel)this.level());
      this.triggerAnim("action", this.species().equals("ancient_mosquito") ? "sting" : "attack");
      return this.strike(l, target);
   }

   public void beginMeleeAttack(LivingEntity target) {
      if (this.meleeWindup <= 0 && this.isAlive()) {
         this.meleeTarget = target.getId();
         this.meleeWindup = this.species().equals("rexodon") ? 5 : 4;
         this.getNavigation().stop();
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         this.triggerAnim("action", this.species().equals("ancient_mosquito") ? "sting" : "attack");
      }
   }

   private boolean strike(ServerLevel l, Entity target) {
      boolean hit;
      if (this.species().equals("plant_minion") && target instanceof Player player) {
         float raw = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE);
         raw = DungeonMobs.beforeDifficulty(l, raw);
         hit = P.hurtServer(player, l, this.damageSources().mobAttack(this), raw);
         if (hit) {
            this.setLastHurtMob(player);
         }
      } else {
         hit = super.doHurtTarget(target);
      }

      if (hit) {
         if (JurassicDinosaurSounds.supports(this.species())) {
            this.playSound(JurassicDinosaurSounds.event(this.species(), this.species().equals("ancient_mosquito") ? "sting" : "attack"), 1.0F, 1.0F);
         }

         if (this.species().equals("ancient_mosquito") && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(JurassicContent.POISON, 100));
         }
      }

      return hit;
   }

   public void performRangedAttack(LivingEntity target, float power) {
      if (this.level() instanceof ServerLevel && this.shotWindup <= 0 && this.isAlive()) {
         if (this.species().equals("toxilofo") || this.species().equals("espinotor")) {
            this.shotTarget = target.getId();
            this.shotWindup = this.species().equals("espinotor") ? 7 : 5;
            this.triggerAnim("action", this.species().equals("espinotor") ? "shoot" : "spit");
         }
      }
   }

   private void launchProjectile(ServerLevel l, LivingEntity target) {
      boolean spike = this.species().equals("espinotor");
      JurassicProjectile glob = new JurassicProjectile(spike ? JurassicEntities.DART : JurassicEntities.GLOB, l);
      Vec3 forward = target.position().subtract(this.position()).normalize().scale(spike ? 0.8 : 0.65);
      glob.setOwner(this);
      double scale = this.getBbHeight() / this.getType().getDimensions().height();
      glob.setPos(this.getX() + forward.x, this.getY() + 1.9 * (spike ? 0.87 : 1.0) * scale, this.getZ() + forward.z);
      Vec3 aim = target.getEyePosition().subtract(glob.position());
      glob.shoot(aim.x, aim.y + aim.length() * 0.1, aim.z, spike ? 1.5F : 1.1F, 3.0F);
      l.addFreshEntity(glob);
      this.playSound(JurassicDinosaurSounds.event(this.species(), spike ? "shoot" : "spit"), 0.9F, 1.0F);
   }

   protected InteractionResult mobInteract(Player p, InteractionHand h) {
      ItemStack s = p.getItemInHand(h);
      if (this.species().equals("titanodon") && s.is(JurassicContent.item("ancient_melon"))) {
         if (this.level() instanceof ServerLevel l) {
            if (!p.hasInfiniteMaterials()) {
               s.shrink(1);
            }

            if (this.queuedDung < Integer.MAX_VALUE) {
               this.queuedDung++;
            }

            if (this.poopTimer == 0) {
               this.poopTimer = 50;
            }

            this.triggerAnim("action", "eat");
            this.playSound(JurassicDinosaurSounds.event("titanodon", "eat"), 1.0F, 1.0F);
         }

         return InteractionResult.SUCCESS;
      } else {
         return super.mobInteract(p, h);
      }
   }

   protected SoundEvent getAmbientSound() {
      return JurassicDinosaurSounds.supports(this.species())
         ? JurassicDinosaurSounds.event(this.species(), "idle")
         : (this.species().equals("ancient_mosquito") ? SoundEvents.BEE_LOOP : SoundEvents.SNIFFER_IDLE);
   }

   protected SoundEvent getHurtSound(DamageSource s) {
      return JurassicDinosaurSounds.supports(this.species()) ? JurassicDinosaurSounds.event(this.species(), "hurt") : SoundEvents.RAVAGER_HURT;
   }

   protected SoundEvent getDeathSound() {
      return JurassicDinosaurSounds.supports(this.species()) ? JurassicDinosaurSounds.event(this.species(), "death") : SoundEvents.RAVAGER_DEATH;
   }

   public void playAmbientSound() {
      if (this.level() instanceof ServerLevel
         && this.isAlive()
         && this.meleeWindup == 0
         && this.shotWindup == 0
         && this.poopTimer == 0
         && JurassicDinosaurSounds.supports(this.species())) {
         this.triggerAnim("action", "roar");
      }

      super.playAmbientSound();
   }

   protected void playStepSound(BlockPos pos, BlockState state) {
      if (JurassicDinosaurSounds.supports(this.species())) {
         this.playSound(JurassicDinosaurSounds.event(this.species(), "step"), 0.65F, 0.97F + this.random.nextFloat() * 0.06F);
      } else {
         super.playStepSound(pos, state);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      boolean hurt = super.hurt(source, amount);
      if (hurt && this.species().equals("titanodon") && source.getEntity() instanceof LivingEntity attacker && this.canAttack(attacker)) {
         for (JurassicDinosaur ally : level.getEntitiesOfClass(
            JurassicDinosaur.class,
            this.getBoundingBox().inflate(32.0, 12.0, 32.0),
            d -> d.isAlive() && d.species().equals("titanodon") && d.canAttack(attacker)
         )) {
            ally.setLastHurtByMob(attacker);
            ally.setTarget(attacker);
         }

         if (this.isAlive()) {
            this.setLastHurtByMob(attacker);
            this.setTarget(attacker);
         }
      }

      if (hurt && this.isAlive() && JurassicDinosaurSounds.supports(this.species())) {
         this.meleeWindup = this.shotWindup = 0;
         this.triggerAnim("action", "hurt");
      }

      return hurt;
   }

   public void die(DamageSource source) {
      if (this.level() instanceof ServerLevel && JurassicDinosaurSounds.supports(this.species())) {
         this.triggerAnim("action", "death");
      }

      super.die(source);
   }

   public boolean removeWhenFarAway(double d) {
      return !this.species().equals("titanodon") && !P.entityTags(this).stream().anyMatch(t -> t.startsWith("queen_"));
   }

   public int getMaxSpawnClusterSize() {
      return this.species().equals("titanodon") ? 5 : super.getMaxSpawnClusterSize();
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag o$) {
      ValueOutput o = new ValueOutput(o$, this.registryAccess());
      super.addAdditionalSaveData(o$);
      o.putInt("PoopTimer", this.poopTimer);
      o.putInt("QueuedDung", this.queuedDung);
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag i$) {
      ValueInput i = new ValueInput(i$, this.registryAccess());
      super.readAdditionalSaveData(i$);
      this.poopTimer = Math.max(0, i.getIntOr("PoopTimer", 0));
      this.queuedDung = Math.max(0, i.getIntOr("QueuedDung", this.poopTimer > 0 ? 1 : 0));
      this.setYBodyRot(this.getYRot());

      double legacy = switch (this.species()) {
         case "veloxar" -> 5.0;
         case "rexodon" -> 13.0;
         case "toxilofo" -> 3.0;
         case "espinotor" -> 6.0;
         case "titanodon" -> 0.0;
         case "plant_minion" -> 4.0;
         default -> -1.0;
      };
      AttributeInstance attack = this.getAttribute(Attributes.ATTACK_DAMAGE);
      if (attack != null && attack.getBaseValue() == legacy) {
         attack.setBaseValue(switch (this.species()) {
            case "rexodon" -> 30.0;
            case "espinotor" -> 24.0;
            case "titanodon" -> 39.0;
            case "plant_minion" -> MINION_DAMAGE;
            default -> 22.0;
         });
      }
   }

   private boolean idleWorkAllowed() {
      if (this.getTarget() == null && this.meleeWindup <= 0 && this.shotWindup <= 0) {
         if (this.tickCount >= this.nextIdlePlayerCheck) {
            this.idlePlayerNearby = this.level().getNearestPlayer(this, 48.0) != null;
            this.nextIdlePlayerCheck = this.tickCount + 20;
         }

         return this.idlePlayerNearby;
      } else {
         return true;
      }
   }

   public void registerControllers(ControllerRegistrar c) {
      c.add(
         new AnimationController(this, "movement",
            3,
            e -> {
               if (JurassicDinosaurSounds.supports(this.species()) && !this.isAlive()) {
                  return PlayState.STOP;
               }

               String movement = this.species().equals("ancient_mosquito")
                  ? "fly"
                  : (
                     !e.isMoving()
                        ? "idle"
                        : (
                           JurassicDinosaurSounds.supports(this.species())
                                 && !this.species().equals("titanodon")
                                 && P.getDataOrDefault(e, CHASING_ANIMATION, false)
                              ? "run"
                              : "walk"
                        )
                  );
               e.setControllerSpeed(
                  !JurassicDinosaurSounds.supports(this.species()) || !movement.equals("walk") && !movement.equals("run")
                     ? 1.0F
                     : (Float)P.getDataOrDefault(e, MOTION_RATE_ANIMATION, 1.0F)
               );
               return e.setAndContinue(RawAnimation.begin().thenLoop("animation." + this.species() + "." + movement));
            }
         )
      );
      AnimationController<JurassicDinosaur> a = new AnimationController(this, "action", 2, e -> PlayState.STOP);
      List<String> actions = JurassicDinosaurSounds.supports(this.species())
         ? new ArrayList(List.of("attack", "roar", "hurt"))
         : new ArrayList(List.of("attack", "sting", "spit", "shoot", "eat", "poop"));
      if (this.species().equals("toxilofo")) {
         actions.add("spit");
      }

      if (this.species().equals("espinotor")) {
         actions.add("shoot");
      }

      if (this.species().equals("titanodon")) {
         actions.add("eat");
         actions.add("poop");
      }

      if (this.species().equals("ancient_mosquito")) {
         actions.add("sting");
      }

      for (String action : actions) {
         a.triggerableAnim(action, RawAnimation.begin().thenPlay("animation." + this.species() + "." + action));
      }

      if (JurassicDinosaurSounds.supports(this.species())) {
         a.triggerableAnim("death", RawAnimation.begin().thenPlayAndHold("animation." + this.species() + ".death"));
      }

      c.add(a);
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private final class HerdFollowGoal extends Goal {
      private JurassicDinosaur leader;
      private int nextLeaderSearch;
      private int nextPathCheck;
      private Vec3 pathedLeaderPosition;

      HerdFollowGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      private boolean validLeader() {
         return this.leader != null
            && this.leader.isAlive()
            && !this.leader.isRemoved()
            && this.leader.level() == JurassicDinosaur.this.level()
            && Math.abs(this.leader.getY() - JurassicDinosaur.this.getY()) <= 12.0
            && JurassicDinosaur.this.distanceToSqr(this.leader) < 1600.0;
      }

      public boolean canUse() {
         if (JurassicDinosaur.this.getTarget() == null && JurassicDinosaur.this.idleWorkAllowed()) {
            if (!this.validLeader()) {
               this.leader = null;
               if (JurassicDinosaur.this.tickCount < this.nextLeaderSearch) {
                  return false;
               }

               this.nextLeaderSearch = JurassicDinosaur.this.tickCount + 40 + Math.floorMod(JurassicDinosaur.this.getId(), 10);
               this.leader = (JurassicDinosaur)JurassicDinosaur.this.level()
                  .getEntitiesOfClass(
                     JurassicDinosaur.class,
                     JurassicDinosaur.this.getBoundingBox().inflate(32.0, 12.0, 32.0),
                     d -> d != JurassicDinosaur.this && d.isAlive() && d.species().equals("titanodon") && d.getId() < JurassicDinosaur.this.getId()
                  )
                  .stream()
                  .min(Comparator.comparingInt(Entity::getId))
                  .orElse(null);
            }

            return this.leader != null && JurassicDinosaur.this.distanceToSqr(this.leader) > 144.0;
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         return this.validLeader()
            && JurassicDinosaur.this.getTarget() == null
            && JurassicDinosaur.this.idleWorkAllowed()
            && JurassicDinosaur.this.distanceToSqr(this.leader) > 64.0;
      }

      public void start() {
         this.nextPathCheck = JurassicDinosaur.this.tickCount;
         this.pathedLeaderPosition = null;
      }

      public void tick() {
         if (JurassicDinosaur.this.tickCount >= this.nextPathCheck && this.validLeader()) {
            this.nextPathCheck = JurassicDinosaur.this.tickCount + 20;
            if (this.pathedLeaderPosition == null
               || this.leader.position().distanceToSqr(this.pathedLeaderPosition) >= 4.0
               || JurassicDinosaur.this.getNavigation().isDone()) {
               this.pathedLeaderPosition = this.leader.position();
               if (!JurassicDinosaur.this.getNavigation().moveTo(this.leader, 1.1)) {
                  this.nextPathCheck = JurassicDinosaur.this.tickCount + 40;
               }
            }
         }
      }

      public void stop() {
         this.pathedLeaderPosition = null;
         JurassicDinosaur.this.getNavigation().stop();
      }
   }

   private final class IdleLookGoal extends LookAtPlayerGoal {
      IdleLookGoal(float range) {
         super(JurassicDinosaur.this, Player.class, range);
      }

      public boolean canUse() {
         return JurassicDinosaur.this.idleWorkAllowed() && super.canUse();
      }

      public boolean canContinueToUse() {
         return JurassicDinosaur.this.idleWorkAllowed() && super.canContinueToUse();
      }
   }

   private final class IdleStrollGoal extends WaterAvoidingRandomStrollGoal {
      IdleStrollGoal(double speed) {
         super(JurassicDinosaur.this, speed);
      }

      public boolean canUse() {
         return JurassicDinosaur.this.idleWorkAllowed() && super.canUse();
      }

      public boolean canContinueToUse() {
         return JurassicDinosaur.this.idleWorkAllowed() && super.canContinueToUse();
      }
   }
}
