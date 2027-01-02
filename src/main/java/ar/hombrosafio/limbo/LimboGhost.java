package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.mixin.LimboTotemAccess;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class LimboGhost extends PathfinderMob {
   private final GhostMotion motion = new GhostMotion();
   private UUID owner;
   private String token = "";
   private int delay;
   private int recoilTicks;
   private int attackAnimationTicks;
   private Player target;
   public static final double DETECT_RANGE = 14.0;
   public static final double LOSE_RANGE = 22.0;
   public static final int PHASE_DELAY = 60;
   public static final int PHASE_TICKS = 100;
   public static final double PHASE_RANGE = 8.0;
   private int phaseTicks;
   private int walledTicks;
   private LimboGhost.Mode mode = LimboGhost.Mode.CHASE;
   private int modeTicks;
   private int stuckTicks;
   private int slideTicks;
   private int routeAge;
   private int wanderTicks;
   private Path route;
   private Vec3 wander;
   private String releaseReceipt = "";
   private Vec3 home;
   private int flightTicks;

   public GhostMotion motion() {
      return this.motion;
   }

   public float motionPhase() {
      return Math.floorMod(this.getUUID().hashCode(), 4096) * 0.017F;
   }

   public boolean phasing() {
      return this.noPhysics;
   }

   public boolean released() {
      return !this.releaseReceipt.isEmpty();
   }

   public void release(String receipt, Vec3 at) {
      this.releaseReceipt = receipt;
      this.home = at;
      this.flightTicks = 0;
      this.setPersistenceRequired();
   }

   private double trait(int salt) {
      return (this.getUUID().getLeastSignificantBits() >>> salt & 1023L) / 1023.0;
   }

   private double speedTrait() {
      return 0.9 + this.trait(3) * 0.22;
   }

   private int orbitSide() {
      return this.trait(17) < 0.5 ? -1 : 1;
   }

   public LimboGhost(EntityType<? extends LimboGhost> t, Level l) {
      super(t, l);
      this.setNoGravity(true);
      this.xpReward = 5;
   }

   public boolean soul() {
      return this.getType() == LimboContent.SOUL;
   }

   public boolean eye() {
      return this.getType() == LimboContent.EYE;
   }

   public boolean lightHit(ServerPlayer p) {
      return this.eye() && LimboAccess.allowed(p) && super.hurt(p.damageSources().playerAttack(p), 12.0F);
   }

   public String color() {
      int i = LimboContent.GHOSTS.indexOf(this.getType());

      return switch (i) {
         case 0 -> "red";
         case 1 -> "black";
         case 2 -> "yellow";
         default -> "white";
      };
   }

   public boolean ownedBy(ServerPlayer p, String t) {
      return this.owner != null && this.owner.equals(p.getUUID()) && this.token.equals(t);
   }

   public void owner(ServerPlayer p, String t) {
      this.owner = p.getUUID();
      this.token = t;
      this.setCustomName(Component.literal(p.getName().getString()));
      this.setCustomNameVisible(true);
      this.setPersistenceRequired();
   }

   protected void registerGoals() {
   }

   protected PathNavigation createNavigation(Level level) {
      FlyingPathNavigation n = new FlyingPathNavigation(this, level);
      n.setCanOpenDoors(false);
      n.setCanFloat(true);
      return n;
   }

   protected SoundEvent getAmbientSound() {
      return this.soul() ? null : LimboSounds.of("idle");
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return LimboSounds.of("hurt");
   }

   protected SoundEvent getDeathSound() {
      return LimboSounds.of("death");
   }

   protected float getSoundVolume() {
      return 0.22F;
   }

   public int getAmbientSoundInterval() {
      return 320;
   }

   public float attackAnimation(float partial) {
      return this.attackAnimationTicks <= 0 ? 0.0F : Math.clamp((8 - this.attackAnimationTicks + partial) / 8.0F, 0.0F, 1.0F);
   }

   public void handleEntityEvent(byte event) {
      if (event == 4) {
         this.attackAnimationTicks = 8;
      } else {
         super.handleEntityEvent(event);
      }
   }

   public void tick() {
      super.tick();
      if (this.attackAnimationTicks > 0) {
         this.attackAnimationTicks--;
      }

      if (this.level().isClientSide() && !this.soul() && !this.eye()) {
         double angle = Math.toRadians(this.yBodyRot);
         float forward = (float)((this.getX() - this.xo) * -Math.sin(angle) + (this.getZ() - this.zo) * Math.cos(angle));
         this.motion
            .tick(this.yBodyRot, forward, this.attackAnimation(0.0F), this.hurtTime > 0 ? (float)Math.sin(Math.PI * Math.min(this.hurtTime, 10) / 10.0) : 0.0F);
      }

      this.setNoGravity(true);
      this.fallDistance = (float)(0.0);
      if (this.level() instanceof ServerLevel l) {
         if (this.eye()) {
            this.discard();
         } else if (!this.isNoAi()) {
            if (this.soul()) {
               if (this.owner != null) {
                  PlayerState state = Hombrosafio.instance().findPlayerState(this.owner);
                  if (state == null || !state.soulSpent || !this.token.equals(state.limboSoulToken)) {
                     this.discard();
                     return;
                  }
               }

               if (this.released()) {
                  this.soulFlight(l);
               } else {
                  this.setDeltaMovement(0.0, Math.sin(this.tickCount * 0.06) * 0.008, 0.0);
               }
            } else if (!this.eye() && FantasmasMico.puede(l, this)) {
               if (this.delay > 0) {
                  this.delay--;
               }

               if (this.phaseTicks > 0) {
                  this.phaseTicks--;
               }

               this.noPhysics = this.phaseTicks > 0 || this.noPhysics && !l.noCollision(this);
               if (this.target == null
                  || this.target instanceof ServerPlayer sp && !LimboAccess.allowed(sp)
                  || !this.target.isAlive()
                  || this.target.isSpectator()
                  || this.target.isCreative()
                  || this.target.level() != l
                  || this.distanceToSqr(this.target) > 484.0) {
                  this.target = null;
               }

               if (this.tickCount % 20 == 0 && this.target == null) {
                  this.target = l.getNearestPlayer(
                     this.getX(),
                     this.getY(),
                     this.getZ(),
                     14.0,
                     px -> px instanceof ServerPlayer sp && Limbo.eligible(sp) && LimboAccess.allowed(sp) && !sp.isCreative()
                  );
               }

               if (this.target == null) {
                  this.mode = LimboGhost.Mode.CHASE;
               }

               if (this.target != null) {
                  Vec3 delta = this.target.getEyePosition().subtract(this.position().add(0.0, 0.7, 0.0));
                  boolean sees = this.getSensing().hasLineOfSight(this.target);
                  if (this.phaseTicks == 0 && this.tickCount % 4 == 0) {
                     this.walledTicks = delta.length() < 8.0 && this.beyondGates() && this.walled(l, this.target)
                        ? this.walledTicks + 4
                        : Math.max(0, this.walledTicks - 4);
                     if (this.walledTicks >= 60) {
                        this.phase(l);
                     }
                  }

                  Vec3 aim = this.noPhysics ? delta : this.pursuit(l, this.target, sees);
                  float desiredYaw = (float)(-Math.toDegrees(Math.atan2(sees ? delta.x : aim.x, sees ? delta.z : aim.z)));
                  this.setYRot(Mth.approachDegrees(this.getYRot(), desiredYaw, 12.0F));
                  this.yHeadRot = Mth.approachDegrees(this.yHeadRot, desiredYaw, 18.0F);
                  this.yBodyRot = Mth.approachDegrees(this.yBodyRot, this.getYRot(), 9.0F);
                  if (this.recoilTicks > 0) {
                     this.recoilTicks--;
                     this.setDeltaMovement(this.getDeltaMovement().scale(0.94).add(0.0, 0.008, 0.0));
                  } else {
                     this.setDeltaMovement(
                        steer(
                              this.getDeltaMovement(),
                              aim,
                              this.pursuitSpeed(delta.length(), sees || this.noPhysics),
                              this.tickCount + this.motionPhase() * 20.0F,
                              this.mode == LimboGhost.Mode.CHASE && sees ? 1.0 : 0.35
                           )
                           .add(this.separation(l))
                     );
                  }

                  if (delta.lengthSqr() < 4.0 && this.delay == 0 && (sees || this.noPhysics) && this.target instanceof ServerPlayer p) {
                     this.delay = this.color().equals("white") ? 45 : 30;
                     float damage = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE) * (1.0F - LimboContent.armorCount(p) * 0.01F);
                     this.playSound(LimboSounds.of("attack"), 0.24F, 1.0F);
                     l.broadcastEntityEvent(this, (byte)4);
                     this.mode = LimboGhost.Mode.RETREAT;
                     this.modeTicks = 14 + (int)(this.trait(9) * 8.0);
                     if (this.color().equals("white")) {
                        disarm(p);
                     }

                     if (this.popTotem(p)) {
                        continueAttackFeedback(p);
                     } else if (P.hurtServer(p, l, this.damageSources().mobAttack(this), damage) && this.color().equals("black")) {
                        FantasmasMico.quitar(p);
                     }
                  }
               } else {
                  this.wander(l);
               }
            } else {
               this.discard();
            }
         }
      }
   }

   private boolean beyondGates() {
      return LimboLayout.logicalX(this.blockPosition().getX()) > 242;
   }

   private boolean walled(ServerLevel l, Player t) {
      Vec3 from = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);

      for (double y : new double[]{0.15, 0.9}) {
         if (l.clip(new ClipContext(from, t.position().add(0.0, y, 0.0), Block.COLLIDER, Fluid.NONE, this)).getType() != Type.MISS) {
            return true;
         }
      }

      return false;
   }

   private void phase(ServerLevel l) {
      this.phaseTicks = 100;
      this.walledTicks = 0;
      this.noPhysics = true;
      this.mode = LimboGhost.Mode.CHASE;
      l.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 0.8, this.getZ(), 14, 0.35, 0.5, 0.35, 0.03);
   }

   private Vec3 pursuit(ServerLevel l, Player t, boolean sees) {
      Vec3 center = this.position().add(0.0, 0.95, 0.0);
      Vec3 eyeAim = t.getEyePosition().subtract(center);
      double dist = eyeAim.length();
      this.stuckTicks = this.horizontalCollision ? this.stuckTicks + 1 : Math.max(0, this.stuckTicks - 2);
      if (this.stuckTicks > 12) {
         this.stuckTicks = 0;
         this.slideTicks = 14;
         this.route = null;
         this.routeAge = 0;
      }

      Vec3 aim;
      if (!sees) {
         this.mode = LimboGhost.Mode.CHASE;
         aim = this.routeAim(l, t, eyeAim);
      } else {
         this.route = null;
         if (this.mode == LimboGhost.Mode.RETREAT) {
            if (--this.modeTicks <= 0 || dist > 5.0) {
               this.mode = LimboGhost.Mode.CHASE;
            }

            aim = new Vec3(-eyeAim.x, 0.35, -eyeAim.z);
         } else if (this.mode == LimboGhost.Mode.LUNGE) {
            if (--this.modeTicks <= 0) {
               this.mode = LimboGhost.Mode.CHASE;
            }

            aim = eyeAim;
         } else if (dist < 5.5 && this.delay == 0) {
            this.mode = LimboGhost.Mode.LUNGE;
            this.modeTicks = 16;
            aim = eyeAim;
         } else if (dist < 5.5) {
            aim = this.orbit(t, center, eyeAim);
         } else {
            aim = eyeAim;
         }
      }

      if (this.slideTicks > 0) {
         this.slideTicks--;
         Vec3 side = new Vec3(-aim.z, 0.0, aim.x);
         if (side.lengthSqr() > 1.0E-6) {
            aim = side.normalize().scale(this.orbitSide() * Math.max(1.0, aim.length())).add(aim.scale(0.25));
         }
      }

      return aim;
   }

   private double pursuitSpeed(double dist, boolean sees) {
      double speed = 0.49 * this.speedTrait();
      if (!sees) {
         return speed * 0.9;
      }

      return switch (this.mode) {
         case LUNGE -> speed * 1.55;
         case RETREAT -> speed * 0.75;
         default -> speed * (dist < 5.5 && this.delay > 0 ? 0.8 : Math.clamp(dist / 2.5, 0.45, 1.0));
      };
   }

   private Vec3 orbit(Player t, Vec3 center, Vec3 eyeAim) {
      Vec3 from = new Vec3(-eyeAim.x, 0.0, -eyeAim.z);
      from = from.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : from.normalize();
      double a = this.orbitSide() * 0.55;
      double c = Math.cos(a);
      double sn = Math.sin(a);
      Vec3 around = new Vec3(from.x * c - from.z * sn, 0.0, from.x * sn + from.z * c);
      Vec3 point = t.getEyePosition().add(around.scale(3.2)).add(0.0, 0.2 + Math.sin((this.tickCount + this.motionPhase() * 20.0F) * 0.05) * 0.4, 0.0);
      return point.subtract(center);
   }

   private Vec3 routeAim(ServerLevel l, Player t, Vec3 eyeAim) {
      if (this.route == null || this.route.isDone() || --this.routeAge <= 0) {
         this.route = this.getNavigation().createPath(t.blockPosition(), 1);
         this.routeAge = 10 + this.getId() % 6;
      }

      if (this.route != null && !this.route.isDone()) {
         Vec3 body = this.position().add(0.0, 0.6, 0.0);

         while (!this.route.isDone() && Vec3.atCenterOf(this.route.getNextNodePos()).distanceToSqr(body) < 1.1) {
            this.route.advance();
         }

         return this.route.isDone() ? eyeAim : Vec3.atCenterOf(this.route.getNextNodePos()).subtract(body);
      } else {
         return eyeAim;
      }
   }

   private void soulFlight(ServerLevel l) {
      double phase = this.tickCount + this.motionPhase() * 20.0F;
      if (this.home == null) {
         this.home = this.position();
      }

      Vec3 aim;
      double speed;
      if (++this.flightTicks < 70 && !this.verticalCollision) {
         aim = new Vec3(Math.sin(phase * 0.09) * 0.3, 1.0, Math.cos(phase * 0.07) * 0.3);
         speed = 0.16;
      } else {
         if (this.wander == null
            || --this.wanderTicks <= 0
            || this.position().distanceToSqr(this.wander) < 1.2
            || this.horizontalCollision
            || this.verticalCollision) {
            this.wanderTicks = 80 + this.getRandom().nextInt(100);
            this.wander = null;
            boolean low = this.getRandom().nextInt(4) == 0;

            for (int i = 0; i < 12 && this.wander == null; i++) {
               double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
               double r = 3.0 + this.getRandom().nextDouble() * 14.0;
               Vec3 pos = new Vec3(
                  this.home.x + Math.cos(angle) * r,
                  this.home.y + (low ? -1.5 + this.getRandom().nextDouble() * 2.5 : 3.0 + this.getRandom().nextDouble() * 10.0),
                  this.home.z + Math.sin(angle) * r
               );
               if (l.noCollision(this, this.getBoundingBox().move(pos.subtract(this.position())))) {
                  this.wander = pos;
               }
            }
         }

         if (this.wander == null) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9).add(0.0, Math.sin(phase * 0.06) * 0.006, 0.0));
            return;
         }

         aim = this.wander.subtract(this.position());
         speed = 0.11;
      }

      float yaw = (float)(-Math.toDegrees(Math.atan2(aim.x, aim.z)));
      this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 5.0F));
      this.yHeadRot = Mth.approachDegrees(this.yHeadRot, yaw, 7.0F);
      this.yBodyRot = Mth.approachDegrees(this.yBodyRot, this.getYRot(), 4.0F);
      this.setDeltaMovement(steer(this.getDeltaMovement(), aim, speed, phase, 0.6));
      if (this.tickCount % 6 == 0) {
         l.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 1.0, this.getZ(), 1, 0.2, 0.3, 0.2, 0.01);
      }
   }

   private Vec3 separation(ServerLevel l) {
      Vec3 push = Vec3.ZERO;

      for (LimboGhost o : l.getEntitiesOfClass(LimboGhost.class, this.getBoundingBox().inflate(1.2), g -> g != this && !g.soul())) {
         Vec3 away = this.position().subtract(o.position());
         double d = away.length();
         if (d > 0.001 && d < 1.6) {
            push = push.add(away.scale((1.6 - d) / d * 0.035));
         }
      }

      return push;
   }

   private void wander(ServerLevel l) {
      double phase = this.tickCount + this.motionPhase() * 20.0F;
      if (this.wander == null || --this.wanderTicks <= 0 || this.position().distanceToSqr(this.wander) < 1.5) {
         this.wanderTicks = 60 + this.getRandom().nextInt(80);
         this.wander = null;

         for (int i = 0; i < 8 && this.wander == null; i++) {
            Vec3 off = new Vec3(this.getRandom().nextInt(15) - 7, this.getRandom().nextInt(5) - 2, this.getRandom().nextInt(15) - 7);
            if (l.noCollision(this, this.getBoundingBox().move(off))) {
               this.wander = this.position().add(off);
            }
         }
      }

      if (this.wander == null) {
         this.setDeltaMovement(this.getDeltaMovement().scale(0.84).add(0.0, (Math.sin(phase * 0.061) + Math.sin(phase * 0.103) * 0.45) * 0.003, 0.0));
      } else {
         Vec3 aim = this.wander.subtract(this.position());
         float yaw = (float)(-Math.toDegrees(Math.atan2(aim.x, aim.z)));
         this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 5.0F));
         this.yHeadRot = Mth.approachDegrees(this.yHeadRot, yaw, 7.0F);
         this.yBodyRot = Mth.approachDegrees(this.yBodyRot, this.getYRot(), 4.0F);
         this.setDeltaMovement(steer(this.getDeltaMovement(), aim, 0.12 * this.speedTrait(), phase, 0.5).add(this.separation(l)));
         if (this.horizontalCollision) {
            this.wander = null;
         }
      }
   }

   public static Vec3 flightVelocity(Vec3 current, Vec3 delta, double phase, boolean eye) {
      return steer(current, delta, eye ? 0.26 : 0.49, phase, 1.0);
   }

   public static Vec3 steer(Vec3 current, Vec3 delta, double speed, double phase, double weaveScale) {
      if (delta.lengthSqr() < 1.0E-6) {
         return current.scale(0.82);
      }

      double distance = delta.horizontalDistance();
      Vec3 forward = delta.normalize();
      Vec3 flat = new Vec3(delta.x, 0.0, delta.z);
      Vec3 horizontal = flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flat.normalize();
      double weave = (Math.sin(phase * 0.075) * 0.22 + Math.sin(phase * 0.041) * 0.08) * Math.clamp(distance / 3.0, 0.0, 1.0) * weaveScale;
      Vec3 desired = forward.scale(speed)
         .add(-horizontal.z * weave * speed, Math.sin(phase * 0.071) * 0.027 + Math.sin(phase * 0.113) * 0.015, horizontal.x * weave * speed);
      return current.scale(0.82).add(desired.scale(0.18));
   }

   private static void continueAttackFeedback(ServerPlayer p) {
      p.level().broadcastDamageEvent(p, p.damageSources().magic());
   }

   public boolean popTotem(ServerPlayer p) {
      return this.color().equals("yellow") && ((LimboTotemAccess)p).hs$limboTryTotem(this.damageSources().mobAttack(this));
   }

   public static void disarm(ServerPlayer p) {
      p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
      if (p.getMainHandItem().is(Items.SHIELD)) {
         P.addCooldown(p.getCooldowns(), p.getMainHandItem(), 100);
      }

      if (p.getOffhandItem().is(Items.SHIELD)) {
         P.addCooldown(p.getCooldowns(), p.getOffhandItem(), 100);
      }

      p.stopUsingItem();
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      if (source.is(DamageTypes.GENERIC_KILL)) {
         return super.hurt(source, amount);
      }

      if (!this.soul() && !this.eye()) {
         if (source.getEntity() instanceof ServerPlayer p && !LimboAccess.allowed(p)) {
            return false;
         } else {
            boolean hurt = super.hurt(source, amount);
            if (hurt) {
               this.recoilTicks = 10;
               this.delay = Math.max(this.delay, 10);
               if (source.getEntity() instanceof ServerPlayer p && this.phaseTicks == 0 && this.beyondGates() && this.walled(level, p)) {
                  this.target = p;
                  this.phase(level);
               }
            }

            return hurt;
         }
      } else {
         return false;
      }
   }

   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (this.soul() && player instanceof ServerPlayer p && Limbo.eligible(p) && LimboAccess.allowed(p)) {
         PlayerState state = Hombrosafio.instance().getPlayerState(p);
         if (!this.released()) {
            ItemStack collector = p.getItemInHand(hand);
            if (collector.is(LimboContent.COLLECTOR)) {
               LimboContent.normalize(collector);
            }

            if (!this.ownedBy(p, state.limboSoulToken)
               || !state.soulSpent
               || !collector.is(LimboContent.COLLECTOR)
               || LimboContent.charge(collector) < LimboContent.soulsNeeded()) {
               return InteractionResult.FAIL;
            }

            if (!Hombrosafio.instance().recoverLimboSoul(p, this.token, LimboContent.receipt(collector))) {
               return InteractionResult.FAIL;
            }

            LimboContent.charge(collector, 0);
            this.discard();
            SoulStatus.announceRecovery(p.level().getServer(), p.getName().getString());
            return InteractionResult.SUCCESS;
         } else if (this.ownedBy(p, state.limboSoulToken) && state.soulSpent && Hombrosafio.instance().recoverLimboSoul(p, this.token, this.releaseReceipt)) {
            p.level().playSound(null, this.getX(), this.getY() + 1.0, this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.2F);
            P.sendParticles(p.level(), ParticleTypes.SOUL, this.getX(), this.getY() + 1.0, this.getZ(), 30, 0.3, 0.5, 0.3, 0.05);
            this.discard();
            SoulStatus.announceRecovery(p.level().getServer(), p.getName().getString());
            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag out$) {
      ValueOutput out = new ValueOutput(out$, this.registryAccess());
      super.addAdditionalSaveData(out$);
      out.putInt("LimboPhase", this.phaseTicks);
      if (this.owner != null) {
         out.putString("LimboOwner", this.owner.toString());
      }

      out.putString("LimboToken", this.token);
      out.putString("LimboRelease", this.releaseReceipt);
      if (this.home != null) {
         out.putDouble("LimboHomeX", this.home.x);
         out.putDouble("LimboHomeY", this.home.y);
         out.putDouble("LimboHomeZ", this.home.z);
      }

      out.putInt("LimboFlight", this.flightTicks);
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag in$) {
      ValueInput in = new ValueInput(in$, this.registryAccess());
      super.readAdditionalSaveData(in$);
      this.phaseTicks = in.getIntOr("LimboPhase", 0);

      try {
         this.owner = UUID.fromString(in.getStringOr("LimboOwner", ""));
      } catch (Exception e) {
         this.owner = null;
      }

      this.token = in.getStringOr("LimboToken", "");
      this.releaseReceipt = in.getStringOr("LimboRelease", "");
      if (this.released()) {
         this.home = new Vec3(in.getDoubleOr("LimboHomeX", this.getX()), in.getDoubleOr("LimboHomeY", this.getY()), in.getDoubleOr("LimboHomeZ", this.getZ()));
      }

      this.flightTicks = in.getIntOr("LimboFlight", 70);
   }

   private enum Mode {
      CHASE,
      LUNGE,
      RETREAT;
   }
}
