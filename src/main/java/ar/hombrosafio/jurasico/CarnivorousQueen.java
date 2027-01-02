package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.compat.EntitySpawnReason;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import ar.hombrosafio.jurasico.QueenAttacks.Attack;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CarnivorousQueen extends PathfinderMob implements GeoEntity {
   public static final int PARTICIPANT_RADIUS = 90;
   private static final EntityDataAccessor<Boolean> PHASE2 = SynchedEntityData.defineId(CarnivorousQueen.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("boss.hombrosafio.carnivorous_queen"), BossBarColor.PURPLE, BossBarOverlay.PROGRESS
   );
   private Vec3 anchor;
   private int emptyTicks;
   public static final float MODEL_SCALE = 4.0F;

   public CarnivorousQueen(EntityType<? extends CarnivorousQueen> t, Level l) {
      super(t, l);
      this.setNoGravity(true);
      this.setPersistenceRequired();
      this.xpReward = 150;
      QueenHitboxes.track(this);
   }

   public boolean secondPhase() {
      return (Boolean)this.entityData.get(PHASE2);
   }

   public void prepare(int players) {
      this.anchor = this.position();
      this.applyFixedHealth(true);
      this.cue("emerge", 1.15F);
   }

   public void applyFixedHealth(boolean fill) {
      float fraction = this.getHealth() / Math.max(1.0F, this.getMaxHealth());
      this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(QueenSettings.hearts() * 2.0);
      this.setHealth(fill ? this.getMaxHealth() : Math.max(0.0F, this.getMaxHealth() * fraction));
   }

   public double getAttributeValue(Holder<Attribute> attribute) {
      return attribute.equals(Attributes.MAX_HEALTH)
         ? Math.clamp(this.getAttributes().getBaseValue(attribute), 2.0, 2000000.0)
         : super.getAttributeValue(attribute);
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel l)) return false;
      return !(source.getEntity() instanceof JurassicDinosaur) && !(source.getDirectEntity() instanceof JurassicDinosaur)
         ? super.hurt(source, amount)
         : false;
   }

   private void cue(String action, float volume) {
      this.playSound(QueenSounds.event(action), volume, 1.0F);
   }

   protected SoundEvent getAmbientSound() {
      return QueenSounds.event("idle");
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return QueenSounds.event("hurt");
   }

   protected SoundEvent getDeathSound() {
      return QueenSounds.event("death");
   }

   public int getAmbientSoundInterval() {
      return 220;
   }

   protected float getSoundVolume() {
      return 1.15F;
   }

   protected void defineSynchedData(Builder b) {
      super.defineSynchedData(b);
      b.define(PHASE2, false);
   }

   public void tick() {
      super.tick();
      if (!this.isDeadOrDying() && !this.isRemoved()) {
         if (this.anchor == null) {
            this.anchor = this.position();
         }

         this.setPos(this.anchor.x, this.anchor.y, this.anchor.z);
         this.setDeltaMovement(Vec3.ZERO);
         if (this.level() instanceof ServerLevel l) {
            List var6 = this.participants();
            List viewers = l.players().stream().filter(px -> this.distanceToSqr(px) < 10000.0).toList();

            for (ServerPlayer p : new ArrayList<>(this.bar.getPlayers())) {
               if (!viewers.contains(p)) {
                  this.bar.removePlayer(p);
               }
            }

            ((List<ServerPlayer>)(Object)viewers).forEach(this.bar::addPlayer);
            this.bar.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
            if (!this.secondPhase() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
               this.entityData.set(PHASE2, true);
               this.triggerAnim("action", "enraged");
               this.cue("enraged", 1.35F);
            }

            if (var6.isEmpty()) {
               this.emptyTicks++;
               if (this.emptyTicks == 100) {
                  this.cleanup(l);
               }
            } else {
               this.emptyTicks = 0;
               this.getLookControl().setLookAt((Entity)var6.getFirst(), 15.0F, 10.0F);
            }
         }
      } else {
         this.bar.removeAllPlayers();
      }
   }

   public List<ServerPlayer> participants() {
      return this.level() instanceof ServerLevel l
         ? l.players().stream().filter(p -> !p.isSpectator() && !p.isCreative() && p.isAlive() && this.distanceToSqr(p) < 8100.0).toList()
         : List.of();
   }

   public void perform(Attack attack) {
      if (this.level() instanceof ServerLevel l && this.isAlive()) {
         switch (attack) {
            case SEEDS:
               this.triggerAnim("action", "spit");
               this.cue("spit", 1.3F);

               for (ServerPlayer p : this.participants()) {
                  QueenHazard.seed(this, p);
               }
               break;
            case SHOCKWAVE:
               this.triggerAnim("action", "tentacle_slam");
               this.cue("slam", 1.4F);
               QueenHazard.wave(this);
               break;
            case BULBS:
               this.triggerAnim("action", "summon");
               this.cue("summon", 1.1F);
               QueenRegenerator.ring(this);
               break;
            case SUMMON:
               this.triggerAnim("action", "summon");
               this.cue("summon", 1.1F);
               this.summon(l);
               break;
            case PULL:
               this.triggerAnim("action", "cast_roots");
               this.cue("roots", 1.2F);
               QueenAttacks.pull(this);
               break;
            case VINES:
               this.triggerAnim("action", "cast_roots");
               this.cue("roots", 1.2F);

               for (ServerPlayer p : this.participants()) {
                  QueenHazard.vines(this, p);
               }
         }
      }
   }

   private void summon(ServerLevel l) {
      String tag = this.ownerTag();
      double offset = this.getRandom().nextDouble() * Math.PI * 2.0;

      for (int i = 0; i < (this.secondPhase() ? 4 : 3); i++) {
         double angle = offset + i * 2.1;
         double x = this.getX() + Math.cos(angle) * 25.0;
         double z = this.getZ() + Math.sin(angle) * 25.0;
         BlockPos p = BlockPos.containing(x, this.getY(), z);
         JurassicDinosaur mob = (JurassicDinosaur)P.create(((EntityType)JurassicEntities.DINOSAURS.get("plant_minion")), l, EntitySpawnReason.EVENT);
         if (mob != null) {
            mob.setPos(x, p.getY() + 0.1, z);
            mob.addTag(tag);
            mob.setPersistenceRequired();
            if (l.noCollision(mob)) {
               l.addFreshEntity(mob);
            }
         }
      }
   }

   public String ownerTag() {
      return "queen_" + this.getUUID();
   }

   public void cleanup(ServerLevel l) {
      QueenAttacks.cleanup(this.getUUID());
      VineTrapManager.releaseOwner(this.getUUID());

      for (ServerLevel world : l.getServer().getAllLevels()) {
         ArrayList<Entity> owned = new ArrayList();

         for (Entity e : world.getAllEntities()) {
            if (P.entityTags(e).contains(this.ownerTag())) {
               owned.add(e);
            }
         }

         owned.forEach(Entity::discard);
      }
   }

   public void clearBossBar() {
      this.bar.removeAllPlayers();
   }

   public void cancel() {
      if (this.level() instanceof ServerLevel l) {
         JurassicBossManager.finished(this.getUUID());
         this.cleanup(l);
      }

      this.bar.removeAllPlayers();
      this.discard();
   }

   public void die(DamageSource s) {
      if (this.level() instanceof ServerLevel l) {
         JurassicBossManager.finished(this.getUUID());
         this.cleanup(l);
      }

      this.bar.removeAllPlayers();
      super.die(s);
   }

   public void remove(RemovalReason r) {
      this.bar.removeAllPlayers();
      super.remove(r);
   }

   public void move(MoverType t, Vec3 v) {
   }

   public void push(Entity e) {
   }

   public void push(double x, double y, double z) {
   }

   public void pushFromExplosion(Vec3 v) {
   }

   public boolean isPushable() {
      return false;
   }

   public boolean removeWhenFarAway(double d) {
      return false;
   }

   public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag o$) {
      ValueOutput o = new ValueOutput(o$, this.registryAccess());
      super.addAdditionalSaveData(o$);
      Vec3 p = this.anchor == null ? this.position() : this.anchor;
      o.putDouble("AnchorX", p.x);
      o.putDouble("AnchorY", p.y);
      o.putDouble("AnchorZ", p.z);
      o.putBoolean("Phase2", this.secondPhase());
      o.putBoolean("FixedQueenHealth", true);
   }

   public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag i$) {
      ValueInput i = new ValueInput(i$, this.registryAccess());
      super.readAdditionalSaveData(i$);
      this.anchor = new Vec3(i.getDoubleOr("AnchorX", this.getX()), i.getDoubleOr("AnchorY", this.getY()), i.getDoubleOr("AnchorZ", this.getZ()));
      this.entityData.set(PHASE2, i.getBooleanOr("Phase2", false));
      this.applyFixedHealth(!i.getBooleanOr("FixedQueenHealth", false));
   }

   public void registerControllers(ControllerRegistrar c) {
      c.add(
         new AnimationController(this, "movement", 5, e -> e.setAndContinue(RawAnimation.begin().thenLoop("animation.carnivorous_queen." + (this.secondPhase() ? "idle_phase2" : "idle")))
         )
      );
      AnimationController<CarnivorousQueen> a = new AnimationController(this, "action", 3, e -> PlayState.STOP);

      for (String action : List.of("bite", "tentacle_slam", "spit", "cast_roots", "summon", "enraged")) {
         a.triggerableAnim(action, RawAnimation.begin().thenPlay("animation.carnivorous_queen." + action));
      }

      c.add(a);
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
