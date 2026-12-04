package dev.qumara.ofidia;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.DangerZoneManager;
import dev.qumara.net.QumaraNetworking;
import dev.qumara.registry.ModEntities;
import dev.qumara.registry.ModSounds;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.network.syncher.SynchedEntityData.Builder;

public final class OfidiaEntity extends Monster {
   public static final float MODEL_SCALE = 0.15F;
   private static final int INTRO_TICKS = 220;
   private static final Component BOSS_NAME = Component.translatable("entity.qumara.ofidia");
   private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(OfidiaEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(OfidiaEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> ANIMATION_SEQUENCE = SynchedEntityData.defineId(OfidiaEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> FURY = SynchedEntityData.defineId(OfidiaEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> AIRBORNE = SynchedEntityData.defineId(OfidiaEntity.class, EntityDataSerializers.BOOLEAN);
   private final ServerBossEvent bossBar = new ServerBossEvent(java.util.UUID.randomUUID(), BOSS_NAME, BossBarColor.PURPLE, BossBarOverlay.PROGRESS);
   private final Random random = new Random();
   private DangerZoneManager dangerZones;
   private OfidiaCameraEntity camera;
   private boolean initialized;
   private boolean barVisible;
   private boolean cameraStarted;
   private boolean rageTransitioned;
   private int ticksInState;
   private int attackCooldown;
   private int deathTicks;
   private int peakPlayers = 1;
   private int lastHealthScaleTick;
   private int hugEscapeProgress;
   private UUID targetUuid;
   private UUID grabbedUuid;
   private DamageSource pendingDeathSource;
   private boolean finalizingDeath;
   private int grabTicks;
   private DangerZone activeZone;
   private DangerShape activeShape;
   private Vec3 attackDirection = Vec3.ZERO;
   private Vec3 projectileStart = Vec3.ZERO;
   private Vec3 projectileEnd = Vec3.ZERO;
   private Vec3 spiralCenter = Vec3.ZERO;
   private double zoneY;

   public OfidiaEntity(EntityType<? extends OfidiaEntity> type, Level world) {
      super(type, world);
      this.setNoGravity(true);
      this.setPersistenceRequired();
      this.noPhysics = true;
      this.xpReward = 500;
   }

   public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
      return Monster.createMonsterAttributes()
         .add(Attributes.MAX_HEALTH, OfidiaConfig.SOLO_HEALTH)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
         .add(Attributes.ARMOR, 8.0)
         .add(Attributes.FOLLOW_RANGE, 128.0)
         .add(Attributes.MOVEMENT_SPEED, 0.0)
         .add(Attributes.ATTACK_DAMAGE, 30.0);
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(STATE, OfidiaState.INTRO.ordinal());
      builder.define(ANIMATION, "awaken");
      builder.define(ANIMATION_SEQUENCE, 0);
      builder.define(FURY, false);
      builder.define(AIRBORNE, false);
   }

   public OfidiaState state() {
      return OfidiaState.of((Integer)this.entityData.get(STATE));
   }

   public String animation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public int animationSequence() {
      return (Integer)this.entityData.get(ANIMATION_SEQUENCE);
   }

   public boolean fury() {
      return (Boolean)this.entityData.get(FURY);
   }

   public boolean airborne() {
      return (Boolean)this.entityData.get(AIRBORNE);
   }

   private void setState(OfidiaState next, String animation) {
      this.entityData.set(STATE, next.ordinal());
      this.setAnimation(animation);
      this.ticksInState = 0;
   }

   private void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
      this.entityData.set(ANIMATION_SEQUENCE, (Integer)this.entityData.get(ANIMATION_SEQUENCE) + 1);
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide() && this.level() instanceof ServerLevel sw && !this.isRemoved()) {
         if (!this.initialized) {
            this.initializeEncounter(sw);
         }

         if (this.dangerZones == null) {
            this.dangerZones = new DangerZoneManager(sw);
         }

         this.dangerZones.setAnchor(this.position());
         this.dangerZones.tick();
         if (this.tickCount - this.lastHealthScaleTick >= 40) {
            this.lastHealthScaleTick = this.tickCount;
            this.updateHealthScale(sw);
         }

         this.updateBossBar(sw);
         switch (this.state()) {
            case INTRO:
               this.tickIntro(sw);
               break;
            case IDLE:
               this.tickIdle(sw);
               break;
            case ROAR:
               this.tickRoar(sw);
               break;
            case LUNGE:
               this.tickLunge(sw);
               break;
            case GRAB:
               this.tickGrab(sw);
               break;
            case PROJECTILE:
               this.tickProjectile(sw);
               break;
            case STORM:
               this.tickStorm(sw);
               break;
            case FURY:
               this.tickFury(sw);
               break;
            case MOUTH:
               this.tickMouth(sw);
               break;
            case ABYSS_HUG:
               this.tickAbyssHug(sw);
               break;
            case SPIRAL:
               this.tickSpiral(sw);
               break;
            case DEAD:
               if (!this.finalizingDeath && ++this.deathTicks > 110) {
                  this.finalizingDeath = true;
                  this.setHealth(1.0F);
                  this.setInvulnerableTime(0);
                  if (this.pendingDeathSource != null) {
                     super.hurt(this.pendingDeathSource, Float.MAX_VALUE);
                  }
               }
         }

         this.tickHeldPlayer(sw);
         this.ambient(sw);
      }
   }

   private void initializeEncounter(ServerLevel sw) {
      this.initialized = true;
      this.setHealth(this.getMaxHealth());
      this.peakPlayers = Math.max(1, OfidiaCinematic.participantCount(sw, this));
      this.updateHealthScale(sw);
      this.barVisible = true;
      this.startIntroCamera(sw);
      this.sound(ModSounds.OFIDIA_RUMBLE, 7.0F, 0.48F);
      QumaraNetworking.shake(sw, this.position(), 96.0, 75, 0.45F, this.getId(), 90);

      for (ServerPlayer player : this.players(sw, 72.0)) {
         player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 150, 20));
         player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Algo antiguo se mueve bajo las aguas del Limbo…")));
         player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("OFIDIA")));
      }
   }

   private void startIntroCamera(ServerLevel sw) {
      if (!this.cameraStarted) {
         this.cameraStarted = true;
         this.camera = new OfidiaCameraEntity(ModEntities.OFIDIA_CAMERA, sw);
         this.camera.setPos(this.getX(), this.getY() + 14.0, this.getZ() - 36.0);
         this.camera.setPermanentlyInvulnerable(true);
         sw.addFreshEntity(this.camera);
         OfidiaCinematic.start(sw, this.camera, this);
      }
   }

   private void tickIntro(ServerLevel sw) {
      int t = this.ticksInState++;
      this.entityData.set(AIRBORNE, t >= 150);
      String anim = t < 130 ? "swim" : (t < 184 ? "rise" : "roar");
      if (!this.animation().equals(anim)) {
         this.setAnimation(anim);
      }

      float yaw = this.getYRot() + (t < 125 ? 0.65F : (t < 170 ? 0.28F : 0.0F));
      this.setYRot(yaw);
      this.setYBodyRot(yaw);
      this.setYHeadRot(yaw);
      if (t >= 78 && t < 160) {
         this.setPos(this.getX(), this.getY() + 0.055, this.getZ());
      }

      if (t >= 160 && t < 190) {
         this.setPos(this.getX(), this.getY() + 0.035, this.getZ());
      }

      if (t == 92) {
         this.sound(ModSounds.OFIDIA_ROAR, 6.5F, 0.48F);
         QumaraNetworking.shake(sw, this.position(), 96.0, 54, 0.65F, this.getId(), 40);
      }

      if (t == 177) {
         this.sound(ModSounds.OFIDIA_ROAR, 8.5F, 0.38F);
         QumaraNetworking.shake(sw, this.position(), 110.0, 42, 1.0F, this.getId(), 42);
      }

      if (t % 4 == 0) {
         double r = 4.5 + Math.min(1.0, t / 180.0) * 4.0;
         double a = t * 0.16;
         double px = this.getX() + Math.cos(a) * r;
         double pz = this.getZ() + Math.sin(a) * r;
         sw.sendParticles(ParticleTypes.BUBBLE, px, this.getY() + 2.0 + t % 24 * 0.35, pz, 5, 0.35, 0.45, 0.35, 0.08);
         sw.sendParticles(ParticleTypes.SOUL, px, this.getY() + 4.0 + t % 40 * 0.35, pz, 1, 0.15, 0.5, 0.15, 0.01);
      }

      if (t % 12 == 0) {
         sw.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 4.0, this.getZ(), 16, 5.0, 1.8, 5.0, 0.18);
      }

      if (this.camera != null && this.camera.isAlive()) {
         this.updateCameraPath(t);
      }

      if (t >= 220) {
         OfidiaCinematic.end(sw, this);
         if (this.camera != null) {
            this.camera.discard();
         }

         this.camera = null;
         this.setState(OfidiaState.IDLE, this.airborne() ? "idle_fly" : "idle_swim");
         this.attackCooldown = 45;
      }
   }

   private void updateCameraPath(int t) {
      Vec3 forward = this.forward();
      Vec3 right = new Vec3(forward.z, 0.0, -forward.x);
      double u = Mth.clamp(t / 220.0, 0.0, 1.0);
      double orbit = Math.sin(t * 0.018) * 0.35;
      Vec3 offset;
      if (t < 55) {
         offset = forward.scale(-34.0).add(right.scale(Math.sin(t * 0.055) * 7.0)).add(0.0, 13.0, 0.0);
      } else if (t < 108) {
         offset = right.scale(31.0).add(forward.scale(-8.0)).add(0.0, 10.0, 0.0);
      } else if (t < 151) {
         offset = forward.scale(18.0).add(right.scale(4.0)).add(0.0, 9.0, 0.0);
      } else {
         offset = forward.scale(-42.0 + 6.0 * Math.sin(t * 0.04))
            .add(right.scale(18.0 * Math.sin(orbit)))
            .add(0.0, 24.0 + 8.0 * Math.sin(t * 0.025), 0.0);
      }

      this.camera.setPos(this.getX() + offset.x, this.getY() + offset.y, this.getZ() + offset.z);
      Vec3 focus = this.position().add(forward.scale(7.0)).add(0.0, 15.0, 0.0);
      Vec3 look = focus.subtract(this.camera.position());
      float yaw = (float)(Math.atan2(look.z, look.x) * 180.0F / (float)Math.PI) - 90.0F;
      float pitch = (float)(-(Math.atan2(look.y, Math.hypot(look.x, look.z)) * 180.0F / (float)Math.PI));
      this.camera.setYRot(yaw);
      this.camera.setXRot(pitch);
   }

   private void tickIdle(ServerLevel sw) {
      this.ticksInState++;
      if (!this.fury() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
         this.startFury(sw);
      } else {
         List<ServerPlayer> nearby = this.players(sw, 112.0);
         ServerPlayer target = this.selectTarget(nearby);
         boolean inWater = this.isInWater();
         this.entityData.set(AIRBORNE, !inWater);
         if (target != null) {
            this.turnToward(target, this.fury() ? 3.0F : 2.0F);
            this.moveAroundTarget(target, inWater);
         }

         if (this.attackCooldown > 0) {
            this.attackCooldown--;
         } else if (target != null) {
            int choice = this.random.nextInt(this.fury() ? 8 : 7);
            if (this.fury() && choice == 7) {
               this.startStorm(sw);
            } else {
               switch (choice) {
                  case 0:
                     this.startRoar(sw);
                     break;
                  case 1:
                     this.startLunge(sw, target);
                     break;
                  case 2:
                     this.startGrab(sw, target);
                     break;
                  case 3:
                     this.startMouthAttack(sw, target);
                     break;
                  case 4:
                     this.startAbyssHug(sw, target);
                     break;
                  case 5:
                     this.startProjectile(sw, target);
                     break;
                  case 6:
                     if (this.airborne()) {
                        this.startSpiral(sw, target);
                     } else {
                        this.startStorm(sw);
                     }
                     break;
                  default:
                     this.startStorm(sw);
               }
            }
         }
      }
   }

   private void moveAroundTarget(ServerPlayer target, boolean inWater) {
      Vec3 toTarget = target.position().subtract(this.position());
      Vec3 horizontal = new Vec3(toTarget.x, 0.0, toTarget.z);
      double distance = Math.max(0.001, horizontal.length());
      Vec3 forward = horizontal.scale(1.0 / distance);
      Vec3 side = new Vec3(-forward.z, 0.0, forward.x);
      double approach = distance > (inWater ? 28 : 34) ? 0.11 : (distance < 16.0 ? -0.08 : 0.0);
      double orbit = (this.fury() ? 0.085 : 0.055) * (Math.sin(this.tickCount * 0.013) < 0.0 ? -1 : 1);
      double vertical = Mth.clamp(toTarget.y * 0.004, -0.08, 0.08) + Math.sin(this.tickCount * 0.035) * 0.025;
      Vec3 velocity = forward.scale(approach).add(side.scale(orbit)).add(0.0, vertical, 0.0);
      this.move(MoverType.SELF, velocity);
      this.setDeltaMovement(Vec3.ZERO);
   }

   private ServerPlayer selectTarget(List<ServerPlayer> nearby) {
      ServerPlayer best = null;
      double score = Double.MAX_VALUE;

      for (ServerPlayer player : nearby) {
         double d = player.distanceToSqr(this);
         if (player.getUUID().equals(this.targetUuid)) {
            d *= 0.92;
         }

         if (d < score) {
            score = d;
            best = player;
         }
      }

      if (best != null) {
         this.targetUuid = best.getUUID();
      }

      return best;
   }

   private void startRoar(ServerLevel sw) {
      this.setState(OfidiaState.ROAR, "roar");
      this.zoneY = this.getY() + 2.0;
      this.activeShape = new DangerShape.Circle(this.getX(), this.getZ(), this.fury() ? 38.0F : 32.0F);
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 58, 12, 6);
      this.sound(ModSounds.WARNING, 3.8F, 0.48F);
   }

   private void tickRoar(ServerLevel sw) {
      int t = this.ticksInState++;
      if (t % 4 == 0) {
         sw.sendParticles(net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), this.getX(), this.getY() + 15.0, this.getZ(), 7, 5.0, 4.0, 5.0, 0.025);
      }

      if (t == 56) {
         this.sound(ModSounds.OFIDIA_ROAR, 8.0F, this.fury() ? 0.35F : 0.48F);
         QumaraNetworking.shake(sw, this.position(), 92.0, 34, 0.82F, -1, 0);
         this.pulseRing(sw, this.activeShape, this.zoneY);

         for (ServerPlayer player : this.players(sw, 96.0)) {
            if (this.activeShape.contains(player.getX(), player.getZ())) {
               this.magicDamage(player, this.fury() ? 34.0F : 26.0F);
               Vec3 away = player.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
               player.setDeltaMovement(away.x * 1.15, 0.42, away.z * 1.15);
               player.needsSync = true;
            }
         }

         this.finishZone();
         this.setState(OfidiaState.IDLE, this.airborne() ? "idle_fly" : "idle_swim");
         this.attackCooldown = this.fury() ? 38 : 64;
      }
   }

   private void startLunge(ServerLevel sw, ServerPlayer target) {
      this.setState(OfidiaState.LUNGE, "lunge");
      Vec3 horizontal = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
      if (horizontal.lengthSqr() < 1.0E-5) {
         horizontal = this.forward();
      }

      this.attackDirection = horizontal;
      this.zoneY = this.getY();
      this.activeShape = new DangerShape.Strip(
         this.getX(), this.getZ(), (float)horizontal.x, (float)horizontal.z, 36.0F, 8.5F
      );
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 38, 14, 0);
      this.sound(ModSounds.WARNING, 3.5F, 0.55F);
   }

   private void tickLunge(ServerLevel sw) {
      int t = this.ticksInState++;
      if (t >= 38 && t < 51) {
         this.move(MoverType.SELF, this.attackDirection.scale(1.55).add(0.0, this.airborne() ? 0.035 : 0.0, 0.0));
         if (t == 38) {
            this.sound(ModSounds.OFIDIA_FLAP, 5.0F, 0.62F);
            QumaraNetworking.shake(sw, this.position(), 70.0, 20, 0.55F, -1, 0);

            for (ServerPlayer player : this.players(sw, 100.0)) {
               if (this.activeShape.contains(player.getX(), player.getZ())) {
                  this.magicDamage(player, this.fury() ? 45.0F : 34.0F);
                  player.setDeltaMovement(this.attackDirection.x * 1.6, 0.65, this.attackDirection.z * 1.6);
                  player.needsSync = true;
               }
            }

            this.pulseRing(sw, this.activeShape, this.getY() + 2.0);
         }

         if (t % 3 == 0) {
            sw.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 10.0, this.getZ(), 12, 4.0, 4.0, 4.0, 0.03);
         }
      }

      if (t >= 52) {
         this.finishZone();
         this.setState(OfidiaState.IDLE, this.airborne() ? "idle_fly" : "idle_swim");
         this.attackCooldown = this.fury() ? 36 : 62;
      }
   }

   private void startGrab(ServerLevel sw, ServerPlayer target) {
      this.setState(OfidiaState.GRAB, "grab");
      this.targetUuid = target.getUUID();
      this.zoneY = target.getY();
      this.activeShape = new DangerShape.Circle(target.getX(), target.getZ(), 6.5F);
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 34, 12, 9);
      this.sound(ModSounds.WARNING, 3.4F, 0.72F);
   }

   private void tickGrab(ServerLevel sw) {
      int t = this.ticksInState++;
      ServerPlayer target = this.targetUuid == null ? null : sw.getServer().getPlayerList().getPlayer(this.targetUuid);
      if (t == 34) {
         if (target != null && target.isAlive() && !target.isSpectator() && this.activeShape.contains(target.getX(), target.getZ())) {
            this.grabbedUuid = target.getUUID();
            this.grabTicks = 0;
            this.sound(ModSounds.OFIDIA_GRAB, 5.0F, 0.55F);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 28, 8, false, false, true));
            this.magicDamage(target, 22.0F);
         }

         this.finishZone();
      }

      if (t >= 60) {
         if (target != null && target.isAlive() && this.grabbedUuid != null && this.grabbedUuid.equals(target.getUUID())) {
            Vec3 out = this.forward().scale(0.9).add(0.0, 1.85, 0.0);
            target.setDeltaMovement(out);
            target.needsSync = true;
            target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, true, true));
         }

         this.grabbedUuid = null;
         this.setState(OfidiaState.IDLE, this.airborne() ? "idle_fly" : "idle_swim");
         this.attackCooldown = this.fury() ? 35 : 58;
      }
   }

   private void startMouthAttack(ServerLevel sw, ServerPlayer target) {
      this.setState(OfidiaState.MOUTH, "bite");
      this.targetUuid = target.getUUID();
      this.zoneY = target.getY();
      this.activeShape = new DangerShape.Circle(target.getX(), target.getZ(), 5.5F);
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 42, 14, 9);
      this.sound(ModSounds.WARNING, 3.6F, 0.62F);
   }

   private void tickMouth(ServerLevel sw) {
      int t = this.ticksInState++;
      ServerPlayer target = this.targetUuid == null ? null : sw.getServer().getPlayerList().getPlayer(this.targetUuid);
      if (t == 42) {
         if (target != null
            && target.isAlive()
            && !target.isSpectator()
            && target.level() == sw
            && this.activeShape != null
            && this.activeShape.contains(target.getX(), target.getZ())) {
            this.grabbedUuid = target.getUUID();
            this.grabTicks = 0;
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 9, false, false, true));
            this.magicDamage(target, this.fury() ? 62.0F : 50.0F);
            this.sound(ModSounds.OFIDIA_GRAB, 6.0F, 0.4F);
            sw.sendParticles(
               net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F),
               this.getX() + this.forward().x * 8.0,
               this.getY() + 18.0,
               this.getZ() + this.forward().z * 8.0,
               28,
               2.0,
               2.0,
               2.0,
               0.04
            );
         }

         this.finishZone();
      }

      if (t == 54 && this.grabbedUuid != null && target != null && target.isAlive()) {
         this.magicDamage(target, 8.0F);
      }

      if (t >= 62) {
         this.releaseHeldPlayer(sw, this.forward().scale(0.9).add(0.0, 0.65, 0.0), 60);
         this.setState(OfidiaState.IDLE, this.airborne() ? "idle_fly" : "idle_swim");
         this.attackCooldown = this.fury() ? 34 : 58;
      }
   }

   private void startAbyssHug(ServerLevel sw, ServerPlayer target) {
      this.setState(OfidiaState.ABYSS_HUG, "abyss_hug");
      this.targetUuid = target.getUUID();
      this.hugEscapeProgress = 0;
      this.zoneY = target.getY();
      this.activeShape = new DangerShape.Circle(target.getX(), target.getZ(), 6.5F);
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 52, 14, 9);
      this.sound(ModSounds.WARNING, 4.0F, 0.42F);
   }

   private void tickAbyssHug(ServerLevel sw) {
      int t = this.ticksInState++;
      ServerPlayer target = this.targetUuid == null ? null : sw.getServer().getPlayerList().getPlayer(this.targetUuid);
      if (t == 52) {
         if (target != null
            && target.isAlive()
            && !target.isSpectator()
            && target.level() == sw
            && this.activeShape != null
            && this.activeShape.contains(target.getX(), target.getZ())) {
            this.grabbedUuid = target.getUUID();
            this.grabTicks = 0;
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 9, false, false, true));
            this.magicDamage(target, this.fury() ? 34.0F : 26.0F);
            this.sound(ModSounds.OFIDIA_GRAB, 5.5F, 0.48F);
         }

         this.finishZone();
      }

      if (t > 52 && t < 112) {
         this.setPos(this.getX(), this.getY() - 0.075, this.getZ());
         if (t % 5 == 0) {
            sw.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, this.getX(), this.getY() + 9.0, this.getZ(), 8, 2.5, 4.0, 2.5, 0.04);
         }

         if (target != null && this.grabbedUuid != null && this.grabbedUuid.equals(target.getUUID())) {
            this.hugEscapeProgress = target.isShiftKeyDown() ? this.hugEscapeProgress + 1 : Math.max(0, this.hugEscapeProgress - 2);
            if (t >= 72 && (t - 72) % 20 == 0) {
               this.magicDamage(target, this.fury() ? 10.0F : 8.0F);
            }
         }
      }

      if (t >= 112 || t > 72 && this.hugEscapeProgress >= 24) {
         this.releaseHeldPlayer(sw, new Vec3(0.0, 1.15, 0.0), 80);
         this.setState(OfidiaState.IDLE, this.airborne() ? "idle_fly" : "idle_swim");
         this.attackCooldown = this.fury() ? 32 : 56;
      }
   }

   private void startSpiral(ServerLevel sw, ServerPlayer target) {
      this.setState(OfidiaState.SPIRAL, "spiral");
      this.spiralCenter = target.position();
      this.zoneY = this.spiralCenter.y + 12.0;
      this.activeShape = new DangerShape.Arc(this.spiralCenter.x, this.spiralCenter.z, 8.0F, 34.0F, 0.0F, (float) (Math.PI * 2));
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 64, 16, 1);
      this.sound(ModSounds.WARNING, 4.4F, 0.48F);
      this.entityData.set(AIRBORNE, true);
   }

   private void tickSpiral(ServerLevel sw) {
      int t = this.ticksInState++;
      if (t < 64) {
         double angle = t * (this.fury() ? 0.155 : 0.12);
         double radius = 22.0 + Math.sin(t * 0.08) * 5.0;
         double x = this.spiralCenter.x + Math.cos(angle) * radius;
         double z = this.spiralCenter.z + Math.sin(angle) * radius;
         double y = this.spiralCenter.y + 14.0 + Math.sin(t * 0.2) * 7.0;
         this.setPos(x, y, z);
         float yaw = (float)(angle * 180.0F / (float)Math.PI) + 90.0F;
         this.setYRot(yaw);
         this.setYBodyRot(yaw);
         this.setYHeadRot(yaw);
         if (t % 3 == 0) {
            sw.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 5.0, z, 8, 1.2, 1.0, 1.2, 0.025);
            sw.sendParticles(net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), x, y + 3.0, z, 3, 0.7, 0.8, 0.7, 0.015);
         }
      }

      if (t == 64) {
         this.sound(ModSounds.OFIDIA_FLAP, 6.0F, 0.42F);
         QumaraNetworking.shake(sw, this.spiralCenter, 62.0, 24, 0.62F, -1, 0);
         this.pulseRing(sw, this.activeShape, this.zoneY);

         for (ServerPlayer player : this.players(sw, 112.0)) {
            if (this.activeShape.contains(player.getX(), player.getZ())) {
               this.magicDamage(player, this.fury() ? 36.0F : 27.0F);
               Vec3 outward = player.position().subtract(this.spiralCenter).multiply(1.0, 0.0, 1.0).normalize();
               Vec3 tangent = new Vec3(-outward.z, 0.0, outward.x).scale(this.fury() ? 1.45 : 1.1);
               player.setDeltaMovement(tangent.x, 0.8, tangent.z);
               player.needsSync = true;
            }
         }

         this.finishZone();
      }

      if (t >= 82) {
         this.setState(OfidiaState.IDLE, "fury_fly");
         this.attackCooldown = this.fury() ? 24 : 46;
      }
   }

   private void releaseHeldPlayer(ServerLevel sw, Vec3 velocity, int slowFallTicks) {
      if (this.grabbedUuid != null) {
         ServerPlayer player = sw.getServer().getPlayerList().getPlayer(this.grabbedUuid);
         if (player != null && player.isAlive() && !player.isSpectator() && player.level() == sw) {
            player.setDeltaMovement(velocity);
            player.needsSync = true;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFallTicks, 0, false, true, true));
         }
      }

      this.grabbedUuid = null;
   }

   private void tickHeldPlayer(ServerLevel sw) {
      if (this.grabbedUuid != null && (this.state() == OfidiaState.GRAB || this.state() == OfidiaState.MOUTH || this.state() == OfidiaState.ABYSS_HUG)) {
         ServerPlayer player = sw.getServer().getPlayerList().getPlayer(this.grabbedUuid);
         if (player != null && player.isAlive() && !player.isSpectator() && player.level() == sw) {
            this.grabTicks++;
            double headOffset = this.state() == OfidiaState.MOUTH ? 7.0 : (this.state() == OfidiaState.ABYSS_HUG ? 8 : 11);
            double height = this.state() == OfidiaState.MOUTH ? 18.0 : (this.state() == OfidiaState.ABYSS_HUG ? 9 : 13);
            Vec3 hold = this.position().add(this.forward().scale(headOffset)).add(0.0, height, 0.0);
            player.connection.teleport(hold.x, hold.y, hold.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.needsSync = true;
            if (this.state() == OfidiaState.GRAB && (this.grabTicks == 15 || this.grabTicks == 30)) {
               this.magicDamage(player, 12.0F);
            }
         } else {
            this.grabbedUuid = null;
         }
      }
   }

   private void startProjectile(ServerLevel sw, ServerPlayer target) {
      this.setState(OfidiaState.PROJECTILE, "spell");
      this.projectileStart = this.position().add(this.forward().scale(10.0)).add(0.0, 14.0, 0.0);
      this.projectileEnd = target.position();
      this.zoneY = this.projectileEnd.y;
      this.activeShape = new DangerShape.Circle(this.projectileEnd.x, this.projectileEnd.z, 7.0F);
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 48, 14, 2);
      this.sound(ModSounds.OFIDIA_PROJECTILE, 4.5F, 0.62F);
   }

   private void tickProjectile(ServerLevel sw) {
      int t = this.ticksInState++;
      if (t < 48) {
         double f = t / 48.0;
         Vec3 point = this.projectileStart.lerp(this.projectileEnd, f).add(0.0, Math.sin(f * Math.PI) * 8.0, 0.0);
         sw.sendParticles(net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), point.x, point.y, point.z, 8, 0.35, 0.35, 0.35, 0.025);
         sw.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, point.x, point.y, point.z, 3, 0.25, 0.25, 0.25, 0.01);
      } else if (t == 48) {
         this.sound(ModSounds.OFIDIA_IMPACT, 5.5F, 0.58F);
         QumaraNetworking.shake(sw, this.projectileEnd, 28.0, 18, 0.38F, -1, 0);
         this.pulseRing(sw, this.activeShape, this.zoneY);

         for (ServerPlayer player : this.players(sw, 96.0)) {
            if (this.activeShape.contains(player.getX(), player.getZ())) {
               this.magicDamage(player, this.fury() ? 30.0F : 22.0F);
            }
         }

         this.finishZone();
      } else if (t >= 65) {
         this.setState(OfidiaState.IDLE, this.airborne() ? "idle_fly" : "idle_swim");
         this.attackCooldown = this.fury() ? 28 : 48;
      }
   }

   private void startStorm(ServerLevel sw) {
      this.setState(OfidiaState.STORM, "storm");
      this.zoneY = this.getY();
      this.activeShape = new DangerShape.Circle(this.getX(), this.getZ(), 44.0F);
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 55, 50, 6);
      this.sound(ModSounds.OFIDIA_PHASE, 6.0F, 0.58F);
      QumaraNetworking.shake(sw, this.position(), 110.0, 55, 0.45F, this.getId(), 45);
   }

   private void tickStorm(ServerLevel sw) {
      int t = this.ticksInState++;
      if (t % 5 == 0) {
         double a = t * 0.29;
         double r = 8.0 + t % 44 * 0.65;
         double x = this.getX() + Math.cos(a) * r;
         double z = this.getZ() + Math.sin(a) * r;
         sw.sendParticles(ParticleTypes.SOUL, x, this.getY() + 2.0 + t % 30 * 0.7, z, 3, 0.4, 0.8, 0.4, 0.02);
         sw.sendParticles(net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), x, this.getY() + 5.0, z, 1, 0.2, 0.3, 0.2, 0.01);
      }

      if (t == 55 || this.fury() && t == 90) {
         this.sound(ModSounds.OFIDIA_ROAR, 6.0F, 0.5F);
         this.pulseRing(sw, this.activeShape, this.zoneY);

         for (ServerPlayer player : this.players(sw, 112.0)) {
            if (this.activeShape.contains(player.getX(), player.getZ())) {
               this.magicDamage(player, this.fury() ? 20.0F : 14.0F);
               player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, false, true));
            }
         }

         if (this.fury() && t == 55) {
            this.finishZone();
            this.zoneY = this.getY();
            this.activeShape = new DangerShape.Circle(this.getX(), this.getZ(), 44.0F);
            this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 28, 20, 6);
         }
      }

      if (t >= (this.fury() ? 105 : 78)) {
         this.finishZone();
         this.setState(OfidiaState.IDLE, "idle_fly");
         this.attackCooldown = this.fury() ? 24 : 55;
      }
   }

   private void startFury(ServerLevel sw) {
      this.entityData.set(FURY, true);
      this.setState(OfidiaState.FURY, "fury");
      this.zoneY = this.getY();
      this.activeShape = new DangerShape.Circle(this.getX(), this.getZ(), 46.0F);
      this.activeZone = this.dangerZones.show(this.activeShape, this.zoneY, 70, 20, 6);
      this.sound(ModSounds.OFIDIA_PHASE, 8.0F, 0.42F);
      this.sound(ModSounds.OFIDIA_ROAR, 8.0F, 0.36F);
      QumaraNetworking.shake(sw, this.position(), 112.0, 56, 0.95F, this.getId(), 52);
   }

   private void tickFury(ServerLevel sw) {
      int t = this.ticksInState++;
      if (t % 3 == 0) {
         double a = this.tickCount * 0.16;
         double r = 7.0 + t % 22 * 0.35;
         sw.sendParticles(
            ParticleTypes.SOUL_FIRE_FLAME,
            this.getX() + Math.cos(a) * r,
            this.getY() + t % 34,
            this.getZ() + Math.sin(a) * r,
            5,
            0.3,
            0.7,
            0.3,
            0.04
         );
         sw.sendParticles(net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), this.getX(), this.getY() + 16.0, this.getZ(), 4, 4.0, 4.0, 4.0, 0.01);
      }

      if (t == 45) {
         this.pulseRing(sw, this.activeShape, this.zoneY);

         for (ServerPlayer player : this.players(sw, 112.0)) {
            if (this.activeShape.contains(player.getX(), player.getZ())) {
               this.magicDamage(player, 30.0F);
            }
         }

         this.finishZone();
      }

      if (t >= 72) {
         this.setState(OfidiaState.IDLE, "fury_fly");
         this.attackCooldown = 16;
      }
   }

   private void pulseRing(ServerLevel sw, DangerShape shape, double y) {
      if (shape instanceof DangerShape.Circle circle) {
         for (int i = 0; i < 64; i++) {
            double a = (Math.PI * 2) * i / 64.0;
            sw.sendParticles(
               ParticleTypes.SOUL_FIRE_FLAME,
               circle.x() + Math.cos(a) * circle.radius(),
               y + 0.7,
               circle.z() + Math.sin(a) * circle.radius(),
               1,
               0.08,
               0.12,
               0.08,
               0.02
            );
         }
      } else {
         sw.sendParticles(ParticleTypes.EXPLOSION, this.getX(), y + 1.0, this.getZ(), 8, 5.0, 0.6, 5.0, 0.0);
      }
   }

   private void finishZone() {
      if (this.activeZone != null && this.dangerZones != null) {
         this.dangerZones.remove(this.activeZone);
      }

      this.activeZone = null;
      this.activeShape = null;
   }

   private void updateHealthScale(ServerLevel sw) {
      int active = OfidiaCinematic.participantCount(sw, this);
      this.peakPlayers = Math.max(this.peakPlayers, Math.max(1, Math.min(OfidiaConfig.PLAYER_SCALING_CAP, active)));
      double desired = Math.min(1.0E9, OfidiaConfig.SOLO_HEALTH * Math.pow(this.peakPlayers, OfidiaConfig.HEALTH_SCALING_EXPONENT));
      if (!(desired <= this.getMaxHealth() + 0.5)) {
         float fraction = this.getMaxHealth() <= 0.0F ? 1.0F : this.getHealth() / this.getMaxHealth();
         this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(desired);
         this.setHealth((float)(desired * fraction));
      }
   }

   private void updateBossBar(ServerLevel sw) {
      this.bossBar.setName(BOSS_NAME);
      this.bossBar.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F));
      this.bossBar.setColor(this.fury() ? BossBarColor.RED : BossBarColor.PURPLE);
      if (this.barVisible) {
         for (ServerPlayer player : sw.players()) {
            boolean near = player.isAlive() && player.distanceToSqr(this) <= 16384.0;
            if (near) {
               this.bossBar.addPlayer(player);
            } else {
               this.bossBar.removePlayer(player);
            }
         }
      }
   }

   private List<ServerPlayer> players(ServerLevel sw, double radius) {
      double r2 = radius * radius;
      return sw.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) <= r2);
   }

   private void turnToward(ServerPlayer target, float turnSpeed) {
      double dx = target.getX() - this.getX();
      double dz = target.getZ() - this.getZ();
      float want = (float)(Math.atan2(dz, dx) * 180.0F / (float)Math.PI) - 90.0F;
      float yaw = Mth.approachDegrees(this.getYRot(), want, turnSpeed);
      this.setYRot(yaw);
      this.setYBodyRot(yaw);
      this.setYHeadRot(yaw);
   }

   private Vec3 forward() {
      float r = this.getYRot() * (float) (Math.PI / 180.0);
      return new Vec3(-Mth.sin(r), 0.0, Mth.cos(r));
   }

   private void magicDamage(ServerPlayer player, float amount) {
      float scaled = amount * (float)OfidiaConfig.PLAYER_DAMAGE_MULTIPLIER;
      player.hurt(this.damageSources().indirectMagic(this, this), scaled);
   }

   private void ambient(ServerLevel sw) {
      if (this.tickCount % 80 == 0) {
         this.sound(ModSounds.OFIDIA_AMBIENT, 3.2F, 0.42F + this.random.nextFloat() * 0.12F);
         if (this.airborne()) {
            sw.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 12.0, this.getZ(), 4, 3.0, 3.0, 3.0, 0.01);
         } else {
            sw.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, this.getX(), this.getY() + 3.0, this.getZ(), 8, 4.0, 2.0, 4.0, 0.05);
         }
      }
   }

   private void sound(SoundEvent event, float volume, float pitch) {
      if (this.level() instanceof ServerLevel sw) {
         sw.playSound(null, this.getX(), this.getY() + 8.0, this.getZ(), event, SoundSource.HOSTILE, volume, pitch);
      }
   }

   public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) {
      if (!this.level().isClientSide() && this.state() != OfidiaState.INTRO && this.state() != OfidiaState.DEAD) {
         if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount = Math.min(amount * (float)OfidiaConfig.INCOMING_DAMAGE_MULTIPLIER, (float)(this.getMaxHealth() * OfidiaConfig.HIT_CAP_FRACTION));
         }

         this.setInvulnerableTime(0);
         return super.hurtServer(level, source, amount);
      } else {
         return false;
      }
   }

   public void die(DamageSource source) {
      if (this.level().isClientSide()) {
         super.die(source);
      } else if (!this.finalizingDeath) {
         this.beginCustomDeath(source);
      } else {
         super.die(source);
         if (this.level() instanceof ServerLevel sw) {
            QumaraNetworking.shake(sw, this.position(), 112.0, 70, 0.95F, -1, 0);
            sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 12.0, this.getZ(), 2, 3.0, 3.0, 3.0, 0.0);
         }
      }
   }

   private void beginCustomDeath(DamageSource source) {
      if (this.state() != OfidiaState.DEAD) {
         this.pendingDeathSource = source;
         this.deathTicks = 0;
         this.setHealth(1.0F);
         if (this.level() instanceof ServerLevel sw) {
            OfidiaCinematic.end(sw, this);
            if (this.camera != null) {
               this.camera.discard();
            }

            this.finishZone();
            this.barVisible = false;
            this.bossBar.removeAllPlayers();
            this.sound(ModSounds.OFIDIA_DEATH, 9.0F, 0.4F);
         }

         this.setState(OfidiaState.DEAD, "death");
      }
   }

   public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput nbt) {
      super.readAdditionalSaveData(nbt);
      this.initialized = nbt.getBooleanOr("OfidiaInitialized", false);
      this.peakPlayers = Math.max(1, nbt.getIntOr("OfidiaPeakPlayers", 0));
      if (this.initialized) {
         this.setState(OfidiaState.IDLE, "idle_swim");
         this.barVisible = true;
      }
   }

   public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput nbt) {
      super.addAdditionalSaveData(nbt);
      nbt.putBoolean("OfidiaInitialized", this.initialized);
      nbt.putInt("OfidiaPeakPlayers", this.peakPlayers);
   }

   public void remove(RemovalReason reason) {
      if (this.level() instanceof ServerLevel sw && this.cameraStarted) {
         OfidiaCinematic.end(sw, this);
      }

      if (this.camera != null) {
         this.camera.discard();
      }

      this.bossBar.removeAllPlayers();
      super.remove(reason);
   }
}
