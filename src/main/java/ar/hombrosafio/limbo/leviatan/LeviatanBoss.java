package ar.hombrosafio.limbo.leviatan;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.gleba.GlebaCombat;
import ar.hombrosafio.gleba.nonato.NonatoCuePayload;
import ar.hombrosafio.limbo.LimboContent;
import ar.hombrosafio.limbo.LimboGhost;
import ar.hombrosafio.limbo.LimboHearts;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class LeviatanBoss extends PathfinderMob {
   public static final double ARENA = 45.0;
   public static final double EDGE = 48.0;
   public static final double ORBIT = 60.0;
   public static final double BODY = 60.0;
   public static final double SHORE = 52.0;
   public static final double CRUISE = 54.0;
   public static final int SEA = 35;
   public static final int VIEW = 130;
   public static final int CHARGE_FUSE = 34;
   public static final int SPIT_FUSE = 30;
   public static final int WAVE_FUSE = 30;
   public static final int WAVE_TIME = 80;
   public static final int TIDE_FUSE = 40;
   public static final int TIDE_HOLD = 200;
   public static final int TIDE_FALL = 30;
   public static final int PULL_TIME = 80;
   public static final int GRAB_TIME = 110;
   public static final int STUN = 60;
   public static final float CHARGE_HEARTS = 12.0F;
   public static final float SPIT_HEARTS = 12.0F;
   public static final float WAVE_HEARTS = 6.0F;
   public static final float TIDE_HEARTS = 3.0F;
   public static final float BITE_HEARTS = 5.0F;
   public static final double CHARGE_DEPTH = 34.0;
   public static final double SPIT_RADIUS = 3.5;
   public static final double TIDE_HEIGHT = 2.5;
   public static final double WAVE_CLEAR = 0.9;
   public static final int MAX_SPITS = 8;
   public static final int MAX_GHOSTS = 12;
   public static final int MAX_ALIVE_GHOSTS = 16;
   public static final int BODY_PARTS = 12;
   static final int PURPLE = 11816191;
   static final int DEEP = 6954928;
   static final int PALE = 15124735;
   static final int BLACK = 2755136;
   private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(LeviatanBoss.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> JAW = SynchedEntityData.defineId(LeviatanBoss.class, EntityDataSerializers.FLOAT);
   private static final Set<LeviatanBoss> SHOWN = Collections.newSetFromMap(new WeakHashMap());
   private static long serverTicks;
   private ServerBossEvent bar;
   private long lastTick;
   private Vec3 center;
   private final ArrayDeque<Vec3> wake = new ArrayDeque();
   private final List<LeviatanBoss.Charge> charges = new ArrayList();
   private final List<LeviatanBoss.Spit> spits = new ArrayList();
   private final List<LeviatanBoss.Wave> waves = new ArrayList();
   private final List<LeviatanBoss.Tide> tides = new ArrayList();
   private double orbitDir = 1.0;
   private int cooldown = 90;
   private int stunned;
   private LeviatanBoss.Attack last;
   private LivingEntity grabbed;
   private int grabTicks;
   private float grabHealth;
   private final Set<UUID> hitThisTick = new HashSet();
   static final double LANE = 4.0;
   static final double LANE_BITE = 3.2;
   private int rise;
   private int biteRun;
   private double riseNow;
   private int pull;
   private final List<LeviatanPart> bodyParts = new ArrayList();
   static final double LANDFALL = 3.0;
   private Vec3 heading;
   private double speed;
   static final double ACCEL = 0.06;
   static final double TURN = 3.5;
   private float jawNow;
   private float jawBefore;
   static final int BITE_RUN = 300;
   static final double PULL_STRENGTH = 0.75;

   public LeviatanBoss(EntityType<? extends LeviatanBoss> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
      this.setPersistenceRequired();
      this.xpReward = 0;
   }

   private ServerBossEvent bar() {
      if (this.bar == null) {
         this.bar = new ServerBossEvent(Component.translatable("boss.hombrosafio.leviatan"), BossBarColor.PURPLE, BossBarOverlay.NOTCHED_10);
      }

      return this.bar;
   }

   private void hideBar() {
      if (this.bar != null) {
         this.bar.removeAllPlayers();
      }

      SHOWN.remove(this);
   }

   public static void registerBars() {
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         serverTicks++;

         for (LeviatanBoss boss : new ArrayList(SHOWN)) {
            if (boss.isRemoved() || serverTicks - boss.lastTick > 5L) {
               boss.hideBar();
            }
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> SHOWN.clear());
   }

   public boolean barShownTo(ServerPlayer p) {
      return this.bar != null && this.bar.getPlayers().contains(p);
   }

   public int phase() {
      return (Integer)this.entityData.get(PHASE);
   }

   public float jawTarget() {
      return (Float)this.entityData.get(JAW);
   }

   public Vec3 center() {
      return this.center == null ? this.position() : this.center;
   }

   public double floor() {
      return this.center().y;
   }

   public List<Vec3> wake() {
      return List.copyOf(this.wake);
   }

   public boolean busy() {
      return this.rise > 0 || this.biteRun > 0 || this.pull > 0 || this.grabbed != null;
   }

   public LivingEntity grabbed() {
      return this.grabbed;
   }

   public String ownerTag() {
      return "leviatan_" + this.getUUID();
   }

   public void prepare(Vec3 center) {
      this.center = center;
      this.applyHealth(true);
      this.entityData.set(PHASE, 1);
      this.stunned = 80;
      this.cooldown = 60;
      this.setPos(this.at(0.0, 58.0, 31.0));
      this.heading = null;
      this.speed = 0.3;
      this.rear(60, 1.0F);
      this.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 6.0F, 0.5F);
      this.sound(SoundEvents.WARDEN_ROAR, 6.0F, 0.5F);
      this.cue("NYXAROTH EMERGE", 11816191, 1.4F, 0.4F);
   }

   public void applyHealth(boolean fill) {
      float fraction = this.getHealth() / Math.max(1.0F, this.getMaxHealth());
      this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LeviatanWorld.data().hearts * 2.0);
      this.setHealth(fill ? this.getMaxHealth() : Math.max(1.0F, fraction * this.getMaxHealth()));
   }

   public double getAttributeValue(Holder<Attribute> attribute) {
      return attribute.equals(Attributes.MAX_HEALTH)
         ? Math.clamp(this.getAttributes().getBaseValue(attribute), 2.0, 2000000.0)
         : super.getAttributeValue(attribute);
   }

   private Vec3 at(double angle, double radius, double y) {
      Vec3 c = this.center();
      return new Vec3(c.x + Math.cos(angle) * radius, y, c.z + Math.sin(angle) * radius);
   }

   private double angleOf(Entity e) {
      return Math.atan2(e.getZ() - this.center().z, e.getX() - this.center().x);
   }

   private void openJaw(float open) {
      this.entityData.set(JAW, open);
   }

   public boolean exposed() {
      return this.getY() > 34.0;
   }

   public boolean invulnerableNow() {
      return this.stunned > 0 || this.phase() == 0;
   }

   public static float rawForLimbo(float health) {
      if (health <= 5.04F) {
         return health / 0.072F;
      } else {
         return health <= 45.96F ? (float)((0.072 + Math.sqrt(0.005184 + 0.00822857 * health)) / 0.00411429) : health / 0.2736F;
      }
   }

   private float raw(float hearts) {
      return rawForLimbo(hearts * 2.0F) * (1.0F + (Math.max(1, this.phase()) - 1) * 0.15F);
   }

   private void hit(ServerLevel l, LivingEntity p, float hearts) {
      if (this.hitThisTick.add(p.getUUID())) {
         P.hurtServer(p, l, GlebaCombat.source(this, false), this.raw(hearts));
      }
   }

   private static void drain(LivingEntity p) {
      if (p instanceof ServerPlayer sp) {
         LimboHearts.drain(sp);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      if (this.invulnerableNow()) {
         return false;
      } else {
         return source.getEntity() != null && P.entityTags(source.getEntity()).contains(this.ownerTag())
            ? false
            : this.landed(super.hurt(source, amount));
      }
   }

   private boolean landed(boolean hurt) {
      this.damageCooldownTime = 0;
      return hurt;
   }

   boolean hurtFromPart(ServerLevel level, DamageSource source, float amount) {
      if (this.invulnerableNow()) {
         return false;
      } else {
         return source.getEntity() != null && P.entityTags(source.getEntity()).contains(this.ownerTag())
            ? false
            : this.landed(super.hurt(source, amount));
      }
   }

   public boolean canBreatheUnderwater() {
      return true;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public List<ServerPlayer> participants() {
      if (this.level() instanceof ServerLevel l) {
         Vec3 var3 = this.center();
         return l.players().stream().filter(p -> !p.isSpectator() && !p.isCreative() && p.isAlive() && p.distanceToSqr(var3) < 8100.0).toList();
      } else {
         return List.of();
      }
   }

   public List<LivingEntity> targets() {
      if (this.level() instanceof ServerLevel l) {
         ArrayList var6 = new ArrayList(this.participants());
         Vec3 c = this.center();
         double r = 90.0;
         var6.addAll(
            l.getEntitiesOfClass(
               LivingEntity.class,
               new AABB(c.x - r, c.y - 40.0, c.z - r, c.x + r, c.y + 40.0, c.z + r),
               e -> e.isAlive() && P.entityTags(e).contains("leviatan_dummy")
            )
         );
         return var6;
      } else {
         return List.of();
      }
   }

   private static boolean grounded(LivingEntity p, double floor) {
      return p.getY() < floor + 1.3 && p.getY() > floor - 1.5;
   }

   private void sound(SoundEvent event, float volume, float pitch) {
      this.level().playSound(null, this.getX(), this.getY(), this.getZ(), event, SoundSource.HOSTILE, volume, pitch);
   }

   private void sound(Vec3 pos, SoundEvent event, float volume, float pitch) {
      this.level().playSound(null, pos.x, pos.y, pos.z, event, SoundSource.HOSTILE, volume, pitch);
   }

   private void cue(String text, int color, float shake, float flash) {
      if (this.level() instanceof ServerLevel l) {
         for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(this.center()) < 16900.0) {
               cue(p, text, color, shake, flash);
            }
         }
      }
   }

   private static void cue(LivingEntity e, String text, int color, float shake, float flash) {
      if (e instanceof ServerPlayer p) {
         if (ServerPlayNetworking.canSend(p, NonatoCuePayload.TYPE)) {
            ServerPlayNetworking.send(p, new NonatoCuePayload(text, color, shake, flash));
         }
      }
   }

   private static void shove(LivingEntity p, Vec3 push) {
      p.push(push.x, push.y, push.z);
      if (p instanceof ServerPlayer sp) {
         sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
      }
   }

   public void tick() {
      super.tick();
      this.setNoGravity(true);
      this.noPhysics = true;
      if (this.level().isClientSide()) {
         this.jawBefore = this.jawNow;
         this.jawNow = this.jawNow + (this.jawTarget() - this.jawNow) * 0.18F;
         this.record();
      } else if (!this.isDeadOrDying() && !this.isRemoved()) {
         if (this.center == null) {
            this.center = this.position();
         }

         ServerLevel l = (ServerLevel)this.level();
         this.swim();
         this.record();
         if (this.phase() > 0) {
            this.tickBody(l);
         }

         List<ServerPlayer> viewers = l.players().stream().filter(p -> p.distanceToSqr(this.center()) < 16900.0).toList();
         this.lastTick = serverTicks;
         ServerBossEvent bar = this.bar();

         for (ServerPlayer p : new ArrayList(bar.getPlayers())) {
            if (!viewers.contains(p)) {
               bar.removePlayer(p);
            }
         }

         if (this.phase() > 0) {
            viewers.forEach(bar::addPlayer);
            if (!viewers.isEmpty()) {
               SHOWN.add(this);
            }
         }

         bar.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
         if (this.phase() != 0) {
            List<ServerPlayer> players = this.participants();
            int due = this.getHealth() <= this.getMaxHealth() * 0.25F ? 3 : (this.getHealth() <= this.getMaxHealth() * 0.6F ? 2 : 1);
            if (due > this.phase()) {
               this.advance(due);
            }

            this.hitThisTick.clear();
            this.tickHazards(l, this.targets());
            this.tickGrab(l);
            this.tickBite();
            this.tickPull(l);
            if (this.stunned > 0) {
               this.stunned--;
            } else {
               if (LeviatanWorld.data().automatic && !this.targets().isEmpty() && !this.busy() && this.grabbed == null && --this.cooldown <= 0) {
                  LeviatanBoss.Attack first = this.choose();
                  this.perform(first);
                  if (this.phase() == 3 && first.moves && this.getRandom().nextBoolean()) {
                     this.perform(this.tides.isEmpty() && this.getRandom().nextBoolean() ? LeviatanBoss.Attack.TIDE : LeviatanBoss.Attack.ROAR);
                  }
                  this.cooldown = switch (this.phase()) {
                     case 2 -> 70;
                     case 3 -> 50;
                     default -> 90;
                  };
               }
            }
         }
      } else {
         this.hideBar();
      }
   }

   private void swim() {
      Vec3 c = this.center();
      double here = Math.atan2(this.getZ() - c.z, this.getX() - c.x);
      double ahead = here + this.orbitDir * 0.22;
      double lane = LeviatanWorld.edge(ahead) + (this.biteRun > 0 ? 3.2 : 4.0);
      double pace = this.biteRun > 0 ? 1.25 : 0.62;
      this.riseNow = this.riseNow + Math.clamp((this.rise > 0 ? 3.4 : 0.0) - this.riseNow, -0.12, 0.12);
      Vec3 target = this.at(ahead, lane, 35.4 + Math.sin(this.tickCount * 0.05) * 0.4 + this.riseNow);
      if (this.heading == null) {
         this.heading = new Vec3(-Math.sin(here) * this.orbitDir, 0.0, Math.cos(here) * this.orbitDir);
      }

      Vec3 want = target.subtract(this.position());
      if (want.lengthSqr() > 1.0E-6) {
         this.heading = turn(this.heading, want.normalize(), 3.5);
      }

      this.speed = this.speed + Math.clamp(pace - this.speed, -0.06, 0.06);
      this.setPos(this.position().add(this.offIsland(this.heading.scale(this.speed))));
      this.setDeltaMovement(Vec3.ZERO);
      this.face(this.heading);
      if (this.rise > 0 && --this.rise == 0 && this.grabbed == null && this.biteRun == 0) {
         this.openJaw(0.0F);
      }
   }

   private void rear(int ticks, float jaw) {
      this.rise = Math.max(this.rise, ticks);
      this.openJaw(jaw);
   }

   private Vec3 offIsland(Vec3 step) {
      Vec3 c = this.center();
      double nx = this.getX() + step.x - c.x;
      double nz = this.getZ() + step.z - c.z;
      double r = Math.hypot(nx, nz);
      double limit = LeviatanWorld.edge(Math.atan2(nz, nx)) + 3.0;
      if (!(r >= limit) && !(r < 1.0E-6)) {
         double ux = nx / r;
         double uz = nz / r;
         double inward = step.x * ux + step.z * uz;
         return inward < 0.0 ? step.subtract(ux * inward, 0.0, uz * inward) : step;
      } else {
         return step;
      }
   }

   private static Vec3 turn(Vec3 from, Vec3 to, double degrees) {
      double cos = Math.clamp(from.dot(to), -1.0, 1.0);
      double angle = Math.acos(cos);
      double max = Math.toRadians(degrees);
      if (angle <= max) {
         return to;
      }

      Vec3 axis = from.cross(to);
      if (axis.lengthSqr() < 1.0E-8) {
         axis = new Vec3(0.0, 1.0, 0.0);
      }

      axis = axis.normalize();
      Vec3 turned = from.scale(Math.cos(max)).add(axis.cross(from).scale(Math.sin(max))).add(axis.scale(axis.dot(from) * (1.0 - Math.cos(max))));
      return turned.normalize();
   }

   private void face(Vec3 dir) {
      if (!(dir.lengthSqr() < 1.0E-4)) {
         float yaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
         float pitch = (float)(-Math.toDegrees(Math.atan2(dir.y, Math.hypot(dir.x, dir.z))));
         pitch = Math.clamp(pitch, -70.0F, 70.0F);
         this.setYRot(yaw);
         this.setYHeadRot(yaw);
         this.setYBodyRot(yaw);
         this.setXRot(pitch);
      }
   }

   public float jaw(float partial) {
      return this.jawBefore + (this.jawNow - this.jawBefore) * partial;
   }

   private void record() {
      Vec3 here = this.position();
      if (this.wake.isEmpty() || ((Vec3)this.wake.peekFirst()).distanceToSqr(here) > 0.09) {
         this.wake.addFirst(here);
      }

      double length = 0.0;
      Vec3 prev = null;
      int keep = 0;

      for (Vec3 p : this.wake) {
         if (prev != null) {
            length += prev.distanceTo(p);
         }

         prev = p;
         keep++;
         if (length > 66.0) {
            break;
         }
      }

      while (this.wake.size() > keep) {
         this.wake.removeLast();
      }
   }

   public Vec3 alongBody(double distance) {
      Vec3 prev = this.position();
      double left = distance;

      for (Vec3 p : this.wake) {
         double d = prev.distanceTo(p);
         if (d >= left && d > 0.0) {
            return prev.add(p.subtract(prev).scale(left / d));
         }

         left -= d;
         prev = p;
      }

      Vec3 back = Vec3.directionFromRotation(this.getXRot(), this.getYRot()).scale(-1.0);
      return prev.add(back.scale(left));
   }

   private void advance(int phase) {
      this.entityData.set(PHASE, phase);
      this.stunned = 60;
      this.cooldown = 30;
      this.release(false);
      this.rear(50, 1.0F);
      this.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 7.0F, 0.45F);
      this.sound(SoundEvents.WARDEN_ROAR, 7.0F, 0.45F);
      if (this.level() instanceof ServerLevel l) {
         l.getServer()
            .getPlayerList()
            .broadcastSystemMessage(
               Component.literal(phase == 2 ? "Nyxaroth se enfurece: el agua del Limbo hierve." : "Nyxaroth se desgarra: el mar se vuelve negro.")
                  .withStyle(ChatFormatting.DARK_PURPLE),
               false
            );
         LeviatanHazard.spawn(l, this, 4, this.position(), 0, 60, phase == 3 ? 1.6F : 1.2F, 0.0F, 0.0F);
      }

      this.cue(phase == 2 ? "FASE 2: SE ENFURECE" : "FASE FINAL: EL MAR SE VUELVE NEGRO", 11816191, 1.8F, 0.6F);
   }

   private LeviatanBoss.Attack choose() {
      ArrayList<LeviatanBoss.Attack> options = new ArrayList(
         List.of(
            LeviatanBoss.Attack.CHARGE,
            LeviatanBoss.Attack.CHARGE,
            LeviatanBoss.Attack.SPIT,
            LeviatanBoss.Attack.SPIT,
            LeviatanBoss.Attack.WAVE,
            LeviatanBoss.Attack.PULL
         )
      );
      if (this.phase() >= 2) {
         options.add(LeviatanBoss.Attack.ROAR);
         if (this.tides.isEmpty()) {
            options.add(LeviatanBoss.Attack.TIDE);
         }
      }

      if (this.phase() >= 3) {
         options.add(LeviatanBoss.Attack.SWALLOW);
      }

      options.removeIf(a -> a == this.last);
      LeviatanBoss.Attack choice = (LeviatanBoss.Attack)options.get(this.getRandom().nextInt(options.size()));
      this.last = choice;
      return choice;
   }

   public void perform(LeviatanBoss.Attack attack) {
      if (this.level() instanceof ServerLevel l && this.isAlive() && this.phase() != 0) {
         List<ServerPlayer> players = this.participants();
         double here = this.angleOf(this);
         switch (attack) {
            case CHARGE: {
               double width = this.phase() >= 2 ? 6.5 : 5.0;
               double angle = here + this.orbitDir * 0.35;
               this.charges.add(new LeviatanBoss.Charge(angle, width));
               this.rear(44, 1.0F);
               this.sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 6.0F, 0.5F);
               LeviatanHazard.spawn(l, this, 0, this.at(angle, 45.0, this.floor()), 34, 54, 34.0F, (float)width, (float)angle);
               this.cue("CHORRO: ¡SALÍ DE LA FRANJA!", 11816191, 0.3F, 0.0F);
               break;
            }
            case SPIT:
               this.rear(46, 1.0F);
               this.sound(SoundEvents.ELDER_GUARDIAN_HURT, 6.0F, 0.5F);
               this.sound(SoundEvents.LLAMA_SPIT, 6.0F, 0.4F);
               this.cue("ESCUPITAJO: ¡SALÍ DE LOS CÍRCULOS!", 11816191, 0.3F, 0.0F);
               Vec3 mouth = this.mouth();

               for (Vec3 pos : this.spitTargets(this.targets())) {
                  this.spits.add(new LeviatanBoss.Spit(pos));
                  LeviatanHazard fx = LeviatanHazard.spawn(l, this, 1, pos, 30, 50, 3.5F, 0.0F, 0.0F);
                  if (fx != null) {
                     fx.origin(mouth);
                  }
               }
               break;
            case WAVE: {
               double angle = here + Math.PI;
               this.waves.add(new LeviatanBoss.Wave(angle));
               this.sound(SoundEvents.GENERIC_SPLASH, 7.0F, 0.4F);
               this.sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 6.0F, 0.4F);
               LeviatanHazard.spawn(l, this, 2, this.center(), 30, 120, 49.0F, 2.4F, (float)angle);
               this.cue("OLA: ¡SALTALA O SUBITE!", 11816191, 0.5F, 0.0F);
               break;
            }
            case PULL:
               if (this.pull > 0) {
                  return;
               }

               this.pull = 80;
               this.rear(20, 0.6F);
               this.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 6.0F, 0.4F);
               this.sound(SoundEvents.AMBIENT_UNDERWATER_ENTER, 7.0F, 0.5F);
               this.cue("RESACA: ¡EL MAR TE ARRASTRA! ALEJATE DE LA ORILLA", 11816191, 0.8F, 0.2F);
               break;
            case ROAR:
               this.sound(SoundEvents.WARDEN_SONIC_CHARGE, 7.0F, 0.5F);
               this.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 7.0F, 0.6F);
               this.cue("GRITO DEL ABISMO: ¡LIMPIÁ LOS FANTASMAS!", 15124735, 0.8F, 0.2F);
               this.summonGhosts(l, this.targets().size());
               break;
            case TIDE:
               if (!this.tides.isEmpty()) {
                  return;
               }

               this.tides.add(new LeviatanBoss.Tide());
               this.sound(SoundEvents.AMBIENT_UNDERWATER_ENTER, 8.0F, 0.4F);
               this.sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 7.0F, 0.4F);
               LeviatanHazard.spawn(l, this, 3, this.center(), 40, 270, 47.0F, 2.5F, 0.0F);
               this.cue("MAREA NEGRA: ¡SUBITE A LAS ROCAS!", 11816191, 0.6F, 0.2F);
               break;
            case SWALLOW:
               if (this.grabbed != null) {
                  return;
               }

               this.biteRun = 300;
               this.openJaw(0.8F);
               this.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 6.0F, 0.7F);
               this.cue("¡ALEJATE DE LA ORILLA, TE TRAGA!", 11816191, 0.5F, 0.3F);
         }
      }
   }

   private void tickBite() {
      if (this.biteRun > 0) {
         if (this.grabbed == null) {
            Vec3 c = this.center();

            for (LivingEntity p : this.targets()) {
               double r = Math.hypot(p.getX() - c.x, p.getZ() - c.z);
               double edge = LeviatanWorld.edge(Math.atan2(p.getZ() - c.z, p.getX() - c.x));
               if (r >= edge - 3.0 && Math.hypot(p.getX() - this.getX(), p.getZ() - this.getZ()) < 7.5 && Math.abs(p.getY() - this.getY()) < 6.0) {
                  this.grab(p);
                  this.biteRun = 0;
                  return;
               }
            }
         }

         if (--this.biteRun == 0 && this.grabbed == null) {
            this.openJaw(0.0F);
         }
      }
   }

   List<Vec3> spitTargets(List<? extends LivingEntity> players) {
      ArrayList<? extends LivingEntity> shuffled = new ArrayList(players);
      Collections.shuffle(shuffled, new Random(this.getRandom().nextLong()));
      int count = Math.min(8, Math.max(1, (int)Math.ceil(players.size() / 5.0)) + this.phase());
      ArrayList<Vec3> spots = new ArrayList();

      for (LivingEntity p : shuffled) {
         Vec3 pos = new Vec3(p.getX(), this.floor(), p.getZ());
         if (spots.stream().noneMatch(s -> s.distanceToSqr(pos) < 49.0)) {
            spots.add(pos);
         }

         if (spots.size() >= count) {
            break;
         }
      }

      return spots;
   }

   private Vec3 mouth() {
      return this.position().add(Vec3.directionFromRotation(this.getXRot(), this.getYRot()).scale(6.5));
   }

   static double partOffset(int i) {
      return 4.0 + i * 52.0 / 11.0;
   }

   private void tickBody(ServerLevel l) {
      while (this.bodyParts.size() < 12) {
         this.bodyParts.add(null);
      }

      for (int i = 0; i < 12; i++) {
         LeviatanPart part = (LeviatanPart)this.bodyParts.get(i);
         if (part == null || part.isRemoved()) {
            part = (LeviatanPart)ar.hombrosafio.compat.P.create(Leviatan.PART, l, EntitySpawnReason.EVENT);
            if (part == null) {
               continue;
            }

            Vec3 pos = this.alongBody(partOffset(i));
            part.setPos(pos.x, pos.y - 2.5, pos.z);
            part.bind(this, 40);
            l.addFreshEntity(part);
            this.bodyParts.set(i, part);
         }

         Vec3 pos = this.alongBody(partOffset(i));
         part.setPos(pos.x, pos.y - 2.5, pos.z);
         part.bind(this, 40);
      }
   }

   private void tickPull(ServerLevel l) {
      if (this.pull > 0) {
         if (--this.pull % 10 == 0) {
            Vec3 c = this.center();

            for (LivingEntity p : this.targets()) {
               double dx = p.getX() - c.x;
               double dz = p.getZ() - c.z;
               double r = Math.hypot(dx, dz);
               if (!(r < 0.001) && !(r > LeviatanWorld.edge(Math.atan2(dz, dx)) + 2.0)) {
                  shove(p, new Vec3(dx / r * 0.75, 0.22, dz / r * 0.75));
                  l.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 0.3, p.getZ(), 10, 0.4, 0.1, 0.4, 0.1);
               }
            }

            this.sound(SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS_RARE, 6.0F, 0.5F);
         }

         if (this.pull == 0 && this.rise == 0 && this.grabbed == null && this.biteRun == 0) {
            this.openJaw(0.0F);
         }
      }
   }

   void summonGhosts(ServerLevel l, int crowd) {
      int alive = l.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(120.0), m -> P.entityTags(m).contains(this.ownerTag())).size();
      int count = Math.min(16 - alive, Math.min(12, 2 * Math.max(1, (int)Math.ceil(crowd / 10.0))));
      List<EntityType<LimboGhost>> types = LimboContent.GHOSTS;
      if (!types.isEmpty()) {
         for (int n = 0; n < count; n++) {
            EntityType<LimboGhost> type = (EntityType<LimboGhost>)types.get(n % 3 == 2 ? 1 : (n % 2 == 0 ? 3 : 0));
            LimboGhost ghost = (LimboGhost)ar.hombrosafio.compat.P.create(type, l, EntitySpawnReason.EVENT);
            if (ghost != null) {
               double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
               double radius = 8.0 + this.getRandom().nextDouble() * 33.0;
               Vec3 pos = this.at(angle, radius, this.floor() + 2.0 + this.getRandom().nextDouble() * 2.0);
               ghost.setPos(pos.x, pos.y, pos.z);
               ghost.addTag(this.ownerTag());
               ghost.setPersistenceRequired();
               l.addFreshEntity(ghost);
               l.sendParticles(ParticleTypes.SOUL, pos.x, pos.y, pos.z, 6, 0.4, 0.6, 0.4, 0.02);
            }
         }
      }
   }

   private void grab(LivingEntity p) {
      this.grabbed = p;
      this.grabTicks = 110;
      this.grabHealth = this.getHealth();
      p.stopRiding();
      this.sound(SoundEvents.PLAYER_HURT_DROWN, 6.0F, 0.5F);
      this.sound(SoundEvents.EVOKER_FANGS_ATTACK, 6.0F, 0.5F);
      cue(p, "¡TE TRAGÓ! TUS AMIGOS TIENEN QUE PEGARLE", 11816191, 1.2F, 0.8F);
      if (this.level() instanceof ServerLevel l) {
         for (ServerPlayer o : l.players()) {
            if (o != p && o.distanceToSqr(this.center()) < 16900.0) {
               cue(o, "¡TRAGÓ A " + p.getName().getString().toUpperCase() + "! PEGALE A LA CABEZA", 11816191, 0.4F, 0.0F);
            }
         }
      }
   }

   public float grabBreak() {
      return Math.min(this.getMaxHealth() / 50.0F, 300.0F);
   }

   private void tickGrab(ServerLevel l) {
      if (this.grabbed != null) {
         LivingEntity p = this.grabbed;
         if (p.isAlive() && !p.isRemoved() && p.level() == l) {
            Vec3 mouth = this.mouth();
            if (p instanceof ServerPlayer sp) {
               P.teleportTo(sp, l, mouth.x, mouth.y - 1.0, mouth.z, Set.of(), p.getYRot(), p.getXRot(), false);
            } else {
               p.teleportTo(mouth.x, mouth.y - 1.0, mouth.z);
            }

            p.fallDistance = (float)(0.0);
            if (--this.grabTicks % 20 == 0) {
               this.hit(l, p, 5.0F);
            }

            if (this.grabHealth - this.getHealth() >= this.grabBreak()) {
               this.release(false);
               this.cue("¡LO SOLTÓ!", 15124735, 0.6F, 0.0F);
               this.sound(SoundEvents.ELDER_GUARDIAN_HURT, 6.0F, 0.7F);
            } else if (this.grabTicks <= 0) {
               this.release(true);
            }
         } else {
            this.grabbed = null;
         }
      }
   }

   private void release(boolean thrown) {
      if (this.grabbed != null) {
         LivingEntity p = this.grabbed;
         this.grabbed = null;
         this.openJaw(0.0F);
         if (thrown && p.isAlive()) {
            Vec3 out = new Vec3(p.getX() - this.center().x, 0.0, p.getZ() - this.center().z).normalize();
            shove(p, new Vec3(out.x * 2.4, 1.1, out.z * 2.4));
            cue(p, "", 11816191, 1.0F, 0.6F);
            this.sound(p.position(), SoundEvents.GENERIC_SPLASH, 5.0F, 0.5F);
         }
      }
   }

   private void tickHazards(ServerLevel l, List<LivingEntity> players) {
      double floor = this.floor();
      Vec3 c = this.center();
      Iterator<LeviatanBoss.Charge> it = this.charges.iterator();

      while (it.hasNext()) {
         LeviatanBoss.Charge ch = (LeviatanBoss.Charge)it.next();
         if (++ch.age >= 34) {
            Vec3 dir = new Vec3(-Math.cos(ch.angle), 0.0, -Math.sin(ch.angle));
            Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
            Vec3 start = this.at(ch.angle, 45.0, floor);
            this.sound(start, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), 4.0F, 0.5F);
            this.sound(start, SoundEvents.ELDER_GUARDIAN_HURT, 6.0F, 0.4F);
            this.cue("", 11816191, 1.2F, 0.0F);

            for (LivingEntity p : players) {
               Vec3 rel = p.position().subtract(start);
               double along = rel.dot(dir);
               double across = rel.dot(side);
               if (along >= -1.5 && along <= 35.0 && Math.abs(across) <= ch.width && grounded(p, floor)) {
                  this.hit(l, p, 12.0F);
                  Vec3 push = side.scale(Math.signum(across) == 0.0 ? 1.0 : Math.signum(across)).scale(1.9).add(dir.scale(0.6));
                  shove(p, new Vec3(push.x, 0.75, push.z));
                  cue(p, "", 11816191, 1.4F, 0.8F);
               }
            }

            it.remove();
         }
      }

      it = this.spits.iterator();

      while (it.hasNext()) {
         LeviatanBoss.Spit spit = (LeviatanBoss.Spit)it.next();
         if (++spit.age >= 30) {
            this.sound(spit.pos, SoundEvents.GENERIC_SPLASH, 4.0F, 0.6F);
            l.sendParticles(ParticleTypes.REVERSE_PORTAL, spit.pos.x, spit.pos.y + 0.5, spit.pos.z, 24, 1.4, 0.3, 1.4, 0.02);

            for (LivingEntity p : players) {
               if (p.position().distanceToSqr(spit.pos) < 12.25 && p.getY() < floor + 4.0) {
                  this.hit(l, p, 12.0F);
                  drain(p);
                  cue(p, "", 11816191, 0.8F, 0.7F);
               }
            }

            it.remove();
         }
      }

      it = this.waves.iterator();

      while (it.hasNext()) {
         LeviatanBoss.Wave wave = (LeviatanBoss.Wave)it.next();
         wave.age++;
         if (wave.age >= 30) {
            double t = (wave.age - 30) / 80.0;
            double front = -49.0 + t * 2.0 * 49.0;
            Vec3 dir = new Vec3(Math.cos(wave.angle), 0.0, Math.sin(wave.angle));

            for (LivingEntity p : players) {
               double along = p.position().subtract(c).dot(dir);
               if (Math.abs(along - front) < 1.6 && p.getY() < floor + 0.9 && p.getY() > floor - 2.0 && wave.hit.add(p.getUUID())) {
                  this.hit(l, p, 6.0F);
                  shove(p, new Vec3(dir.x * 1.5, 0.45, dir.z * 1.5));
                  cue(p, "", 11816191, 1.0F, 0.5F);
               }
            }

            if (wave.age >= 110) {
               it.remove();
            }
         }
      }

      it = this.tides.iterator();

      while (it.hasNext()) {
         LeviatanBoss.Tide tide = (LeviatanBoss.Tide)it.next();
         tide.age++;
         if (tide.age >= 40 && tide.age < 240 && tide.age % 20 == 0) {
            for (LivingEntity p : players) {
               if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) < 47.0 && p.getY() < floor + 2.5) {
                  this.hit(l, p, 3.0F);
                  drain(p);
                  cue(p, "", 2755136, 0.2F, 0.4F);
               }
            }
         }

         if (tide.age >= 270) {
            it.remove();
         }
      }
   }

   public int hazards() {
      return this.charges.size() + this.spits.size() + this.waves.size() + this.tides.size();
   }

   public void cleanup() {
      if (this.level() instanceof ServerLevel l) {
         this.release(false);
         this.biteRun = 0;
         this.rise = 0;
         this.pull = 0;
         this.bodyParts.forEach(p -> {
            if (p != null) {
               p.discard();
            }
         });
         this.bodyParts.clear();
         this.charges.clear();
         this.spits.clear();
         this.waves.clear();
         this.tides.clear();

         for (Entity e : new ArrayList(
            l.getEntitiesOfClass(Entity.class, this.getBoundingBox().inflate(160.0), ex -> P.entityTags(ex).contains(this.ownerTag()))
         )) {
            e.discard();
         }
      }
   }

   public void cancel() {
      this.cleanup();
      this.hideBar();
      this.discard();
   }

   public void die(DamageSource source) {
      if (this.level() instanceof ServerLevel l) {
         this.cleanup();
         LeviatanWorld.defeated(l);
         LeviatanHazard.spawn(l, this, 4, this.position(), 0, 110, 2.0F, 0.0F, 0.0F);
         this.cue("NYXAROTH HA CAÍDO", 11816191, 3.0F, 1.0F);
         this.sound(SoundEvents.ELDER_GUARDIAN_DEATH, 8.0F, 0.4F);
         this.sound(SoundEvents.WARDEN_DEATH, 8.0F, 0.5F);
      }

      this.hideBar();
      super.die(source);
   }

   protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
   }

   public void remove(RemovalReason reason) {
      this.hideBar();
      super.remove(reason);
   }

   public void onRemoval(RemovalReason reason) {
      this.hideBar();
      super.onRemoval(reason);
   }

   protected void defineSynchedData(Builder builder) {
      super.defineSynchedData(builder);
      builder.define(PHASE, 0);
      builder.define(JAW, 0.0F);
   }

   public void move(MoverType type, Vec3 motion) {
   }

   public void push(Entity entity) {
   }

   public void push(double x, double y, double z) {
   }

   public void pushFromExplosion(Vec3 motion) {
   }

   public boolean isPushable() {
      return false;
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 67600.0;
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
      super.addAdditionalSaveData(output$);
      Vec3 c = this.center();
      output.putDouble("CenterX", c.x);
      output.putDouble("CenterY", c.y);
      output.putDouble("CenterZ", c.z);
      output.putInt("LeviatanPhase", this.phase());
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
      super.readAdditionalSaveData(input$);
      this.center = new Vec3(input.getDoubleOr("CenterX", this.getX()), input.getDoubleOr("CenterY", this.getY()), input.getDoubleOr("CenterZ", this.getZ()));
      this.entityData.set(PHASE, input.getIntOr("LeviatanPhase", 1));
   }

   public enum Attack {
      CHARGE("embestida", "Chorro", true),
      SPIT("escupitajo", "Escupitajo", true),
      WAVE("ola", "Ola", true),
      PULL("resaca", "Resaca", false),
      ROAR("grito", "Grito del abismo", false),
      TIDE("marea", "Marea negra", false),
      SWALLOW("tragar", "Tragar", true);

      public final String id;
      public final String label;
      public final boolean moves;

      Attack(String id, String label, boolean moves) {
         this.id = id;
         this.label = label;
         this.moves = moves;
      }

      public static LeviatanBoss.Attack byId(String id) {
         for (LeviatanBoss.Attack a : values()) {
            if (a.id.equals(id)) {
               return a;
            }
         }

         return null;
      }
   }

   private static final class Charge {
      final double angle;
      final double width;
      int age;

      Charge(double angle, double width) {
         this.angle = angle;
         this.width = width;
      }
   }

   private static final class Spit {
      final Vec3 pos;
      int age;

      Spit(Vec3 pos) {
         this.pos = pos;
      }
   }

   private static final class Tide {
      int age;
   }

   private static final class Wave {
      final double angle;
      int age;
      final Set<UUID> hit = new HashSet();

      Wave(double angle) {
         this.angle = angle;
      }
   }
}
