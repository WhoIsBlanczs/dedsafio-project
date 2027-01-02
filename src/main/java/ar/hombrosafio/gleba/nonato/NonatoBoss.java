package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.gleba.GlebaCombat;
import ar.hombrosafio.gleba.nonato.NonatoLayout.Rib;
import ar.hombrosafio.jurasico.QueenAttacks;
import ar.hombrosafio.jurasico.QueenHitboxes;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class NonatoBoss extends PathfinderMob implements GeoEntity {
   public static final float MODEL_SCALE = 4.0F;
   public static final int PARTICIPANT_RADIUS = 96;
   public static final int WAKE_RADIUS = 50;
   public static final int RING_START = 16;
   public static final int RING_END = 74;
   public static final int PUDDLE_FUSE = 36;
   public static final int PUDDLE_END = 150;
   public static final int SECTOR_FUSE = 60;
   public static final int SECTOR_GAP = 66;
   public static final int PULSE_CHARGE = 24;
   public static final int PULSE_GAP = 30;
   public static final int CORD_FUSE = 26;
   public static final int SCREAM_FUSE = 56;
   public static final float PULSE_DAMAGE = 14.0F;
   public static final float VOMIT_DAMAGE = 12.0F;
   public static final float PUDDLE_DAMAGE = 3.0F;
   public static final float SCREAM_DAMAGE = 6.0F;
   public static final float SECTOR_DAMAGE = 20.0F;
   public static final float BITE_DAMAGE = 8.0F;
   public static final float WALL_DAMAGE = 5.0F;
   public static final double VOMIT_RADIUS = 4.0;
   public static final double PUDDLE_RADIUS = 3.5;
   public static final double CORD_RADIUS = 3.0;
   public static final double SHELTER_LENGTH = 13.0;
   private static final Vec3 MOUTH = new Vec3(9.0, 12.5, 0.0);
   private static final Vec3 BELLY = new Vec3(7.0, 3.0, 0.0);
   private static final int RED = 16738864;
   private static final int BILE = 14084170;
   private static final int WHITE = 14214399;
   private static final int AMBER = 16756816;
   private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(NonatoBoss.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private static final Set<NonatoBoss> SHOWN = Collections.newSetFromMap(new WeakHashMap());
   private ServerBossEvent bar;
   private long lastTick;
   private static long serverTicks;
   private final List<NonatoBoss.Ring> rings = new ArrayList();
   private final List<NonatoBoss.Puddle> puddles = new ArrayList();
   private final List<NonatoBoss.Sectors> sectors = new ArrayList();
   private final List<NonatoBoss.Cord> cords = new ArrayList();
   private final List<NonatoBoss.Wall> walls = new ArrayList();
   private Vec3 anchor;
   private int cooldown = 80;
   private int stunned;
   private int screamFuse;
   private int placentaCooldown;
   private NonatoBoss.Attack last;
   public static final List<String> ACTIONS = List.of("pulse", "vomit", "grab", "birth", "scream", "awaken");

   private ServerBossEvent bar() {
      if (this.bar == null) {
         this.bar = new ServerBossEvent(this.getUUID(), Component.translatable("boss.hombrosafio.nonato"), BossBarColor.RED, BossBarOverlay.NOTCHED_10);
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

         for (NonatoBoss boss : new ArrayList(SHOWN)) {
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

   public NonatoBoss(EntityType<? extends NonatoBoss> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.setPersistenceRequired();
      this.xpReward = 500;
      QueenHitboxes.track(this);
   }

   public int phase() {
      return (Integer)this.entityData.get(PHASE);
   }

   public void setPhase(int phase) {
      this.entityData.set(PHASE, phase);
   }

   public int puddles() {
      return this.puddles.size();
   }

   public int rings() {
      return this.rings.size();
   }

   public boolean invulnerableNow() {
      return this.stunned > 0 || this.phase() == 0;
   }

   public void prepare() {
      this.anchor = this.position();
      this.setYRot(-90.0F);
      this.setYBodyRot(-90.0F);
      this.setYHeadRot(-90.0F);
      this.applyHealth(true);
   }

   public void applyHealth(boolean fill) {
      float fraction = this.getHealth() / Math.max(1.0F, this.getMaxHealth());
      this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(NonatoWorld.data().hearts * 2.0);
      this.setHealth(fill ? this.getMaxHealth() : Math.max(1.0F, fraction * this.getMaxHealth()));
   }

   public double getAttributeValue(Holder<Attribute> attribute) {
      return attribute.equals(Attributes.MAX_HEALTH)
         ? Math.clamp(this.getAttributes().getBaseValue(attribute), 2.0, 2000000.0)
         : super.getAttributeValue(attribute);
   }

   private float raw(float finalDamage) {
      return GlebaCombat.rawForAncestral(finalDamage) * (1.0F + (Math.max(1, this.phase()) - 1) * 0.15F);
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      if (this.invulnerableNow()) {
         return false;
      } else {
         return source.getEntity() != null && source.getEntity().entityTags().contains(this.ownerTag()) ? false : super.hurt(source, amount);
      }
   }

   public String ownerTag() {
      return "nonato_" + this.getUUID();
   }

   public List<ServerPlayer> participants() {
      return this.level() instanceof ServerLevel l
         ? l.players().stream().filter(p -> !p.isSpectator() && !p.isCreative() && p.isAlive() && this.distanceToSqr(p) < 9216.0).toList()
         : List.of();
   }

   private void sound(SoundEvent event, float volume, float pitch) {
      this.level().playSound(null, this.getX(), this.getY() + 18.0, this.getZ(), event, SoundSource.HOSTILE, volume, pitch);
   }

   private void sound(Vec3 pos, SoundEvent event, float volume, float pitch) {
      this.level().playSound(null, pos.x, pos.y, pos.z, event, SoundSource.HOSTILE, volume, pitch);
   }

   private Vec3 mouth() {
      return this.anchor.add(MOUTH);
   }

   private Vec3 belly() {
      return this.anchor.add(BELLY);
   }

   private void cue(String text, int color, float shake, float flash) {
      if (this.level() instanceof ServerLevel l) {
         for (ServerPlayer p : l.players()) {
            if (this.distanceToSqr(p) < 12100.0) {
               cue(p, text, color, shake, flash);
            }
         }
      }
   }

   private static void cue(ServerPlayer p, String text, int color, float shake, float flash) {
      if (ServerPlayNetworking.canSend(p, NonatoCuePayload.TYPE)) {
         ServerPlayNetworking.send(p, new NonatoCuePayload(text, color, shake, flash));
      }
   }

   public void tick() {
      super.tick();
      if (!this.isDeadOrDying() && !this.isRemoved()) {
         if (this.anchor == null) {
            this.anchor = this.position();
         }

         this.setPos(this.anchor.x, this.anchor.y, this.anchor.z);
         this.setDeltaMovement(Vec3.ZERO);
         this.setYRot(-90.0F);
         this.setYBodyRot(-90.0F);
         this.setYHeadRot(-90.0F);
         if (this.level() instanceof ServerLevel l) {
            List var6 = l.players().stream().filter(p -> this.distanceToSqr(p) < 12100.0).toList();
            this.lastTick = serverTicks;
            ServerBossEvent bar = this.bar();

            for (ServerPlayer p : new ArrayList(bar.getPlayers())) {
               if (!var6.contains(p)) {
                  bar.removePlayer(p);
               }
            }

            if (this.phase() > 0) {
               var6.forEach(bar::addPlayer);
               if (!var6.isEmpty()) {
                  SHOWN.add(this);
               }
            }

            bar.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
            List<ServerPlayer> players = this.participants();
            if (this.phase() == 0) {
               if (l.players().stream().anyMatch(p -> !p.isSpectator() && this.distanceToSqr(p) < 2500.0)) {
                  this.awaken();
               }
            } else {
               if (this.tickCount % 40 == 0) {
                  this.sound(SoundEvents.WARDEN_HEARTBEAT, 3.0F, this.phase() == 3 ? 1.2F : 0.8F);
               }

               int due = this.getHealth() <= this.getMaxHealth() / 3.0F ? 3 : (this.getHealth() <= this.getMaxHealth() * 2.0F / 3.0F ? 2 : 1);
               if (due > this.phase()) {
                  this.advance(due);
               }

               this.tickHazards(l, players);
               if (this.stunned > 0) {
                  this.stunned--;
               } else {
                  if (this.placentaCooldown > 0) {
                     this.placentaCooldown--;
                  }

                  if (this.screamFuse > 0 && --this.screamFuse == 0) {
                     this.screamNow(l, players);
                  }

                  if (NonatoWorld.data().automatic && !players.isEmpty() && --this.cooldown <= 0) {
                     this.perform(this.choose(l));

                     this.cooldown = switch (this.phase()) {
                        case 2 -> 90;
                        case 3 -> 70;
                        default -> 110;
                     };
                  }
               }
            }
         }
      } else {
         this.hideBar();
      }
   }

   private void awaken() {
      this.setPhase(1);
      this.cooldown = 70;
      this.stunned = 60;
      this.triggerAnim("action", "awaken");
      this.sound(SoundEvents.WARDEN_EMERGE, 6.0F, 0.6F);
      if (this.level() instanceof ServerLevel l) {
         NonatoHazard.spawn(l, this, 7, this.anchor, 0, 60, 1.0F, 0.0F);
      }

      this.cue("EL NONATO DESPERTÓ", 16738864, 1.2F, 0.5F);
   }

   private void advance(int phase) {
      this.setPhase(phase);
      this.stunned = 60;
      this.cooldown = 30;
      this.triggerAnim("action", "awaken");
      this.sound(SoundEvents.WARDEN_ROAR, 6.0F, phase == 3 ? 0.75F : 0.6F);
      if (this.level() instanceof ServerLevel l) {
         l.getServer()
            .getPlayerList()
            .broadcastSystemMessage(
               Component.literal(phase == 2 ? "El Nonato abrió los ojos." : "El Nonato se desgarra por dentro.").withStyle(ChatFormatting.DARK_RED), false
            );
         NonatoHazard.spawn(l, this, 7, this.anchor, 0, 70, phase == 3 ? 1.5F : 1.2F, 0.0F);
         this.sound((SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), 5.0F, 0.5F);
      }

      this.cue(phase == 2 ? "FASE 2: ABRIÓ LOS OJOS" : "FASE FINAL: SE DESGARRA", 16738864, 1.8F, 0.8F);
   }

   private NonatoBoss.Attack choose(ServerLevel level) {
      ArrayList<NonatoBoss.Attack> options = new ArrayList(
         List.of(
            NonatoBoss.Attack.PULSE,
            NonatoBoss.Attack.VOMIT,
            NonatoBoss.Attack.PULSE,
            NonatoBoss.Attack.VOMIT,
            NonatoBoss.Attack.CORD,
            NonatoBoss.Attack.BIRTH,
            NonatoBoss.Attack.SCREAM
         )
      );
      if (this.phase() >= 2 && this.placentaCooldown == 0 && this.placentas(level) < 2) {
         options.add(NonatoBoss.Attack.PLACENTAS);
      }

      if (this.phase() == 3) {
         options.add(NonatoBoss.Attack.HEMORRHAGE);
         options.add(NonatoBoss.Attack.HEMORRHAGE);
         if (this.walls.isEmpty()) {
            options.add(NonatoBoss.Attack.CONTRACTION);
         }
      }

      options.removeIf(a -> a == this.last);
      if (this.minions(level) >= 12) {
         options.remove(NonatoBoss.Attack.BIRTH);
      }

      NonatoBoss.Attack choice = (NonatoBoss.Attack)options.get(this.getRandom().nextInt(options.size()));
      this.last = choice;
      return choice;
   }

   private int minions(ServerLevel level) {
      return level.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(100.0), m -> m.entityTags().contains(this.ownerTag())).size();
   }

   private int placentas(ServerLevel level) {
      return level.getEntitiesOfClass(NonatoPlacenta.class, this.getBoundingBox().inflate(100.0), m -> true).size();
   }

   public void perform(NonatoBoss.Attack attack) {
      if (this.level() instanceof ServerLevel l && this.isAlive() && this.phase() != 0) {
         this.triggerAnim("action", attack.animation);
         List<ServerPlayer> players = this.participants();
         switch (attack) {
            case PULSE:
               this.sound(SoundEvents.WARDEN_SONIC_CHARGE, 4.0F, 0.5F);
               this.cue("LATIDO: ¡SALTÁ LA ONDA!", 16738864, 0.2F, 0.0F);

               for (int beat = 0; beat < this.phase(); beat++) {
                  int delay = 24 + beat * 30;
                  this.rings.add(new NonatoBoss.Ring(delay));
                  NonatoHazard.spawn(l, this, 0, this.anchor, delay, delay + 90, 16.0F, 0.8F);
               }
               break;
            case VOMIT:
               this.sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F);
               this.sound(this.mouth(), SoundEvents.PLAYER_BURP, 6.0F, 0.5F);
               this.cue("VÓMITO: ¡SALÍ DE LOS CÍRCULOS!", 14084170, 0.3F, 0.0F);
               int each = this.phase() >= 2 ? 2 : 1;

               for (ServerPlayer p : players) {
                  for (int n = 0; n < each; n++) {
                     double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
                     double offset = n == 0 ? 0.0 : 7.0;
                     Vec3 pos = new Vec3(p.getX() + Math.cos(angle) * offset, this.anchor.y, p.getZ() + Math.sin(angle) * offset);
                     this.puddles.add(new NonatoBoss.Puddle(pos));
                     NonatoHazard fx = NonatoHazard.spawn(l, this, 1, pos, 36, 150, 4.0F, 3.5F);
                     if (fx != null) {
                        fx.origin(this.mouth());
                     }
                  }
               }
               break;
            case CORD:
               this.sound(SoundEvents.SCULK_CLICKING, 5.0F, 0.5F);
               ArrayList<ServerPlayer> targets = new ArrayList(players);
               Collections.shuffle(targets);

               for (ServerPlayer p : targets.subList(0, (int)Math.min(targets.size(), Math.ceil(targets.size() / 3.0) + this.phase() - 1.0))) {
                  Vec3 pos = new Vec3(p.getX(), this.anchor.y, p.getZ());
                  NonatoHazard fx = NonatoHazard.spawn(l, this, 2, pos, 26, 50, 3.0F, 0.0F);
                  if (fx != null) {
                     fx.origin(this.belly()).target(p);
                     this.cords.add(new NonatoBoss.Cord(p, pos, fx));
                     cue(p, "CORDÓN: ¡CORRÉ DEL CÍRCULO!", 16738864, 0.2F, 0.0F);
                     this.sound(pos, SoundEvents.SCULK_BLOCK_SPREAD, 4.0F, 0.5F);
                  }
               }
               break;
            case BIRTH:
               this.sound(SoundEvents.SLIME_SQUISH, 5.0F, 0.5F);
               this.sound(this.mouth(), SoundEvents.SNIFFER_EGG_PLOP, 6.0F, 0.5F);
               this.cue("PARTO: ¡REVENTÁ LOS HUEVOS!", 16756816, 0.3F, 0.0F);

               for (int n = 0; n < 1 + this.phase(); n++) {
                  double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
                  double distance = 24.0 + this.getRandom().nextDouble() * 24.0;
                  NonatoEgg.spawn(
                     l, this, new Vec3(this.getX() + Math.cos(angle) * distance, this.anchor.y, this.getZ() + Math.sin(angle) * distance), this.mouth()
                  );
               }
               break;
            case PLACENTAS:
               this.placentaCooldown = 800;
               this.sound(SoundEvents.SCULK_BLOCK_SPREAD, 5.0F, 0.5F);
               this.cue("PLACENTAS: ¡ROMPELAS, LO CURAN!", 16738864, 0.2F, 0.0F);
               double offset = this.getRandom().nextDouble() * Math.PI * 2.0;

               for (int n = 0; n < 2 + this.phase(); n++) {
                  NonatoPlacenta placenta = (NonatoPlacenta)Nonato.PLACENTA.create(l, EntitySpawnReason.EVENT);
                  if (placenta != null) {
                     double angle = offset + n * Math.PI * 2.0 / (2 + this.phase());
                     placenta.bind(this);
                     placenta.setPos(this.getX() + Math.cos(angle) * 46.0, this.anchor.y, this.getZ() + Math.sin(angle) * 46.0);
                     l.addFreshEntity(placenta);
                     NonatoHazard fx = NonatoHazard.spawn(l, this, 8, placenta.position(), 0, Integer.MAX_VALUE, 0.0F, 0.0F);
                     if (fx != null) {
                        fx.origin(this.belly()).target(placenta);
                     }
                  }
               }
               break;
            case SCREAM:
               this.screamFuse = 56;
               this.sound(SoundEvents.WARDEN_SONIC_CHARGE, 6.0F, 0.7F);
               this.cue("LLANTO: ¡METETE EN LA ZONA VERDE!", 14214399, 0.2F, 0.0F);
               NonatoHazard fx = NonatoHazard.spawn(l, this, 4, this.mouth(), 56, 96, 0.0F, 0.0F);

               for (Rib cover : this.covers()) {
                  Vec3 from = new Vec3(this.getX(), 0.0, this.getZ());
                  Vec3 at = new Vec3(cover.x(), 0.0, cover.z());
                  Vec3 out = at.subtract(from).normalize();
                  NonatoHazard marker = NonatoHazard.spawn(
                     l, this, 5, new Vec3(cover.x(), this.anchor.y, cover.z()).add(out.scale(cover.radius())), 0, 64, 13.0F, (float)cover.radius()
                  );
                  if (marker != null) {
                     marker.origin(new Vec3(cover.x(), this.anchor.y, cover.z()).add(out.scale(cover.radius() + 1.0)));
                  }
               }
               break;
            case HEMORRHAGE:
               int start = this.getRandom().nextInt(6);
               int mask = 0;

               for (int n = 0; n < 3; n++) {
                  mask |= 1 << (start + n * 2) % 6;
               }

               this.sectors.add(new NonatoBoss.Sectors(mask, 0));
               if (this.phase() == 3) {
                  this.sectors.add(new NonatoBoss.Sectors(~mask & 63, 66));
               }

               this.sound(SoundEvents.WARDEN_ROAR, 5.0F, 0.5F);
               this.cue("HEMORRAGIA: ¡SALÍ DE LO NARANJA!", 16738864, 0.4F, 0.0F);
               break;
            case CONTRACTION:
               if (!this.walls.isEmpty()) {
                  return;
               }

               int life = 250;
               NonatoHazard fx = NonatoHazard.spawn(l, this, 6, this.anchor, 0, life, 0.0F, 0.0F);
               if (fx != null) {
                  this.walls.add(new NonatoBoss.Wall(fx));
               }

               this.sound(SoundEvents.WARDEN_DIG, 6.0F, 0.5F);
               this.sound(SoundEvents.WARDEN_AGITATED, 6.0F, 0.5F);
               this.cue("CONTRACCIÓN: ¡ACERCATE AL NONATO!", 16738864, 0.7F, 0.5F);
         }
      }
   }

   private List<Rib> covers() {
      NonatoLayout layout = NonatoWorld.layout();
      return layout == null ? List.of() : layout.tumors.stream().filter(t -> Math.hypot(t.x() - this.getX(), t.z() - this.getZ()) < 74.0).toList();
   }

   private boolean sheltered(ServerPlayer p) {
      double px = p.getX() - this.getX();
      double pz = p.getZ() - this.getZ();

      for (Rib cover : this.covers()) {
         double cx = cover.x() - this.getX();
         double cz = cover.z() - this.getZ();
         double length = Math.hypot(cx, cz);
         double ux = cx / length;
         double uz = cz / length;
         double along = px * ux + pz * uz - (length + cover.radius());
         double across = Math.abs(px * -uz + pz * ux);
         if (along >= -cover.radius() - 1.0 && along <= 14.0 && across <= cover.radius() + 0.5) {
            return true;
         }
      }

      return false;
   }

   private static boolean grounded(ServerPlayer p, Vec3 anchor) {
      return p.getY() < anchor.y + 1.3;
   }

   private void hit(ServerLevel l, ServerPlayer p, float damage) {
      p.hurtServer(l, GlebaCombat.source(this, true), this.raw(damage));
   }

   private void screamNow(ServerLevel l, List<ServerPlayer> players) {
      this.sound(SoundEvents.WARDEN_SONIC_BOOM, 7.0F, 0.5F);
      this.cue("", 14214399, 1.6F, 0.35F);

      for (ServerPlayer p : players) {
         if (!this.sheltered(p)) {
            this.hit(l, p, 6.0F);
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            cue(p, "", 14214399, 2.2F, 1.0F);
         }
      }
   }

   private void tickHazards(ServerLevel l, List<ServerPlayer> players) {
      Iterator<NonatoBoss.Ring> it = this.rings.iterator();

      while (it.hasNext()) {
         NonatoBoss.Ring ring = (NonatoBoss.Ring)it.next();
         if (ring.delay <= 0) {
            ring.radius += 0.8;

            for (ServerPlayer p : players) {
               double d = Math.hypot(p.getX() - this.getX(), p.getZ() - this.getZ());
               if (Math.abs(d - ring.radius) < 1.6 && grounded(p, this.anchor) && ring.hit.add(p.getUUID())) {
                  this.hit(l, p, 14.0F);
                  p.push(0.0, 0.45, 0.0);
                  p.connection.send(new ClientboundSetEntityMotionPacket(p));
                  cue(p, "", 16738864, 1.0F, 0.7F);
               }
            }

            if (ring.radius > 74.0) {
               it.remove();
            }
         } else if (--ring.delay == 0) {
            this.sound(SoundEvents.WARDEN_HEARTBEAT, 6.0F, 0.6F);
            this.sound((SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), 2.5F, 0.5F);
            this.cue("", 16738864, 0.7F, 0.0F);
         }
      }

      it = this.puddles.iterator();

      while (it.hasNext()) {
         NonatoBoss.Puddle puddle = (NonatoBoss.Puddle)it.next();
         puddle.age++;
         if (puddle.age == 36) {
            this.sound(puddle.pos, SoundEvents.SLIME_SQUISH, 4.0F, 0.5F);
            this.sound(puddle.pos, SoundEvents.GENERIC_SPLASH, 3.0F, 0.6F);
            l.sendParticles(ParticleTypes.ITEM_SLIME, puddle.pos.x, puddle.pos.y + 1.0, puddle.pos.z, 40, 2.0, 1.0, 2.0, 0.2);

            for (ServerPlayer p : players) {
               if (p.position().distanceToSqr(puddle.pos) < 16.0 && grounded(p, this.anchor)) {
                  this.hit(l, p, 12.0F);
                  cue(p, "", 14084170, 0.9F, 0.7F);
               }
            }
         } else if (puddle.age > 36 && puddle.age % 10 == 0) {
            for (ServerPlayer p : players) {
               if (p.position().distanceToSqr(puddle.pos) < 12.25 && grounded(p, this.anchor)) {
                  this.hit(l, p, 3.0F);
                  p.addEffect(new MobEffectInstance(MobEffects.POISON, 40));
                  cue(p, "", 14084170, 0.0F, 0.35F);
               }
            }
         }

         if (puddle.age >= 150) {
            it.remove();
         }
      }

      it = this.sectors.iterator();

      while (it.hasNext()) {
         NonatoBoss.Sectors set = (NonatoBoss.Sectors)it.next();
         set.age++;
         if (set.age >= 0 && !set.shown) {
            set.shown = true;
            NonatoHazard fx = NonatoHazard.spawn(l, this, 3, this.anchor, 60, 100, 0.0F, 0.0F);
            if (fx != null) {
               fx.mask(set.mask());
            }
         }

         if (set.age >= 60) {
            this.sound((SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), 4.0F, 0.5F);
            this.sound(SoundEvents.WARDEN_ATTACK_IMPACT, 6.0F, 0.5F);
            this.cue("", 16738864, 1.3F, 0.0F);

            for (ServerPlayer p : players) {
               int s = (int)Math.floor(Math.floorMod((int)Math.toDegrees(Math.atan2(p.getZ() - this.getZ(), p.getX() - this.getX())), 360) / 60.0);
               if (set.marked[s] && grounded(p, this.anchor)) {
                  this.hit(l, p, 20.0F);
                  cue(p, "", 16738864, 1.6F, 1.0F);
               }
            }

            it.remove();
         }
      }

      it = this.cords.iterator();

      while (it.hasNext()) {
         NonatoBoss.Cord cord = (NonatoBoss.Cord)it.next();
         cord.age++;
         if (cord.age == 26) {
            this.sound(cord.pos, SoundEvents.SLIME_ATTACK, 5.0F, 0.5F);
            l.sendParticles(ParticleTypes.ITEM_SLIME, cord.pos.x, cord.pos.y + 0.5, cord.pos.z, 30, 1.0, 0.3, 1.0, 0.2);
            ServerPlayer p = cord.target;
            if (players.contains(p) && Math.hypot(p.getX() - cord.pos.x, p.getZ() - cord.pos.z) <= 3.0) {
               cord.caught = true;
               cord.fx.mask(1);
               QueenAttacks.pull(this, List.of(p));
               cue(p, "¡ATRAPADO! APRETÁ ESPACIO", 16738864, 1.2F, 0.8F);
               this.sound(p.position(), SoundEvents.WARDEN_TENDRIL_CLICKS, 4.0F, 0.6F);
            }
         }

         if (cord.caught) {
            if (QueenAttacks.pulling(cord.target) && cord.target.isAlive()) {
               cord.fx.life(cord.age + 80);
            } else {
               cord.fx.discard();
               it.remove();
            }
         } else if (cord.age > 26) {
            it.remove();
         }
      }

      it = this.walls.iterator();

      while (it.hasNext()) {
         NonatoBoss.Wall wall = (NonatoBoss.Wall)it.next();
         wall.age++;
         double radius = NonatoHazard.wallRadius(wall.age);
         if (wall.age % 30 == 0) {
            this.sound(SoundEvents.WARDEN_HEARTBEAT, 5.0F, 0.5F);
         }

         if (wall.age % 10 == 0) {
            for (ServerPlayer p : players) {
               double d = Math.hypot(p.getX() - this.getX(), p.getZ() - this.getZ());
               if (d > radius) {
                  this.hit(l, p, 5.0F);
                  Vec3 inward = new Vec3(this.getX() - p.getX(), 0.0, this.getZ() - p.getZ()).normalize().scale(0.9);
                  p.push(inward.x, 0.2, inward.z);
                  p.connection.send(new ClientboundSetEntityMotionPacket(p));
                  cue(p, "", 16738864, 0.8F, 0.8F);
               }
            }
         }

         if (wall.age >= 250) {
            it.remove();
         }
      }

      if (this.tickCount % 20 == 0) {
         for (ServerPlayer p : players) {
            if (QueenAttacks.pulling(p) && this.distanceToSqr(p) < 256.0) {
               this.hit(l, p, 8.0F);
            }
         }
      }
   }

   public void cleanup() {
      if (this.level() instanceof ServerLevel l) {
         QueenAttacks.cleanup(this.getUUID());
         this.rings.clear();
         this.puddles.clear();
         this.sectors.clear();
         this.cords.clear();
         this.walls.clear();

         for (Entity e : new ArrayList(
            l.getEntitiesOfClass(
               Entity.class, this.getBoundingBox().inflate(160.0), ex -> ex.entityTags().contains(this.ownerTag()) || ex instanceof NonatoPlacenta
            )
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
         NonatoWorld.defeated(l, this);
         NonatoHazard.spawn(l, this, 7, this.anchor, 0, 110, 2.0F, 0.0F);
         this.cue("EL NONATO HA MUERTO", 16738864, 3.0F, 1.0F);
         this.sound(SoundEvents.WARDEN_DEATH, 8.0F, 0.5F);
      }

      this.hideBar();
      super.die(source);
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

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
      super.addAdditionalSaveData(output$);
      Vec3 p = this.anchor == null ? this.position() : this.anchor;
      output.putDouble("AnchorX", p.x);
      output.putDouble("AnchorY", p.y);
      output.putDouble("AnchorZ", p.z);
      output.putInt("NonatoPhase", this.phase());
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
      super.readAdditionalSaveData(input$);
      this.anchor = new Vec3(input.getDoubleOr("AnchorX", this.getX()), input.getDoubleOr("AnchorY", this.getY()), input.getDoubleOr("AnchorZ", this.getZ()));
      this.setPhase(input.getIntOr("NonatoPhase", 0));
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            "body", 6, event -> event.setAndContinue(RawAnimation.begin().thenLoop("animation.nonato." + (this.phase() >= 2 ? "idle_awake" : "idle")))
         )
      );
      AnimationController<NonatoBoss> action = new AnimationController("action", 3, event -> PlayState.STOP);

      for (String name : ACTIONS) {
         action.triggerableAnim(name, RawAnimation.begin().thenPlay("animation.nonato." + name));
      }

      controllers.add(action);
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public enum Attack {
      PULSE("latido", "Latido", "pulse"),
      VOMIT("vomito", "Vómito", "vomit"),
      CORD("cordon", "Cordón", "grab"),
      BIRTH("parto", "Parto", "birth"),
      PLACENTAS("placentas", "Placentas", "birth"),
      SCREAM("llanto", "Llanto", "scream"),
      HEMORRHAGE("hemorragia", "Hemorragia", "pulse"),
      CONTRACTION("contraccion", "Contracción", "birth");

      public final String id;
      public final String label;
      public final String animation;

      Attack(String id, String label, String animation) {
         this.id = id;
         this.label = label;
         this.animation = animation;
      }

      public static NonatoBoss.Attack byId(String id) {
         for (NonatoBoss.Attack a : values()) {
            if (a.id.equals(id)) {
               return a;
            }
         }

         return null;
      }
   }

   private static final class Cord {
      final ServerPlayer target;
      final Vec3 pos;
      final NonatoHazard fx;
      int age;
      boolean caught;

      Cord(ServerPlayer target, Vec3 pos, NonatoHazard fx) {
         this.target = target;
         this.pos = pos;
         this.fx = fx;
      }
   }

   private static final class Puddle {
      final Vec3 pos;
      int age;

      Puddle(Vec3 pos) {
         this.pos = pos;
      }
   }

   private static final class Ring {
      double radius = 16.0;
      int delay;
      final Set<UUID> hit = new HashSet();

      Ring(int delay) {
         this.delay = delay;
      }
   }

   private static final class Sectors {
      final boolean[] marked = new boolean[6];
      int age;
      boolean shown;

      Sectors(int mask, int wait) {
         for (int s = 0; s < 6; s++) {
            this.marked[s] = (mask >> s & 1) != 0;
         }

         this.age = -wait;
      }

      int mask() {
         int m = 0;

         for (int s = 0; s < 6; s++) {
            if (this.marked[s]) {
               m |= 1 << s;
            }
         }

         return m;
      }
   }

   private static final class Wall {
      final NonatoHazard fx;
      int age;

      Wall(NonatoHazard fx) {
         this.fx = fx;
      }
   }
}
