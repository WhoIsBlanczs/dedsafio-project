package dev.qumara.entity;

import dev.qumara.ai.QumaraBrain;
import dev.qumara.cinematic.QumaraCameraEntity;
import dev.qumara.cinematic.QumaraCinematic;
import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZoneManager;
import dev.qumara.combat.Lingering;
import dev.qumara.combat.Shockwave;
import dev.qumara.combat.attack.AttackType;
import dev.qumara.combat.attack.BossAttack;
import dev.qumara.combat.attack.DragAttack;
import dev.qumara.combat.attack.PoisonCloudAttack;
import dev.qumara.model.QumaraRig;
import dev.qumara.net.QumaraNetworking;
import dev.qumara.registry.ModEntities;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import dev.qumara.world.ArenaTransformer;
import dev.qumara.world.PlantManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.network.syncher.SynchedEntityData.Builder;

public class QumaraEntity extends Monster {
   public static final float MAX_HEALTH = 3000.0F;
   public static final double SCALING_EXPONENT = 0.75;
   public static final double HIT_CAP_FRACTION = 0.02;
   public static final int INTRO_TICKS = 400;
   public static final int FURY_TICKS = 60;
   public static final int STUN_TICKS = 80;
   private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<String> TONGUE_ANIM = SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Boolean> FURY = SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> RAGE = SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> ANIM_SEQ = SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> HURT_SEQ = SynchedEntityData.defineId(QumaraEntity.class, EntityDataSerializers.INT);
   private final ServerBossEvent bossBar = new ServerBossEvent(java.util.UUID.randomUUID(), Component.translatable("entity.qumara.qumara"), BossBarColor.PINK, BossBarOverlay.PROGRESS);
   private final Random rng = new Random();
   private final List<Lingering> lingering = new ArrayList<>();
   private DangerZoneManager zones;
   private PlantManager plants;
   private final ArenaTransformer arena = new ArenaTransformer();
   private QumaraBrain brain;
   private boolean spawned;
   private boolean barVisible;
   private boolean arenaLoaded;
   private boolean raging;
   private int ticksInState;
   private int cooldown;
   private int aimTicks;
   private int nextIdleSound;
   private float clock;
   private float poise;
   private int participants = 1;
   private int lastHurtSound = -100;
   private int lastHurtAnim = -100;
   private double divisor = 1.0;
   private BossAttack current;
   private BossAttack pending;
   private BossAttack forcedNext;
   private AttackType currentType;
   private AttackType pendingType;
   private QumaraCameraEntity cinematicCamera;
   private boolean cinematicStarted;
   private Vec3 lastHand;
   private boolean swinging;

   public QumaraEntity(EntityType<? extends Monster> type, Level world) {
      super(type, world);
      this.setNoGravity(true);
      this.xpReward = 0;
      this.setPersistenceRequired();
   }

   public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
      return Monster.createMonsterAttributes()
         .add(Attributes.MAX_HEALTH, 3000.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
         .add(Attributes.ARMOR, 6.0)
         .add(Attributes.FOLLOW_RANGE, 144.0)
         .add(Attributes.MOVEMENT_SPEED, 0.0)
         .add(Attributes.ATTACK_DAMAGE, 10.0);
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(STATE, QumaraState.SPAWN.ordinal());
      builder.define(ANIM, "idle");
      builder.define(TONGUE_ANIM, "lengua_idle");
      builder.define(FURY, false);
      builder.define(RAGE, false);
      builder.define(ANIM_SEQ, 0);
      builder.define(HURT_SEQ, 0);
   }

   public QumaraState state() {
      return QumaraState.of((Integer)this.entityData.get(STATE));
   }

   public boolean fury() {
      return (Boolean)this.entityData.get(FURY);
   }

   public String mainAnim() {
      return (String)this.entityData.get(ANIM);
   }

   public String tongueAnim() {
      return (String)this.entityData.get(TONGUE_ANIM);
   }

   public boolean rage() {
      return (Boolean)this.entityData.get(RAGE);
   }

   public int animSeq() {
      return (Integer)this.entityData.get(ANIM_SEQ);
   }

   public int hurtSeq() {
      return (Integer)this.entityData.get(HURT_SEQ);
   }

   public int phase() {
      return this.rage() ? 2 : (this.fury() ? 1 : 0);
   }

   public double speed() {
      return this.rage() ? 1.45 : (this.fury() ? 1.25 : 1.0);
   }

   public int ticks(float clockUnits) {
      return Math.max(1, Math.round(clockUnits / (float)this.speed()));
   }

   private String idleAnim() {
      return this.rage() ? "idle_rage" : (this.fury() ? "idle_fury" : "idle");
   }

   private String tongueIdle() {
      return this.rage() ? "lengua_idle_rage" : (this.fury() ? "lengua_idle_fury" : "lengua_idle");
   }

   private void setState(QumaraState s, String anim, String tongue) {
      this.entityData.set(STATE, s.ordinal());
      this.entityData.set(ANIM, "idle".equals(anim) ? this.idleAnim() : anim);
      this.entityData.set(TONGUE_ANIM, tongue == null ? this.tongueIdle() : tongue);
      this.entityData.set(ANIM_SEQ, (Integer)this.entityData.get(ANIM_SEQ) + 1);
      this.ticksInState = 0;
   }

   private void setCinematicMainAnimation(String anim) {
      this.entityData.set(ANIM, "idle".equals(anim) ? this.idleAnim() : anim);
   }

   private void setCinematicTongueAnimation(String tongue) {
      this.entityData.set(TONGUE_ANIM, tongue);
   }

   public ServerLevel sw() {
      return (ServerLevel)this.level();
   }

   public DangerZoneManager zones() {
      return this.zones;
   }

   public PlantManager plants() {
      return this.plants;
   }

   public ArenaTransformer arena() {
      return this.arena;
   }

   public Random rng() {
      return this.rng;
   }

   public void addLingering(Lingering l) {
      this.lingering.add(l);
   }

   public Vec3 forward() {
      float y = this.getYRot() * (float) (Math.PI / 180.0);
      return new Vec3(-Mth.sin(y), 0.0, Mth.cos(y));
   }

   public Vec3 right() {
      Vec3 f = this.forward();
      return new Vec3(-f.z, 0.0, f.x);
   }

   public double groundY(double x, double z) {
      int top = this.sw().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
      return Math.abs(top - this.getY()) > 46.799997F ? this.getY() : top;
   }

   public List<ServerPlayer> players() {
      return this.sw()
         .getPlayers(
            p -> !p.isSpectator()
               && p.isAlive()
               && Math.hypot(p.getX() - this.getX(), p.getZ() - this.getZ()) <= 180.0
               && Math.abs(p.getY() - this.getY()) <= 90.0
         );
   }

   public void hurtPlayer(ServerPlayer p, float amount) {
      float mul = (this.rage() ? 1.45F : (this.fury() ? 1.2F : 1.0F)) * Math.max(1.0F, p.getMaxHealth() / 20.0F);
      p.hurt(this.damageSources().indirectMagic(this, this), amount * mul);
   }

   public void heavy(float volume, float pitch) {
      this.sound(ModSounds.SLAM_HEAVY, volume, pitch * 0.9F + this.rng.nextFloat() * 0.2F);
   }

   public void sound(SoundEvent e, float volume, float pitch) {
      this.sw().playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), e, SoundSource.HOSTILE, volume, pitch);
   }

   public void shake(int ticks, float intensity) {
      QumaraNetworking.shake(this.sw(), this.position(), 168.0, ticks, intensity, -1, 0);
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide() && this.level() instanceof ServerLevel sw) {
         if (!this.isDeadOrDying()) {
            this.init(sw);
            if (this.tickCount % 20 == 0) {
               this.participants = Math.max(1, this.players().size());
               this.divisor = Math.pow(this.participants, 0.75);
               Vfx.density = Mth.clamp(1.0 - (this.participants - 8) / 90.0, 0.3, 1.0);
            }

            this.zones.setAnchor(this.position());
            this.zones.tick();
            this.plants.tick();
            this.arena.tick(sw);

            for (Lingering effect : List.copyOf(this.lingering)) {
               if (effect.tick(this)) {
                  this.lingering.remove(effect);
               }
            }

            if (!this.spawned) {
               this.spawned = true;
               Optional.ofNullable(sw.getNearestPlayer(this, 120.0)).ifPresent(p -> this.faceTowards(p, 360.0F));
               this.setState(QumaraState.SPAWN, "spawn", "lengua_idle_rage");
            }

            this.updateBar(sw);
            if (this.tickCount % 40 == 0 && Boolean.getBoolean("qumara.capturas")) {
               System.out.println("QDBG state=" + this.state() + " t=" + this.ticksInState + " target=" + this.brain.target() + " cd=" + this.cooldown + " pending=" + this.pendingType + " players=" + this.players().size());
            }
            switch (this.state()) {
               case SPAWN:
                  this.introTick(sw);
                  break;
               case IDLE:
                  this.idleTick();
                  break;
               case ATTACK:
                  this.attackTick();
                  break;
               case STUN:
                  if (++this.ticksInState >= 80) {
                     this.cooldown = 14;
                     this.poise = 0.0F;
                     this.setState(QumaraState.IDLE, "idle", null);
                  }
                  break;
               case FURY:
                  this.furyTick(sw);
            }

            this.ambient(sw);
            this.poise = Math.max(0.0F, this.poise - 0.04F);
         }
      }
   }

   private void init(ServerLevel sw) {
      if (this.zones == null) {
         this.zones = new DangerZoneManager(sw);
         this.plants = new PlantManager(sw);
         this.brain = new QumaraBrain(this);
         if (!this.arenaLoaded) {
            this.arenaLoaded = true;
         }

         this.nextIdleSound = 40;
         if (this.spawned && this.state() == QumaraState.SPAWN) {
            this.setState(QumaraState.IDLE, "idle", null);
         }

         if (!this.arena.isEmpty()) {
            this.arena.scheduleRestore(0L);
         }
      }
   }

   private void introTick(ServerLevel sw) {
      int t = this.ticksInState++;
      Vec3 c = this.position();
      if (t == 0) {
         this.startCinematic(sw);
      }

      if (this.cinematicCamera != null && this.cinematicCamera.isAlive()) {
         QumaraCinematic.updateCamera(this.cinematicCamera, this, t);
      }

      if (t >= 24 && t < 160 && (t - 24) % 5 == 0) {
         for (int i = 0; i < 3; i++) {
            double a = this.rng.nextDouble() * Math.PI * 2.0;

            for (double d = 1.5; d < 3.5 + t * 0.06; d += 0.5) {
               sw.sendParticles(Vfx.DIRT, c.x + Math.cos(a) * d, c.y + 0.1, c.z + Math.sin(a) * d, 2, 0.08, 0.03, 0.08, 0.03);
            }
         }

         sw.sendParticles(Vfx.BROWN_DUST, c.x, c.y + 0.4, c.z, 6, 3.0, 0.2, 3.0, 0.0);
      }

      if (t >= 112 && t < 184 && (t - 112) % 12 == 0) {
         sw.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, c.x, c.y + 1.5, c.z, 8, 4.0, 0.8, 4.0, 0.0);
         sw.sendParticles(Vfx.LEAVES, c.x, c.y + 2.5, c.z, 5, 3.5, 1.2, 3.5, 0.02);
      }

      if (t == 24) {
         this.sound(ModSounds.CINEMATIC_RUMBLE, 6.0F, 0.8F);
         this.sound(ModSounds.CINEMATIC_CRACK, 5.0F, 0.6F);
         QumaraNetworking.shake(sw, c, 192.0, 70, 0.22F, this.getId(), 120);
      }

      if (t >= 120 && t < 160 && t % 8 == 0) {
         Vfx.burst(sw, Vfx.DIRT, c.add(0.0, 0.3, 0.0), 12, 2.6, 0.12);
         Vfx.burst(sw, Vfx.STONE, c.add(0.0, 0.3, 0.0), 5, 2.0, 0.2);
      }

      if (t == 88) {
         this.setCinematicMainAnimation("grab_r");
         this.setCinematicTongueAnimation("lengua_atacar");
         this.sound(ModSounds.CINEMATIC_ARM, 4.0F, 0.6F);
      }

      if (t >= 88 && t < 124 && (t - 88) % 6 == 0) {
         Vec3 hand = this.handPos("grab_r", t - 88);
         if (hand != null) {
            Vfx.burst(sw, Vfx.PURPLE_DUST, hand, 4, 0.3, 0.015);
         }
      }

      if (t == 110) {
         this.sound(ModSounds.CINEMATIC_RUMBLE, 6.0F, 0.55F);
         this.sound(ModSounds.CINEMATIC_ROOTS, 4.0F, 0.6F);
         QumaraNetworking.shake(sw, c, 192.0, 50, 0.6F, this.getId(), 60);
      }

      if (t == 124) {
         Vec3 hand = this.handPos("grab_r", t - 88);
         this.sound(ModSounds.CINEMATIC_GRAB, 5.0F, 0.62F);
         if (hand != null) {
            Vfx.burst(sw, Vfx.PINK_DUST, hand, 18, 0.5, 0.04);
            Vfx.burst(sw, Vfx.LEAVES, hand, 8, 0.45, 0.12);
         }

         QumaraNetworking.shake(sw, c, 168.0, 10, 0.24F, this.getId(), 8);
      }

      if (t == 136) {
         this.sound(ModSounds.CINEMATIC_BREATH, 3.2F, 0.62F);
      }

      if (t == 136) {
         this.setCinematicMainAnimation("grip_throw");
         this.setCinematicTongueAnimation("lengua_devorar");
         this.sound(ModSounds.CINEMATIC_SQUEEZE, 4.0F, 0.66F);
      }

      if (t == 150) {
         this.sound(ModSounds.CINEMATIC_ARM, 4.0F, 0.5F);
      }

      if (t >= 136 && t < 196 && (t - 136) % 12 == 0) {
         Vec3 hand = this.handPos("grip_throw", t - 136);
         if (hand != null) {
            Vfx.burst(sw, Vfx.PINK_DUST, hand, 4, 0.35, 0.015);
         }
      }

      if (t == 196) {
         this.sound(ModSounds.CINEMATIC_WHOOSH, 5.0F, 0.52F);
         QumaraNetworking.shake(sw, c, 168.0, 8, 0.28F, this.getId(), 6);
      }

      if (t == 210) {
         this.sound(ModSounds.CINEMATIC_IMPACT, 8.0F, 0.7F);
         this.sound(ModSounds.CINEMATIC_CRACK, 5.0F, 0.7F);
         QumaraNetworking.shake(sw, c, 192.0, 25, 1.0F, -1, 0);
         Vfx.slamImpact(sw, c.add(this.forward().scale(37.44F)));
         Vfx.blockLaunch(sw, c.add(this.forward().scale(26.519999)).add(0.0, 8.58, 0.0), 22);
      }

      if (t == 172) {
         this.sound(ModSounds.CINEMATIC_BREATH, 3.5F, 0.68F);
         Vfx.burst(sw, Vfx.LEAVES, c.add(0.0, 32.418749, 0.0), 18, 2.8, 0.1);
      }

      if (t == 214) {
         this.setCinematicMainAnimation("drag");
         this.setCinematicTongueAnimation("lengua_rugir");
         this.sound(ModSounds.CINEMATIC_DRAG, 5.0F, 0.58F);
         QumaraNetworking.shake(sw, c, 168.0, 14, 0.36F, this.getId(), 12);
      }

      if (t >= 214 && t < 286 && (t - 214) % 4 == 0) {
         Vec3 hand = this.handPos("drag", t - 214);
         if (hand != null) {
            double y = this.groundY(hand.x, hand.z);
            Vec3 trail = new Vec3(hand.x, y + 0.2, hand.z);
            Vfx.burst(sw, Vfx.DIRT, trail, 5, 0.55, 0.12);
            Vfx.burst(sw, Vfx.LEAVES, trail.add(0.0, 0.45, 0.0), 3, 0.7, 0.08);
            if ((t - 214) % 8 == 0) {
               Vfx.rootEruption(sw, trail);
            }
         }
      }

      if (t == 286) {
         this.setCinematicMainAnimation("taunt");
         this.sound(ModSounds.CINEMATIC_BREATH, 4.0F, 0.58F);
      }

      if (t == 299) {
         this.setCinematicTongueAnimation(this.tongueIdle());
      }

      if (t == 300) {
         this.setCinematicTongueAnimation("lengua_rugir");
         Vfx.furyAura(sw, c.add(0.0, 42.656248, 0.0));
         Vfx.ring(sw, Vfx.PURPLE_DUST, c.add(0.0, 0.2, 0.0), 11.699999570846558, 56, 0.25, 0.04);
         Vfx.burst(sw, Vfx.LEAVES, c.add(0.0, 32.418749, 0.0), 48, 3.6, 0.18);
         Vfx.blockLaunch(sw, c.add(this.forward().scale(24.96F)).add(0.0, 9.36F, 0.0), 36);
         Vfx.cinematicScream(sw, c.add(0.0, 33.271874, 0.0), 42.119998, 0);
         QumaraNetworking.shake(sw, c, 216.0, 34, 1.05F, -1, 0);
      }

      if (t == 316 || t == 332 || t == 348 || t == 364 || t == 380 || t == 396) {
         Vfx.cinematicScream(sw, c.add(0.0, 33.271874, 0.0), 42.119998, (t - 300) / 16 % 2 + 1);
      }

      if (t >= 300 && t < 400 && t % 3 == 0) {
         Vec3 mouth = c.add(this.forward().scale(9.36F)).add(0.0, 34.978124, 0.0);
         sw.sendParticles(ParticleTypes.DRIPPING_HONEY, mouth.x, mouth.y, mouth.z, 2, 0.28, 0.12, 0.28, 0.0);
      }

      if (t == 330) {
         this.setCinematicMainAnimation("grip_slam");
         this.sound(ModSounds.CINEMATIC_WARNING, 4.5F, 0.58F);
         QumaraNetworking.shake(sw, c, 192.0, 10, 0.28F, this.getId(), 10);
      }

      if (t == 371 || t == 387) {
         Vec3 hand = this.handPos("grip_slam", t - 330);
         Vec3 impact = hand == null
            ? c.add(this.forward().scale(37.44F))
            : new Vec3(hand.x, this.groundY(hand.x, hand.z), hand.z);
         this.sound(ModSounds.CINEMATIC_IMPACT, t == 371 ? 8.0F : 7.0F, t == 371 ? 0.68F : 0.62F);
         this.sound(ModSounds.CINEMATIC_CRACK, 4.5F, 0.7F);
         Vfx.cinematicImpact(sw, impact);
         Vfx.blockLaunch(sw, impact.add(0.0, 0.8, 0.0), t == 371 ? 20 : 16);
         QumaraNetworking.shake(sw, impact, 192.0, t == 371 ? 22 : 18, t == 371 ? 0.78F : 0.68F, -1, 0);
      }

      if (t == 397) {
         Vec3 hand = this.handPos("grip_slam", t - 330);
         Vec3 toss = hand == null ? c.add(this.forward().scale(38.999999)) : hand;
         this.sound(ModSounds.CINEMATIC_TONGUE, 5.0F, 0.52F);
         Vfx.blockLaunch(sw, toss.add(0.0, 1.0, 0.0), 24);
         Vfx.burst(sw, Vfx.LEAVES, toss, 28, 2.4, 0.2);
         QumaraNetworking.shake(sw, toss, 168.0, 14, 0.48F, -1, 0);
      }

      if (t == 400) {
         this.setCinematicTongueAnimation(this.tongueIdle());
      }

      if (t == 400) {
         this.barVisible = true;
      }

      if (t >= 400) {
         this.endCinematic(sw);
         this.cooldown = 200;
         this.setState(QumaraState.IDLE, "idle", null);
      }
   }

   private void startCinematic(ServerLevel sw) {
      if (!this.cinematicStarted) {
         this.cinematicStarted = true;
         this.cinematicCamera = new QumaraCameraEntity(ModEntities.QUMARA_CAMERA, sw);
         this.cinematicCamera.setPermanentlyInvulnerable(true);
         this.cinematicCamera.setOwnerEntityId(this.getId());
         sw.addFreshEntity(this.cinematicCamera);
         QumaraCinematic.start(sw, this.cinematicCamera, this);
         QumaraCinematic.updateCamera(this.cinematicCamera, this, 0);
      }
   }

   private void endCinematic(ServerLevel sw) {
      if (this.cinematicStarted) {
         QumaraCinematic.end(sw, this);
         if (this.cinematicCamera != null) {
            this.cinematicCamera.discard();
         }

         this.cinematicCamera = null;
         this.cinematicStarted = false;
      }
   }

   private void idleTick() {
      this.ticksInState++;
      this.brain.tick();
      ServerPlayer target = this.brain.target();
      if (this.fury() && !this.rage() && this.getHealth() <= this.getMaxHealth() * 0.25F) {
         this.startRage();
      } else if (!this.fury() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
         this.startFury();
      } else if (this.poise >= this.getMaxHealth() * 0.08F) {
         this.poise = 0.0F;
         this.cancelPending();
         this.setState(QumaraState.STUN, "stun", "lengua_idle");
         this.sound(ModSounds.HURT, 4.0F, 0.5F);
      } else {
         if (target != null) {
            this.faceTowards(target, this.pending != null ? 9.0F : 3.5F);
         }

         if (this.cooldown > 0) {
            this.cooldown--;
         } else {
            if (this.forcedNext == null && this.pending == null) {
               AttackType t = this.brain.pick();
               if (t == null) {
                  return;
               }

               this.pendingType = t;
               this.pending = t.create();
               this.aimTicks = 0;
            }

            BossAttack a = this.forcedNext != null ? this.forcedNext : this.pending;
            if (target != null) {
               this.aimTicks++;
               double want = Math.toDegrees(Math.atan2(target.getZ() - this.getZ(), target.getX() - this.getX())) - 90.0;
               double diff = Math.abs(Mth.wrapDegrees(want - this.getYRot()));
               if (diff < 6.0 || this.aimTicks > 24) {
                  this.beginAttack(a);
               }
            }
         }
      }
   }

   private void cancelPending() {
      this.pending = null;
      this.pendingType = null;
      this.forcedNext = null;
   }

   private void beginAttack(BossAttack a) {
      boolean chained = a == this.forcedNext;
      this.current = a;
      this.currentType = chained ? null : this.pendingType;
      this.pending = null;
      this.pendingType = null;
      this.forcedNext = null;
      this.clock = 0.0F;
      a.start(this, this.brain.target());
      this.lastHand = null;
      this.swinging = false;
      if (this.currentType != null) {
         this.brain.used(this.currentType);
      }

      this.setState(QumaraState.ATTACK, a.animation(), a.tongueAnimation());
   }

   private void attackTick() {
      this.ticksInState++;
      float prev = this.clock;
      this.clock = this.clock + (float)this.speed();
      this.current.tick(this, prev, this.clock);
      if (!(this.current instanceof DragAttack)) {
         this.handFx(this.sw());
      }

      if (this.clock >= this.current.total()) {
         BossAttack done = this.current;
         done.end(this);
         BossAttack next = done.next(this);
         this.current = null;
         this.cooldown = next != null ? 4 : (this.rage() ? 10 : (this.fury() ? 15 : 30));
         this.forcedNext = next;
         this.setState(QumaraState.IDLE, "idle", null);
      }
   }

   private void handFx(ServerLevel sw) {
      Vec3 h = this.handPos(this.current.animation(), this.clock);
      if (h == null) {
         this.lastHand = null;
         this.swinging = false;
      } else {
         if (this.lastHand != null) {
            double v = h.distanceTo(this.lastHand);
            if (v > 1.2) {
               Vfx.burst(sw, Vfx.LEAVES, h, 2 + (int)Math.min(8.0, v * 1.5), 0.9, 0.05);
               sw.sendParticles(ParticleTypes.CLOUD, h.x, h.y, h.z, 1, 0.3, 0.3, 0.3, 0.02);
               if (!this.swinging && v > 2.0) {
                  this.swinging = true;
                  this.sound(ModSounds.ARM_WHOOSH, 3.0F, 0.7F + this.rng.nextFloat() * 0.3F);
               }
            } else if (v < 0.6) {
               this.swinging = false;
            }

            if (v > 0.35 && h.y - this.groundY(h.x, h.z) < 2.2) {
               Vfx.burst(sw, Vfx.DIRT, new Vec3(h.x, this.groundY(h.x, h.z) + 0.3, h.z), 4, 1.0, 0.1);
            }
         }

         this.lastHand = h;
      }
   }

   private void startFury() {
      this.cancelPending();
      this.setState(QumaraState.FURY, "fury", "lengua_rugir");
      Vec3 c = this.position();
      this.zones.show(new DangerShape.Circle(c.x, c.z, 70.2F), this.groundY(c.x, c.z), 31, 12, 6);
      this.sound(ModSounds.FURY, 7.0F, 0.88F);
      this.sound(ModSounds.PHASE_SHIFT, 8.0F, 0.9F);
      QumaraNetworking.shake(this.sw(), c, 64.0, 40, 0.7F, this.getId(), 30);
   }

   private void phaseFx(ServerLevel sw, int t, int until, boolean rage) {
      if (t <= until) {
         Vec3 c = this.position();
         double k = 7.8F;

         for (int i = 0; i < 4; i++) {
            double a = t * 0.45 + i * Math.PI / 2.0;
            double h = t % 40 * 0.55 * k * 0.5 + i * 0.4;
            sw.sendParticles(
               rage ? Vfx.PURPLE_DUST : Vfx.AZALEA,
               c.x + Math.cos(a) * 3.2 * k,
               c.y + h,
               c.z + Math.sin(a) * 3.2 * k,
               1,
               0.1,
               0.1,
               0.1,
               0.0
            );
            sw.sendParticles(
               Vfx.LEAVES,
               c.x + Math.cos(a + 1.2) * 4.2 * k,
               c.y + h * 0.8,
               c.z + Math.sin(a + 1.2) * 4.2 * k,
               1,
               0.1,
               0.1,
               0.1,
               0.01
            );
         }

         if (t % 4 == 0) {
            Vfx.ring(sw, Vfx.DIRT, c.add(0.0, 0.2, 0.0), 2.0 + t * 0.35 * k * 0.5, 36, 0.3, 0.05);
         }

         if (t == 10 || t == 18 || t == 26 || rage && (t == 34 || t == 42)) {
            for (int i = 0; i < 8; i++) {
               double a = (Math.PI * 2) * i / 8.0 + t * 0.2;
               double r = (6.0 + 1.5 * (t % 3)) * k;
               Vec3 at = new Vec3(
                  c.x + Math.cos(a) * r, this.groundY(c.x + Math.cos(a) * r, c.z + Math.sin(a) * r), c.z + Math.sin(a) * r
               );
               Vfx.rootEruption(sw, at);
            }

            this.sound(ModSounds.ROOT_BURST, 5.0F, 0.7F);
            this.sound(ModSounds.PLANT_GROW, 4.0F, 0.6F);
            this.shake(10, rage ? 0.7F : 0.5F);
         }
      }
   }

   private void furyTick(ServerLevel sw) {
      if (this.raging) {
         this.rageTick(sw);
      } else {
         int t = this.ticksInState++;
         Vec3 c = this.position();
         if (t % 3 == 0) {
            Vfx.furyAura(sw, c.add(0.0, 42.656248, 0.0));
         }

         this.phaseFx(sw, t, 30, false);
         if (t == 30) {
            this.entityData.set(FURY, true);
         }

         if (t == 31) {
            this.sound(ModSounds.IMPACT, 6.0F, 0.6F);
            this.heavy(6.0F, 0.6F);
            Vfx.slamImpact(sw, c.add(this.forward().scale(37.44F)));
            Vfx.ring(sw, Vfx.PURPLE_DUST, c.add(0.0, 0.2, 0.0), 4.5, 40, 0.2, 0.0);
            this.addLingering(new Shockwave(c, 3.0, 70.199997, 12, 8.0F));
            QumaraNetworking.shake(sw, c, 192.0, 25, 0.9F, -1, 0);
         }

         if (t >= 60) {
            this.cooldown = 20;
            this.forcedNext = new DragAttack(false);
            this.setState(QumaraState.IDLE, "idle", null);
         }
      }
   }

   private void startRage() {
      this.cancelPending();
      this.raging = true;
      this.setState(QumaraState.FURY, "rage", "lengua_rugir");
      Vec3 c = this.position();
      this.zones.show(new DangerShape.Circle(c.x, c.z, 93.599997F), this.groundY(c.x, c.z), 24, 8, 6);
      this.sound(ModSounds.FURY, 8.0F, 0.82F);
      this.sound(ModSounds.PHASE_SHIFT, 9.0F, 0.7F);
      QumaraNetworking.shake(this.sw(), c, 72.0, 60, 0.9F, this.getId(), 40);
   }

   private void rageTick(ServerLevel sw) {
      int t = this.ticksInState++;
      Vec3 c = this.position();
      if (t % 3 == 0) {
         Vfx.furyAura(sw, c.add(0.0, 42.656248, 0.0));
      }

      if (t % 3 == 0) {
         Vfx.burst(sw, Vfx.DIRT, c.add(0.0, 0.3, 0.0), 10, 4.0, 0.2);
      }

      this.phaseFx(sw, t, 56, true);
      if (t == 24) {
         this.entityData.set(RAGE, true);
      }

      if (t == 24 || t == 40 || t == 56) {
         int k = t == 24 ? 0 : (t == 40 ? 1 : 2);
         if (k < 2) {
            this.zones
               .show(new DangerShape.Circle(c.x, c.z, (12.0F + 3.0F * (k + 1)) * 7.8F), this.groundY(c.x, c.z), 16, 8, 6);
         }

         this.sound(ModSounds.IMPACT, 8.0F, 0.5F + 0.1F * k);
         this.heavy(8.0F, 0.5F + 0.1F * k);
         this.sound(ModSounds.EARTH_CRACK, 6.0F, 0.6F);
         Vfx.slamImpact(sw, c.add(this.forward().scale(37.44F)));
         Vfx.slamImpact(sw, c.add(this.right().scale(38.999999)));
         Vfx.slamImpact(sw, c.add(this.right().scale(-38.999999)));
         Vfx.ring(sw, Vfx.PURPLE_DUST, c.add(0.0, 0.2, 0.0), 4.5, 48, 0.2, 0.0);
         this.addLingering(new Shockwave(c, 3.0, (12.0 + 3.0 * k) * 7.8F, 14, 8.0F));
         QumaraNetworking.shake(sw, c, 216.0, 28, 1.0F, -1, 0);
      }

      if (t >= 80) {
         this.raging = false;
         this.cooldown = 14;
         this.forcedNext = new PoisonCloudAttack();
         this.setState(QumaraState.IDLE, "idle", null);
      }
   }

   private void ambient(ServerLevel sw) {
      Vec3 c = this.position();
      if (this.state() != QumaraState.SPAWN) {
         if (this.tickCount % 6 == 0) {
            sw.sendParticles(
               ParticleTypes.FALLING_SPORE_BLOSSOM,
               c.x,
               c.y + 31.2F + this.rng.nextDouble() * 4.0 * 7.8F,
               c.z,
               1,
               25.739999,
               10.14F,
               25.739999,
               0.0
            );
         }

         if (this.state() == QumaraState.IDLE && this.tickCount % 10 == 0) {
            sw.sendParticles(Vfx.LEAVES, c.x, c.y + 15.599999F, c.z, 1, 5.2F, 3.3799999F, 5.2F, 0.01);
         }

         if (this.fury() && this.state() != QumaraState.DEAD && this.tickCount % 3 == 0) {
            Vfx.furyAura(sw, c.add(0.0, 42.656248, 0.0));
         }

         if (this.state() == QumaraState.IDLE || this.state() == QumaraState.STUN) {
            int period = this.rage() ? 40 : (this.fury() ? 60 : 80);
            if (this.tickCount % period == 8) {
               this.sound(ModSounds.BREATH, 2.2F, 0.85F + this.rng.nextFloat() * 0.3F);
               Vec3 m = c.add(this.forward().scale(5.0)).add(0.0, 39.731249, 0.0);
               sw.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, m.x, m.y, m.z, 4, 0.6, 0.3, 0.6, 0.0);
               if (this.fury()) {
                  sw.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, m.x, m.y, m.z, 1, 0.3, 0.2, 0.3, 0.01);
               }
            }

            if (this.tickCount % 160 == 90) {
               this.sound(ModSounds.STEP_HEAVY, 2.5F, 0.8F + this.rng.nextFloat() * 0.3F);
               Vfx.burst(sw, Vfx.DIRT, c.add(this.forward().scale(15.6F)).add(0.0, 0.3, 0.0), 10, 6.499999761581421, 0.05);
               this.shake(6, 0.12F);
            }

            if (--this.nextIdleSound <= 0) {
               this.sound(ModSounds.IDLE, 3.5F, 0.9F + this.rng.nextFloat() * 0.2F);
               this.nextIdleSound = 70 + this.rng.nextInt(60);
            }
         }
      }
   }

   private void updateBar(ServerLevel sw) {
      this.bossBar.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F));
      this.bossBar.setColor(this.fury() ? BossBarColor.RED : BossBarColor.PINK);
      if (this.barVisible) {
         for (ServerPlayer p : sw.players()) {
            boolean near = p.distanceToSqr(this) <= 6400.0 && (!p.isSpectator() || QumaraCinematic.isParticipant(p, this));
            if (near && !this.bossBar.getPlayers().contains(p)) {
               this.bossBar.addPlayer(p);
            } else if (!near && this.bossBar.getPlayers().contains(p)) {
               this.bossBar.removePlayer(p);
            }
         }
      }
   }

   public void faceTowards(Entity t, float maxStep) {
      double dx = t.getX() - this.getX();
      double dz = t.getZ() - this.getZ();
      float want = (float)(Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
      float y = Mth.approachDegrees(this.getYRot(), want, maxStep);
      this.setYRot(y);
      this.setYBodyRot(y);
      this.setYHeadRot(y);
      this.yRotO = y;
      this.yBodyRotO = y;
      this.yHeadRotO = y;
   }

   public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) {
      if (this.level().isClientSide()) {
         return false;
      } else if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return super.hurtServer(level, source, amount);
      } else {
         QumaraState s = this.state();
         if (s != QumaraState.SPAWN && s != QumaraState.FURY && s != QumaraState.DEAD) {
            amount = (float)(amount / this.divisor);
            amount = Math.min(amount, (float)(this.getMaxHealth() * 0.02));
            this.setInvulnerableTime(0);
            boolean r = super.hurtServer(level, source, amount);
            if (r) {
               this.poise += amount;
               if (this.brain != null && source.getEntity() instanceof ServerPlayer p) {
                  this.brain.registerDamage(p, amount);
               }

               if ((s == QumaraState.IDLE || s == QumaraState.STUN) && this.tickCount - this.lastHurtAnim >= 12) {
                  this.lastHurtAnim = this.tickCount;
                  this.entityData.set(HURT_SEQ, (Integer)this.entityData.get(HURT_SEQ) + 1);
               }
            }

            return r;
         } else {
            return false;
         }
      }
   }

   public void die(DamageSource source) {
      super.die(source);
      if (!this.level().isClientSide()) {
         if (this.level() instanceof ServerLevel sw) {
            this.endCinematic(sw);
         }

         this.deathTime = 0;
         this.current = this.pending = this.forcedNext = null;
         this.currentType = this.pendingType = null;
         this.lastHand = null;
         this.swinging = false;
         this.cleanup();
         this.barVisible = false;
         this.bossBar.removeAllPlayers();
         this.setState(QumaraState.DEAD, "death", "lengua_morir");
         this.sound(ModSounds.DEATH, 7.0F, 0.7F);
         this.sound(ModSounds.DEATH_ROAR, 9.0F, 0.8F);
         this.shake(60, 0.5F);
      }
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.level() instanceof ServerLevel sw) {
         Vec3 var3 = this.position();
         if (this.deathTime % 3 == 0) {
            Vfx.burst(sw, Vfx.LEAVES, var3.add(0.0, 4.0, 0.0), 12, 2.5, 0.06);
            Vfx.burst(sw, Vfx.GREEN_DUST, var3.add(0.0, 5.0, 0.0), 8, 2.0, 0.02);
         }

         if (this.deathTime % 2 == 0) {
            sw.sendParticles(Vfx.LEAVES, var3.x, var3.y + 14.0, var3.z, 3, 6.499999761581421, 2.0, 6.499999761581421, 0.02);
         }

         if (this.deathTime == 20 || this.deathTime == 35) {
            Vfx.ring(sw, Vfx.GREEN_DUST, var3.add(0.0, 1.0, 0.0), 10.4F, 48, 0.4, 0.02);
            this.sound(ModSounds.SQUEEZE, 4.0F, 0.5F);
            this.shake(14, 0.35F);
         }

         if (this.deathTime == 60) {
            this.sound(ModSounds.IMPACT, 5.0F, 0.5F);
            this.heavy(6.0F, 0.5F);
            this.shake(30, 0.7F);
            Vfx.slamImpact(sw, var3.add(this.forward().scale(31.2F)));
            Vfx.ring(sw, Vfx.DIRT, var3.add(0.0, 0.3, 0.0), 15.599999F, 60, 0.3, 0.2);
         }

         if (this.deathTime == 100) {
            Vfx.gardenBloom(sw, var3.add(0.0, 3.0, 0.0));
            Vfx.burst(sw, Vfx.AZALEA, var3.add(0.0, 6.0, 0.0), 80, 5.0, 0.2);
            this.sound(ModSounds.GARDEN_BLOOM, 6.0F, 0.6F);
            this.sound(ModSounds.PLANT_GROW, 5.0F, 0.5F);
         }

         if (this.deathTime == 40) {
            this.sound(ModSounds.EARTH_CRACK, 4.0F, 0.6F);
         }

         if (this.deathTime >= 110) {
            ExperienceOrb.award(sw, var3, 12000);
            sw.broadcastEntityEvent(this, (byte)60);
            this.remove(RemovalReason.KILLED);
         }
      }
   }

   private void cleanup() {
      if (this.zones != null) {
         this.zones.clear();
      }

      if (this.plants != null) {
         this.plants.clearAll();
      }

      if (this.level() instanceof ServerLevel sw) {
         this.arena.restoreAll(sw);
      }

      this.lingering.clear();
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide()) {
         if (this.level() instanceof ServerLevel sw) {
            this.endCinematic(sw);
         }

         this.bossBar.removeAllPlayers();
         if (reason.shouldDestroy()) {
            this.cleanup();
         } else if (this.zones != null) {
            this.zones.clear();
         }
      }

      super.remove(reason);
   }

   public void travel(Vec3 movementInput) {
   }

   public boolean isPushable() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return this.state() != QumaraState.DEAD;
   }

   public void knockback(double strength, double x, double z) {
   }

   public void push(Entity entity) {
   }

   public boolean canBeAffected(MobEffectInstance effect) {
      return false;
   }

   public boolean shouldDespawnInPeaceful() {
      return false;
   }

   public boolean requiresCustomPersistence() {
      return true;
   }

   public boolean removeWhenFarAway(double distanceSquared) {
      return false;
   }

   public void playAmbientSound() {
   }

   public boolean fireImmune() {
      return true;
   }

   public AABB getBoundingBoxForCulling() {
      return this.getBoundingBox().inflate(85.799997, 23.399999F, 85.799997).expandTowards(0.0, 46.799997F, 0.0);
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return ModSounds.HURT;
   }

   protected void playHurtSound(DamageSource source) {
      if (this.tickCount - this.lastHurtSound >= 8) {
         this.lastHurtSound = this.tickCount;
         super.playHurtSound(source);
      }
   }

   protected SoundEvent getDeathSound() {
      return null;
   }

   public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput nbt) {
      super.addAdditionalSaveData(nbt);
      nbt.putBoolean("Spawned", this.spawned);
      nbt.putBoolean("Fury", this.fury());
      nbt.putBoolean("Rage", this.rage());
      net.minecraft.nbt.CompoundTag arenaTag = new net.minecraft.nbt.CompoundTag();
      this.arena.write(arenaTag);
      nbt.store("Arena", net.minecraft.nbt.CompoundTag.CODEC, arenaTag);
   }

   public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput nbt) {
      super.readAdditionalSaveData(nbt);
      this.spawned = nbt.getBooleanOr("Spawned", false);
      this.entityData.set(FURY, nbt.getBooleanOr("Fury", false));
      this.entityData.set(RAGE, nbt.getBooleanOr("Rage", false));
      this.arena.read(nbt.read("Arena", net.minecraft.nbt.CompoundTag.CODEC).orElseGet(net.minecraft.nbt.CompoundTag::new));
      this.barVisible = this.spawned;
      if (this.spawned) {
         this.setState(QumaraState.IDLE, "idle", null);
      }
   }

   public Vec3 handPos(String anim, float clock) {
      float[] h = QumaraRig.get().handAt(anim, clock / 20.0F);
      if (h == null) {
         return null;
      } else {
         double k = 0.24375F;
         return this.position()
            .add(this.forward().scale(h[2] * k))
            .add(this.right().scale(-h[0] * k))
            .add(0.0, h[1] * k, 0.0);
      }
   }
}
