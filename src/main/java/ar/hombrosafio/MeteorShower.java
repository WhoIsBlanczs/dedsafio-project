package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.dungeon.Dungeons;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.space.SpaceWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class MeteorShower {
   public static final int MAX_ACTIVE_METEORS = 32;
   public static final int MIN_COOLDOWN_TICKS = 35;
   public static final int MAX_COOLDOWN_TICKS = 75;
   public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "revil_meteor")
   );
   public static EntityType<MeteorEntity> TYPE;
   private static final Map<UUID, Integer> COOLDOWNS = new HashMap();

   private MeteorShower() {
   }

   public static void register() {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "meteor"));
      TYPE = (EntityType<MeteorEntity>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         ar.hombrosafio.compat.P.build(Builder.<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC).sized(2.4F, 2.4F).clientTrackingRange(16).updateInterval(2).fireImmune(), key)
      );
      ServerTickEvents.END_SERVER_TICK.register(MeteorShower::tick);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> COOLDOWNS.clear());
   }

   static void tick(MinecraftServer server) {
      if (!RouletteRevilMoments.isActive(RouletteRevilMoment.METEOR_SHOWER)) {
         COOLDOWNS.clear();
      } else {
         Map<ServerLevel, List<MeteorEntity>> activeByLevel = new IdentityHashMap();

         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (eligible(player)) {
               ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
               if (!level.dimensionType().hasCeiling() && !Gulag.inMap(level) && !SpaceWorld.is(level)) {
                  UUID id = player.getUUID();
                  int remaining = (Integer)COOLDOWNS.getOrDefault(id, level.getRandom().nextIntBetweenInclusive(35, 75)) - 1;
                  if (remaining <= 0) {
                     List<MeteorEntity> active = (List<MeteorEntity>)activeByLevel.computeIfAbsent(
                        level, l -> new ArrayList(l.getEntities(TYPE, Entity::isAlive))
                     );
                     if (active.size() < 32) {
                        if (nearbyInFlightCount(active, player) >= 2) {
                           COOLDOWNS.put(id, level.getRandom().nextIntBetweenInclusive(15, 30));
                           continue;
                        }

                        MeteorEntity spawned = spawnNear(player);
                        if (spawned != null) {
                           active.add(spawned);
                        }
                     }

                     remaining = level.getRandom().nextIntBetweenInclusive(35, 75);
                  }

                  COOLDOWNS.put(id, remaining);
               }
            }
         }
      }
   }

   private static int nearbyInFlightCount(List<MeteorEntity> active, ServerPlayer player) {
      int count = 0;
      double px = player.getX();
      double pz = player.getZ();

      for (MeteorEntity meteor : active) {
         if (meteor.impactAge() < 0) {
            Vec3 t = meteor.target();
            double dx = t.x - px;
            double dz = t.z - pz;
            if (dx * dx + dz * dz <= 484.0) {
               count++;
            }
         }
      }

      return count;
   }

   private static boolean eligible(ServerPlayer player) {
      return player.isAlive()
         && !player.isSpectator()
         && !player.isCreative()
         && !player.hasDisconnected()
         && AuthManager.getInstance().isAuthenticated(player)
         && !RefugeEvent.isInside(player);
   }

   public static MeteorEntity spawnNear(ServerPlayer player) {
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
      RandomSource random = level.getRandom();

      for (int attempt = 0; attempt < 8; attempt++) {
         double angle = random.nextDouble() * Math.PI * 2.0;
         double r = random.nextDouble();
         double distance = 4.0 + r * r * 18.0;
         int tx = Mth.floor(player.getX() + Math.cos(angle) * distance);
         int tz = Mth.floor(player.getZ() + Math.sin(angle) * distance);
         BlockPos column = new BlockPos(tx, player.blockPosition().getY(), tz);
         if (level.hasChunkAt(column) && level.getWorldBorder().isWithinBounds(column)) {
            int targetY = Math.clamp(level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, tx, tz), P.getMinY(level) + 1, P.getMaxY(level) - 2);
            BlockPos targetPos = new BlockPos(tx, targetY, tz);
            if (!SpawnProtection.isSpawnArea(level, targetPos) && !Dungeons.building(level, targetPos)) {
               double stormAngle = 0.65 + (random.nextDouble() - 0.5) * 0.56;
               double lead = 45.0 + random.nextDouble() * 30.0;
               double startY = targetY + 95.0 + random.nextDouble() * 30.0;
               Vec3 target = new Vec3(tx + 0.5, targetY, tz + 0.5);
               Vec3 start = new Vec3(tx + 0.5 - Math.cos(stormAngle) * lead, startY, tz + 0.5 - Math.sin(stormAngle) * lead);
               int flightTicks = random.nextIntBetweenInclusive(45, 65);
               float size = 1.0F + random.nextFloat() * 0.85F;
               float seed = random.nextFloat() * 1000.0F;
               MeteorEntity meteor = new MeteorEntity(level, start, target, flightTicks, size, seed);
               if (level.addFreshEntity(meteor)) {
                  level.playSound(
                     null, target.x, target.y, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.9F, 0.55F + random.nextFloat() * 0.15F
                  );
                  return meteor;
               }
            }
         }
      }

      return null;
   }

   public static void clear(MinecraftServer server) {
      COOLDOWNS.clear();
      if (server != null) {
         for (ServerLevel level : server.getAllLevels()) {
            for (MeteorEntity meteor : List.copyOf(level.getEntities(TYPE, e -> true))) {
               meteor.discard();
            }
         }
      }
   }
}
