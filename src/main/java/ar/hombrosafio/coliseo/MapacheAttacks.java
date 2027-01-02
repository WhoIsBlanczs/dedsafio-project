package ar.hombrosafio.coliseo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.Casino;
import ar.hombrosafio.EndAccess;
import ar.hombrosafio.MountainPortal;
import ar.hombrosafio.SafeManager;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class MapacheAttacks {
   public static final int MAX_WAVES = 3;
   public static final int MAX_STORMS = 2;
   public static final int MAX_SPIT_CIRCLES = 16;
   public static final int MAX_FIREBALLS = 4;
   public static final double FIREBALL_SPEED = 1.6;
   public static final double FIREBALL_RANGE = 90.0;
   public static final double FIREBALL_BREAK = 7.0;
   public static final double FIREBALL_HURT = 11.0;
   public static final float FIREBALL_DAMAGE = 160.0F;
   public static final double SCRATCH_RADIUS = 3.2;
   public static final float SCRATCH_DAMAGE = 108.0F;
   public static final int SCRATCH_EVERY = 6;
   private static final Map<UUID, Long> lastScratch = new HashMap();
   public static final double WAVE_RADIUS = 40.0;
   public static final double WAVE_DODGE = 0.9;
   public static final double SPIT_RADIUS = 3.5;
   public static final double SPIT_RANGE = 48.0;
   public static final double STORM_RANGE = 80.0;
   public static final double GRAB_RANGE = 6.5;
   public static final float WAVE_DAMAGE = 124.0F;
   public static final float SPIT_DAMAGE = 135.0F;
   public static final float STORM_DAMAGE = 147.0F;
   public static final float GRAB_BREAK = 30.0F;
   public static final float GRAB_DAMAGE = 5.0F;
   private static final ResourceKey<DamageType> SQUEEZE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "mapache_squeeze")
   );
   public static final int SPIT_FUSE = 30;
   public static final int MAX_SPITS = 8;
   public static final int STORM_WARN = 30;
   public static final int MAX_BOLTS = 24;
   public static final int GRAB_TIME = 100;
   public static final int GRAB_EVERY = 10;
   private static final int RING_POINTS = 40;
   private static final int MAX_SPARKED = 30;
   private static final List<MapacheAttacks.Wave> waves = new ArrayList();
   private static final List<MapacheAttacks.Spit> spits = new ArrayList();
   private static final List<MapacheAttacks.Storm> storms = new ArrayList();
   private static final Map<UUID, MapacheAttacks.Grab> grabs = new HashMap();
   private static final List<MapacheAttacks.Fireball> fireballs = new ArrayList();
   private static List<MapacheAttacks.Spot> spots;
   private static final Set<Integer> usedSpots = new HashSet();
   private static final Map<UUID, Integer> countdowns = new HashMap();
   public static final int COUNTDOWN = 60;

   private MapacheAttacks() {
   }

   static List<ServerPlayer> travelers(ServerPlayer boss) {
      ArrayList<ServerPlayer> list = new ArrayList();

      for (ServerPlayer p : boss.level().getServer().getPlayerList().getPlayers()) {
         if (p != boss
            && p.isAlive()
            && !p.isSpectator()
            && p.gameMode.getGameModeForPlayer() != GameType.CREATIVE
            && p.level().dimension().location().getNamespace().equals("minecraft")) {
            list.add(p);
         }
      }

      return list;
   }

   static List<ServerPlayer> fighters(ServerPlayer boss, double range) {
      ArrayList<ServerPlayer> list = new ArrayList();

      for (ServerPlayer p : ((ServerLevel)boss.level()).players()) {
         if (p != boss && p.isAlive() && !p.isSpectator() && p.gameMode.getGameModeForPlayer() != GameType.CREATIVE && p.distanceTo(boss) <= range) {
            list.add(p);
         }
      }

      return list;
   }

   private static void push(ServerPlayer p, Vec3 motion) {
      p.setDeltaMovement(motion);
      p.connection.send(new ClientboundSetEntityMotionPacket(p));
   }

   public static boolean wave(ServerPlayer boss) {
      if (waves.size() >= 3) {
         return false;
      }

      ServerLevel level = ((net.minecraft.server.level.ServerLevel)boss.level());
      waves.add(new MapacheAttacks.Wave(level, boss.position(), boss.getUUID()));
      level.playSound(null, boss.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 5.0F, 0.6F);
      level.playSound(null, boss.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, boss.getX(), boss.getY() + 0.3, boss.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
      return true;
   }

   private static void waveTick(MapacheAttacks.Wave w) {
      int t = ++w.t;
      double r = Math.min(40.0, t);
      DustParticleOptions dust = ar.hombrosafio.compat.P.polvo(13207354, 2.5F);

      for (int i = 0; i < 40; i++) {
         double a = (i + t % 2 * 0.5) * 2.0 * Math.PI / 40.0;
         w.level
            .sendParticles(
               (ParticleOptions)(i % 4 == 0 ? ParticleTypes.CLOUD : dust),
               w.center.x + Math.cos(a) * r,
               w.center.y + 0.2,
               w.center.z + Math.sin(a) * r,
               1,
               0.1,
               0.05,
               0.1,
               0.0
            );
      }

      if (t % 6 == 0) {
         w.level.playSound(null, w.center.x, w.center.y, w.center.z, SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 3.0F, 0.5F);
      }

      ServerPlayer boss = w.level.getServer().getPlayerList().getPlayer(w.boss);

      for (ServerPlayer p : w.level.players()) {
         if (!p.getUUID().equals(w.boss) && p.isAlive() && !p.isSpectator() && !w.hit.contains(p.getUUID())) {
            double d = Math.hypot(p.getX() - w.center.x, p.getZ() - w.center.z);
            if (!(d > r + 0.5) && !(d < r - 1.5) && !(p.getY() > w.center.y + 0.9) && !(p.getY() < w.center.y - 3.0)) {
               w.hit.add(p.getUUID());
               P.hurtServer(p, w.level, boss == null ? w.level.damageSources().generic() : w.level.damageSources().mobAttack(boss), 124.0F);
               Vec3 away = new Vec3(p.getX() - w.center.x, 0.0, p.getZ() - w.center.z);
               if (away.lengthSqr() < 1.0E-4) {
                  away = new Vec3(1.0, 0.0, 0.0);
               }

               push(p, away.normalize().scale(2.6).add(0.0, 0.9, 0.0));
            }
         }
      }
   }

   public static boolean spit(ServerPlayer boss) {
      List<ServerPlayer> targets = fighters(boss, 48.0);
      if (targets.isEmpty()) {
         P.sendOverlayMessage(boss, Component.literal("§7No hay nadie a tiro."));
         return false;
      }

      if (spits.size() >= 16) {
         return false;
      }

      ArrayList<ServerPlayer> shuffled = new ArrayList(targets);
      Collections.shuffle(shuffled);
      Vec3 mouth = boss.getEyePosition();
      ArrayList<Vec3> chosen = new ArrayList();

      for (ServerPlayer p : shuffled) {
         if (chosen.size() >= 8 || spits.size() + chosen.size() >= 16) {
            break;
         }

         Vec3 pos = p.position();
         if (chosen.stream().noneMatch(c -> c.distanceToSqr(pos) < 49.0)) {
            chosen.add(pos);
         }
      }

      for (Vec3 pos : chosen) {
         spits.add(new MapacheAttacks.Spit((ServerLevel)boss.level(), mouth, pos, boss.getUUID()));
      }

      boss.level().playSound(null, boss.blockPosition(), SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE, 5.0F, 0.4F);
      boss.level().playSound(null, boss.blockPosition(), SoundEvents.ELDER_GUARDIAN_HURT, SoundSource.HOSTILE, 4.0F, 0.5F);
      return true;
   }

   private static void spitTick(MapacheAttacks.Spit s) {
      int t = ++s.t;
      ServerLevel level = s.level;
      int flight = 15;
      if (t <= flight) {
         double k = (double)t / flight;
         Vec3 at = s.from.lerp(s.pos, k).add(0.0, Math.sin(k * Math.PI) * 6.0, 0.0);
         level.sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y, at.z, 3, 0.15, 0.15, 0.15, 0.0);
      }

      if (t % 2 == 0) {
         DustParticleOptions dust = ar.hombrosafio.compat.P.polvo(t > 20 ? 14217818 : 7323450, 1.6F);

         for (int i = 0; i < 12; i++) {
            double a = (i + t * 0.1) * 2.0 * Math.PI / 12.0;
            level.sendParticles(dust, s.pos.x + Math.cos(a) * 3.5, s.pos.y + 0.15, s.pos.z + Math.sin(a) * 3.5, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }

      if (t == 30) {
         level.playSound(null, s.pos.x, s.pos.y, s.pos.z, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 3.0F, 0.5F);
         level.sendParticles(ParticleTypes.ITEM_SLIME, s.pos.x, s.pos.y + 0.4, s.pos.z, 24, 1.75, 0.3, 1.75, 0.1);
         level.sendParticles(ParticleTypes.SNEEZE, s.pos.x, s.pos.y + 0.3, s.pos.z, 10, 1.75, 0.2, 1.75, 0.02);
         ServerPlayer boss = level.getServer().getPlayerList().getPlayer(s.boss);

         for (ServerPlayer p : level.players()) {
            if (!p.getUUID().equals(s.boss)
               && p.isAlive()
               && !p.isSpectator()
               && !(Math.hypot(p.getX() - s.pos.x, p.getZ() - s.pos.z) > 3.5)
               && !(Math.abs(p.getY() - s.pos.y) > 3.0)) {
               P.hurtServer(p, level, boss == null ? level.damageSources().generic() : level.damageSources().mobAttack(boss), 135.0F);
               p.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
               p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
            }
         }
      }
   }

   public static boolean storm(ServerPlayer boss) {
      List<ServerPlayer> targets = fighters(boss, 80.0);
      if (targets.isEmpty()) {
         P.sendOverlayMessage(boss, Component.literal("§7No hay nadie a tiro."));
         return false;
      }

      if (storms.size() >= 2) {
         return false;
      }

      storms.add(new MapacheAttacks.Storm((ServerLevel)boss.level(), targets.stream().map(Entity::getUUID).toList(), boss.getUUID()));

      for (ServerPlayer p : targets) {
         p.level().playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.2F, 0.6F);
      }

      return true;
   }

   private static void stormTick(MapacheAttacks.Storm s) {
      int t = ++s.t;
      ServerLevel level = s.level;
      PlayerList players = level.getServer().getPlayerList();
      if (t >= 30) {
         if (t == 30) {
            ServerPlayer boss = players.getPlayer(s.boss);
            int bolts = 0;

            for (UUID id : s.targets) {
               ServerPlayer p = players.getPlayer(id);
               if (p != null && p.level() == level && p.isAlive()) {
                  if (bolts < 24) {
                     LightningBolt bolt = (LightningBolt)ar.hombrosafio.compat.P.create(EntityType.LIGHTNING_BOLT, level, EntitySpawnReason.EVENT);
                     if (bolt != null) {
                        bolt.setVisualOnly(true);
                        bolt.setPos(p.getX(), p.getY(), p.getZ());
                        level.addFreshEntity(bolt);
                        bolts++;
                     }
                  } else {
                     level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 20, 0.3, 1.0, 0.3, 0.2);
                  }

                  P.hurtServer(p, level, boss == null ? level.damageSources().lightningBolt() : level.damageSources().mobAttack(boss), 147.0F);
                  p.igniteForSeconds(2.0F);
               }
            }
         }
      } else if (t % 4 == 0) {
         int shown = 0;

         for (UUID id : s.targets) {
            ServerPlayer p = players.getPlayer(id);
            if (p != null && p.level() == level) {
               if (shown++ >= 30) {
                  break;
               }

               level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 3.2, p.getZ(), 6, 0.5, 0.2, 0.5, 0.05);
            }
         }
      }
   }

   public static List<MapacheAttacks.Spot> spots() {
      if (spots == null) {
         ArrayList<MapacheAttacks.Spot> list = new ArrayList();
         Pattern line = Pattern.compile("execute in (\\S+) run tp @s (-?[\\d.]+) (-?[\\d.]+|~) (-?[\\d.]+) (-?[\\d.]+) (-?[\\d.]+)");

         try {
            InputStream in = MapacheAttacks.class.getResourceAsStream("/data/hombrosafio/coliseo/coordenadas.txt");

            try {
               if (in != null) {
                  for (String text : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList()) {
                     Matcher m = line.matcher(text);
                     if (m.find()) {
                        list.add(
                           new MapacheAttacks.Spot(
                              m.group(1),
                              Double.parseDouble(m.group(2)),
                              m.group(3).equals("~") ? Double.NaN : Double.parseDouble(m.group(3)),
                              Double.parseDouble(m.group(4)),
                              Float.parseFloat(m.group(5)),
                              Float.parseFloat(m.group(6))
                           )
                        );
                     }
                  }
               }
            } catch (Throwable var7) {
               if (in != null) {
                  try {
                     in.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (in != null) {
               in.close();
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudieron leer las coordenadas del Mapache", e);
         }

         spots = List.copyOf(list);
      }

      return spots;
   }

   public static void spotsForTest(List<MapacheAttacks.Spot> replacement) {
      spots = replacement == null ? null : List.copyOf(replacement);
   }

   public static void newFight() {
      usedSpots.clear();
   }

   public static boolean teleport(ServerPlayer boss) {
      if (countdowns.containsKey(boss.getUUID())) {
         return false;
      }

      countdowns.put(boss.getUUID(), 0);
      countdownSound(boss, 0);
      return true;
   }

   private static void countdownSound(ServerPlayer boss, int beat) {
      Holder<SoundEvent> call = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ELDER_GUARDIAN_CURSE);
      List<ServerPlayer> all = travelers(boss);
      all.add(boss);

      for (ServerPlayer p : all) {
         boolean near = p.level() == boss.level() && p.distanceTo(boss) < 48.0F;
         Vec3 from = near ? boss.position() : p.position();
         p.connection
            .send(
               new ClientboundSoundPacket(call, SoundSource.HOSTILE, from.x, from.y, from.z, near ? 6.0F : 1.0F, 0.5F + beat * 0.12F, p.getRandom().nextLong())
            );
      }

      P.sendParticles(boss.level(), ParticleTypes.REVERSE_PORTAL, boss.getX(), boss.getY() + 2.0, boss.getZ(), 30 + beat * 25, 2 + beat, 1.5, 2 + beat, 0.1);
   }

   private static void countdownTick(MinecraftServer server, UUID id, int t) {
      ServerPlayer boss = server.getPlayerList().getPlayer(id);
      if (boss != null && boss.isAlive() && MapacheBoss.isBoss(boss)) {
         if (t == 20 || t == 40) {
            countdownSound(boss, t / 20);
         }

         if (t >= 60) {
            countdowns.remove(id);
            jump(boss);
         } else {
            countdowns.put(id, t + 1);
         }
      } else {
         countdowns.remove(id);
      }
   }

   public static boolean jump(ServerPlayer boss) {
      MinecraftServer server = boss.level().getServer();
      List<MapacheAttacks.Spot> all = spots();
      if (usedSpots.size() >= all.size()) {
         usedSpots.clear();
      }

      ArrayList<Integer> options = new ArrayList();

      for (int i = 0; i < all.size(); i++) {
         if (!usedSpots.contains(i)) {
            options.add(i);
         }
      }

      Collections.shuffle(options);
      ServerLevel level = null;
      MapacheAttacks.Spot spot = null;

      for (int i : options) {
         MapacheAttacks.Spot s = (MapacheAttacks.Spot)all.get(i);
         ServerLevel l = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(s.dimension())));
         if (l != null && !EndAccess.blocked(l)) {
            level = l;
            spot = s;
            usedSpots.add(i);
            break;
         }
      }

      if (spot == null) {
         P.sendOverlayMessage(boss, Component.literal("§7No hay lugares cargados para teletransportarse."));
         return false;
      }

      double y = spot.y();
      if (Double.isNaN(y)) {
         level.getChunk(BlockPos.containing(spot.x(), 0.0, spot.z()));
         y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x()), (int)Math.floor(spot.z()));
      }

      List<ServerPlayer> travelers = travelers(boss);
      release(boss, false);
      ServerLevel from = ((net.minecraft.server.level.ServerLevel)boss.level());
      from.playSound(null, boss.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 5.0F, 0.5F);
      from.sendParticles(ParticleTypes.REVERSE_PORTAL, boss.getX(), boss.getY() + 2.0, boss.getZ(), 80, 3.0, 2.0, 3.0, 0.2);
      ArrayList<ServerPlayer> all2 = new ArrayList(travelers);
      all2.add(boss);

      for (ServerPlayer p : all2) {
         p.stopRiding();
         P.teleportTo(p, level, spot.x(), y, spot.z(), Set.of(), spot.yaw(), spot.pitch(), true);
         p.fallDistance = (float)(0.0);
         p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
      }

      level.playSound(null, spot.x(), y, spot.z(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 5.0F, 0.6F);
      level.sendParticles(ParticleTypes.PORTAL, spot.x(), y + 1.0, spot.z(), 80, 2.0, 1.0, 2.0, 0.5);
      return true;
   }

   public static boolean countingDown(ServerPlayer boss) {
      return countdowns.containsKey(boss.getUUID());
   }

   public static boolean grab(ServerPlayer boss) {
      if (grabs.containsKey(boss.getUUID())) {
         return false;
      }

      Vec3 look = boss.getLookAngle().multiply(1.0, 0.0, 1.0);
      if (look.lengthSqr() < 1.0E-4) {
         look = new Vec3(0.0, 0.0, 1.0);
      }

      look = look.normalize();
      ServerPlayer victim = null;
      double best = Double.MAX_VALUE;

      for (ServerPlayer p : fighters(boss, 6.5)) {
         Vec3 to = new Vec3(p.getX() - boss.getX(), 0.0, p.getZ() - boss.getZ());
         double d = to.length();
         if ((!(d > 0.001) || !(to.scale(1.0 / d).dot(look) < 0.45)) && d < best) {
            best = d;
            victim = p;
         }
      }

      if (victim == null) {
         P.sendOverlayMessage(boss, Component.literal("§7No hay nadie adelante para agarrar."));
         return false;
      } else {
         grabs.put(boss.getUUID(), new MapacheAttacks.Grab(victim.getUUID(), boss.getHealth()));
         MapacheBoss.animate(boss, "agarre");
         boss.level().playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 4.0F, 0.6F);
         return true;
      }
   }

   public static Vec3 handHold(ServerPlayer boss) {
      double yaw = Math.toRadians(boss.yBodyRot);
      double scale = boss.getScale();
      Vec3 forward = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
      Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
      return boss.position().add(right.scale(1.15 * scale)).add(forward.scale(0.3 * scale)).add(0.0, 0.3 * scale, 0.0);
   }

   public static boolean grabbing(ServerPlayer boss) {
      return grabs.containsKey(boss.getUUID());
   }

   public static UUID victim(ServerPlayer boss) {
      MapacheAttacks.Grab g = (MapacheAttacks.Grab)grabs.get(boss.getUUID());
      return g == null ? null : g.victim;
   }

   public static void release(ServerPlayer boss, boolean throwAway) {
      MapacheAttacks.Grab g = (MapacheAttacks.Grab)grabs.remove(boss.getUUID());
      if (g != null) {
         MapacheBoss.animate(boss, "agarre", 0);
         ServerPlayer victim = boss.level().getServer().getPlayerList().getPlayer(g.victim);
         if (victim != null && victim.isAlive()) {
            victim.fallDistance = (float)(0.0);
            if (throwAway) {
               Vec3 look = boss.getLookAngle().multiply(1.0, 0.0, 1.0);
               if (look.lengthSqr() < 1.0E-4) {
                  look = new Vec3(0.0, 0.0, 1.0);
               }

               push(victim, look.normalize().scale(1.4).add(0.0, 0.6, 0.0));
            }
         }
      }
   }

   private static void grabTick(MinecraftServer server, UUID bossId, MapacheAttacks.Grab g) {
      ServerPlayer boss = server.getPlayerList().getPlayer(bossId);
      ServerPlayer victim = server.getPlayerList().getPlayer(g.victim);
      if (boss != null && boss.isAlive() && MapacheBoss.isBoss(boss)) {
         if (victim == null || !victim.isAlive() || victim.level() != boss.level() || victim.isSpectator()) {
            grabs.remove(bossId);
         } else if (g.health - boss.getHealth() >= 30.0F) {
            release(boss, false);
            boss.level().playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_HURT, SoundSource.HOSTILE, 4.0F, 0.7F);
         } else {
            int t = ++g.t;
            if (t > 100) {
               release(boss, true);
            } else {
               Vec3 at = handHold(boss);
               victim.teleportTo(at.x, at.y, at.z);
               victim.setDeltaMovement(Vec3.ZERO);
               victim.fallDistance = (float)(0.0);
               if (t % 10 == 0) {
                  ServerLevel level = ((net.minecraft.server.level.ServerLevel)victim.level());
                  P.hurtServer(victim, level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(SQUEEZE), boss, boss), 5.0F);
                  victim.level().playSound(null, victim.blockPosition(), SoundEvents.SKELETON_HURT, SoundSource.HOSTILE, 1.5F, 0.5F);
                  P.sendParticles(victim.level(), ParticleTypes.DAMAGE_INDICATOR, victim.getX(), victim.getY() + 1.0, victim.getZ(), 4, 0.3, 0.4, 0.3, 0.1);
               }
            }
         }
      } else {
         grabs.remove(bossId);
      }
   }

   public static boolean fireball(ServerPlayer boss) {
      if (fireballs.size() >= 4) {
         return false;
      }

      Vec3 look = boss.getLookAngle();
      fireballs.add(new MapacheAttacks.Fireball((ServerLevel)boss.level(), boss.getUUID(), boss.getEyePosition().add(look.scale(1.5 * boss.getScale())), look.scale(1.6)));
      boss.level().playSound(null, boss.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 4.0F, 0.5F);
      boss.level().playSound(null, boss.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.HOSTILE, 4.0F, 0.6F);
      return true;
   }

   static boolean spared(BlockState state) {
      if (state.isAir()) {
         return true;
      }

      Block b = state.getBlock();
      return b != Blocks.BEDROCK
            && b != Blocks.BARRIER
            && b != Blocks.LIGHT
            && b != Blocks.END_PORTAL
            && b != Blocks.END_PORTAL_FRAME
            && b != Blocks.END_GATEWAY
            && b != Blocks.COMMAND_BLOCK
            && b != Blocks.CHAIN_COMMAND_BLOCK
            && b != Blocks.REPEATING_COMMAND_BLOCK
            && b != Blocks.STRUCTURE_BLOCK
            && b != Blocks.STRUCTURE_VOID
            && b != Blocks.JIGSAW
         ? b == SafeManager.SAFE_BLOCK || b == SafeManager.PERSONAL_SAFE_BLOCK || b == Casino.MACHINE || b == MountainPortal.BLOCK
         : true;
   }

   private static boolean fireballTick(MapacheAttacks.Fireball f) {
      ServerLevel level = f.level;
      ServerPlayer boss = level.getServer().getPlayerList().getPlayer(f.boss);
      level.sendParticles(ParticleTypes.FLAME, f.pos.x, f.pos.y, f.pos.z, 8, 0.35, 0.35, 0.35, 0.02);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, f.pos.x, f.pos.y, f.pos.z, 2, 0.3, 0.3, 0.3, 0.01);
      level.sendParticles(ParticleTypes.LAVA, f.pos.x, f.pos.y, f.pos.z, 1, 0.2, 0.2, 0.2, 0.0);

      for (int i = 0; i < 4; i++) {
         f.pos = f.pos.add(f.step.scale(0.25));
         f.flown += 0.4;
         BlockPos bp = BlockPos.containing(f.pos);
         if (!level.isLoaded(bp)) {
            return true;
         }

         BlockState state = level.getBlockState(bp);
         boolean block = !state.getCollisionShape(level, bp).isEmpty();
         boolean player = false;

         for (ServerPlayer p : level.players()) {
            if (!p.getUUID().equals(f.boss) && p.isAlive() && !p.isSpectator() && p.getBoundingBox().inflate(0.4).contains(f.pos)) {
               player = true;
               break;
            }
         }

         if (block || player) {
            explode(level, boss, f.pos);
            return true;
         }

         if (f.flown >= 90.0) {
            explode(level, boss, f.pos);
            return true;
         }
      }

      return false;
   }

   public static void explode(ServerLevel level, ServerPlayer boss, Vec3 at) {
      level.playSound(null, at.x, at.y, at.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 6.0F, 0.6F);
      level.playSound(null, at.x, at.y, at.z, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.5F);
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);

      for (int i = 0; i < 8; i++) {
         double a = i * Math.PI / 4.0;
         level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x + Math.cos(a) * 7.0 * 0.7, at.y, at.z + Math.sin(a) * 7.0 * 0.7, 1, 0.0, 0.0, 0.0, 0.0);
      }

      level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 80, 4.0, 3.0, 4.0, 0.2);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 30, 4.0, 3.0, 4.0, 0.05);

      for (ServerPlayer p : level.players()) {
         if ((boss == null || p != boss) && p.isAlive() && !p.isSpectator()) {
            double d = p.position().add(0.0, 1.0, 0.0).distanceTo(at);
            if (!(d > 11.0)) {
               float damage = (float)(160.0 * (1.0 - d / 11.0 * 0.7));
               P.hurtServer(p, level, boss == null ? level.damageSources().generic() : level.damageSources().mobAttack(boss), damage);
               p.igniteForSeconds(4.0F);
               Vec3 away = p.position().subtract(at);
               if (away.lengthSqr() < 1.0E-4) {
                  away = new Vec3(0.0, 1.0, 0.0);
               }

               push(p, away.normalize().scale(1.4 * (1.0 - d / 11.0) + 0.3).add(0.0, 0.5, 0.0));
            }
         }
      }

      BlockPos center = BlockPos.containing(at);
      int r = (int)Math.ceil(7.0);
      RandomSource random = level.getRandom();
      MutableBlockPos pos = new MutableBlockPos();
      BlockState fire = Blocks.FIRE.defaultBlockState();

      for (int x = -r; x <= r; x++) {
         for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
               double d = Math.sqrt(x * x + y * y + z * z) + random.nextDouble() * 0.8;
               if (!(d > 7.0)) {
                  pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                  if (level.isLoaded(pos)) {
                     BlockState state = level.getBlockState(pos);
                     if (!spared(state)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                     }
                  }
               }
            }
         }
      }

      for (int i = 0; i < 20; i++) {
         pos.set(center.getX() + random.nextInt(2 * r + 1) - r, center.getY() - r, center.getZ() + random.nextInt(2 * r + 1) - r);
         int k = 0;

         while (k < 2 * r + 1) {
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
               level.setBlock(pos, fire, 3);
               break;
            }

            k++;
            pos.move(0, 1, 0);
         }
      }
   }

   public static boolean scratch(ServerPlayer boss) {
      long now = boss.level().getGameTime();
      if (now - (Long)lastScratch.getOrDefault(boss.getUUID(), -100L) >= 6L && now - MapachePowers.lastUse(boss) >= 4L) {
         lastScratch.put(boss.getUUID(), now);
         ServerLevel level = ((net.minecraft.server.level.ServerLevel)boss.level());
         Vec3 look = boss.getLookAngle();
         double r = 3.2 * boss.getScale();
         Vec3 chest = boss.position().add(0.0, boss.getBbHeight() * 0.55, 0.0);
         MapacheBoss.animate(boss, "rasguno");
         level.playSound(null, boss.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.5F, 0.5F);
         level.playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 2.0F, 0.8F);
         Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0));
         if (side.lengthSqr() < 1.0E-4) {
            side = new Vec3(1.0, 0.0, 0.0);
         }

         side = side.normalize();

         for (int i = -1; i <= 1; i++) {
            Vec3 at = chest.add(look.scale(r * 0.6)).add(side.scale(i * r * 0.35));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 4, 0.3, 0.4, 0.3, 0.2);
         }

         int hit = 0;

         for (ServerPlayer p : level.players()) {
            if (p != boss && p.isAlive() && !p.isSpectator()) {
               Vec3 to = p.position().add(0.0, p.getBbHeight() * 0.5, 0.0).subtract(chest);
               if (!(to.length() > r) && !(to.dot(look) < 0.0)) {
                  P.hurtServer(p, level, level.damageSources().mobAttack(boss), 108.0F);
                  if (p.isAlive()) {
                     MapacheBoss.wound(p);
                  }

                  Vec3 away = new Vec3(to.x, 0.0, to.z);
                  if (away.lengthSqr() < 1.0E-4) {
                     away = new Vec3(look.x, 0.0, look.z);
                  }

                  push(p, away.normalize().scale(0.8).add(0.0, 0.35, 0.0));
                  hit++;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static void tick(MinecraftServer server) {
      for (Entry<UUID, Integer> e : List.copyOf(countdowns.entrySet())) {
         countdownTick(server, (UUID)e.getKey(), (Integer)e.getValue());
      }

      for (MapacheAttacks.Fireball f : List.copyOf(fireballs)) {
         if (fireballTick(f)) {
            fireballs.remove(f);
         }
      }

      for (MapacheAttacks.Wave w : List.copyOf(waves)) {
         waveTick(w);
         if (w.t >= 42.0) {
            waves.remove(w);
         }
      }

      for (MapacheAttacks.Spit s : List.copyOf(spits)) {
         spitTick(s);
         if (s.t >= 30) {
            spits.remove(s);
         }
      }

      for (MapacheAttacks.Storm s : List.copyOf(storms)) {
         stormTick(s);
         if (s.t >= 30) {
            storms.remove(s);
         }
      }

      for (Entry<UUID, MapacheAttacks.Grab> e : List.copyOf(grabs.entrySet())) {
         grabTick(server, (UUID)e.getKey(), (MapacheAttacks.Grab)e.getValue());
      }
   }

   public static void stop(UUID boss) {
      countdowns.remove(boss);
      fireballs.removeIf(f -> f.boss.equals(boss));
      waves.removeIf(w -> w.boss.equals(boss));
      spits.removeIf(s -> s.boss.equals(boss));
      storms.removeIf(s -> s.boss.equals(boss));
      grabs.remove(boss);
   }

   public static void clear() {
      countdowns.clear();
      usedSpots.clear();
      lastScratch.clear();
      fireballs.clear();
      waves.clear();
      spits.clear();
      storms.clear();
      grabs.clear();
   }

   public static int activeHazards() {
      return fireballs.size() + waves.size() + spits.size() + storms.size() + grabs.size();
   }

   private static final class Fireball {
      final ServerLevel level;
      final UUID boss;
      Vec3 pos;
      final Vec3 step;
      double flown;

      Fireball(ServerLevel level, UUID boss, Vec3 pos, Vec3 step) {
         this.level = level;
         this.boss = boss;
         this.pos = pos;
         this.step = step;
      }
   }

   private static final class Grab {
      final UUID victim;
      final float health;
      int t;

      Grab(UUID victim, float health) {
         this.victim = victim;
         this.health = health;
      }
   }

   private static final class Spit {
      final ServerLevel level;
      final Vec3 from;
      final Vec3 pos;
      final UUID boss;
      int t;

      Spit(ServerLevel level, Vec3 from, Vec3 pos, UUID boss) {
         this.level = level;
         this.from = from;
         this.pos = pos;
         this.boss = boss;
      }
   }

   public record Spot(String dimension, double x, double y, double z, float yaw, float pitch) {
   }

   private static final class Storm {
      final ServerLevel level;
      final List<UUID> targets;
      final UUID boss;
      int t;

      Storm(ServerLevel level, List<UUID> targets, UUID boss) {
         this.level = level;
         this.targets = targets;
         this.boss = boss;
      }
   }

   private static final class Wave {
      final ServerLevel level;
      final Vec3 center;
      final UUID boss;
      final Set<UUID> hit = new HashSet();
      int t;

      Wave(ServerLevel level, Vec3 center, UUID boss) {
         this.level = level;
         this.center = center;
         this.boss = boss;
      }
   }
}
