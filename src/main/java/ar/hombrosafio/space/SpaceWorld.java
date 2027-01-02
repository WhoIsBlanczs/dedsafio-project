package ar.hombrosafio.space;

import ar.hombrosafio.gulag.Gulag;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

public final class SpaceWorld {
   public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Spaceflight.id("space"));
   public static final ResourceKey<Level> GLEBA_KEY = ResourceKey.create(Registries.DIMENSION, Spaceflight.id("space_gleba"));
   public static final ResourceKey<Level> THALASSA_KEY = ResourceKey.create(Registries.DIMENSION, Spaceflight.id("space_thalassa"));
   public static final double ENTER_Y = 600.0;
   public static final double ENTRY_Y = 560.0;
   public static final double CEILING = 6000.0;
   public static final int REENTRY_SLOW_FALL = 90;

   public static ResourceKey<Level> key(Planet planet) {
      return switch (planet) {
         case EARTH -> KEY;
         case GLEBA -> GLEBA_KEY;
         case THALASSA -> THALASSA_KEY;
         default -> throw new MatchException(null, null);
      };
   }

   public static boolean is(Level level) {
      return level != null && (level.dimension().equals(KEY) || level.dimension().equals(GLEBA_KEY) || level.dimension().equals(THALASSA_KEY));
   }

   public static ServerLevel level(MinecraftServer server, Planet planet) {
      return server.getLevel(key(planet));
   }

   public static Planet planet(Level level) {
      return level.dimension().equals(GLEBA_KEY) ? Planet.GLEBA : (level.dimension().equals(THALASSA_KEY) ? Planet.THALASSA : Planet.EARTH);
   }

   public static boolean planetLevel(Level level) {
      for (Planet planet : Planet.values()) {
         if (level.dimension().equals(planet.key())) {
            return true;
         }
      }

      return false;
   }

   public static boolean zeroGravity(Entity entity) {
      return is(entity.level()) && !(entity instanceof Spaceship);
   }

   public static boolean vacuum(LivingEntity who) {
      if (!is(who.level()) || who.getRootVehicle() instanceof Spaceship) {
         return false;
      } else if (who instanceof CubeDrone || who instanceof CubeReactor) {
         return false;
      } else {
         return who instanceof Player p ? !p.getAbilities().invulnerable : who instanceof Mob;
      }
   }

   public static void register() {
      ServerTickEvents.END_SERVER_TICK.register(SpaceWorld::tick);
   }

   private static void tick(MinecraftServer server) {
      for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
         if (player.isAlive() && !player.isSpectator() && !player.isPassenger()) {
            if (is(player.level())) {
               player.resetFallDistance();
               if (player.getY() < 560.0 && !Gulag.managed(player)) {
                  toPlanet(player);
               }
            } else if (player.getY() >= 600.0 && planetLevel(player.level())) {
               toSpace(player);
            }
         }
      }
   }

   public static void toSpace(ServerPlayer player) {
      ServerLevel space = level(player.level().getServer(), Planet.of(player.level()));
      if (space != null) {
         ar.hombrosafio.compat.P.teleport(player, 
            new DimensionTransition(
               space,
               new Vec3(player.getX(), player.getY(), player.getZ()),
               player.getDeltaMovement(),
               player.getYRot(),
               player.getXRot(),
               DimensionTransition.DO_NOTHING
            )
         );
      }
   }

   public static void toPlanet(ServerPlayer player) {
      Planet planet = planet(player.level());
      ServerLevel target = player.level().getServer().getLevel(planet.key());
      if (target != null) {
         WorldBorder border = target.getWorldBorder();
         double x = Math.clamp(player.getX(), border.getMinX() + 16.0, border.getMaxX() - 16.0);
         double z = Math.clamp(player.getZ(), border.getMinZ() + 16.0, border.getMaxZ() - 16.0);
         if (ar.hombrosafio.compat.P.teleport(player, 
            new DimensionTransition(
               target, new Vec3(x, player.getY(), z), player.getDeltaMovement(), player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING
            )
         ) instanceof ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1800, 0, false, false, true));
         }
      }
   }

   private SpaceWorld() {
   }
}
