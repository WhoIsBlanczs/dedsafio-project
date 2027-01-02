package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.dungeon.Dungeons;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.space.SpaceWorld;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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

public final class TornadoEvent {
   public static final int MAX_TORNADOES_PER_LEVEL = 3;
   public static final double MIN_TORNADO_SPACING = 90.0;
   public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "revil_tornado")
   );
   public static EntityType<TornadoEntity> TYPE;

   private TornadoEvent() {
   }

   public static void register() {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombrosafio", "tornado"));
      TYPE = (EntityType<TornadoEntity>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         ar.hombrosafio.compat.P.build(Builder.<TornadoEntity>of(TornadoEntity::new, MobCategory.MISC).sized(6.0F, 12.0F).clientTrackingRange(20).updateInterval(3).fireImmune(), key)
      );
      ServerTickEvents.END_SERVER_TICK.register(TornadoEvent::tick);
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registry, selection) -> {
         dispatcher.register(tornadoCommand());
         dispatcher.register((LiteralArgumentBuilder)HombrosafioCommandAccess.root().then(HombrosafioCommandAccess.admin().then(tornadoCommand())));
      });
   }

   private static LiteralArgumentBuilder<CommandSourceStack> tornadoCommand() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "tornado"
                        )
                        .requires(ModeratorAccess::admin))
                     .executes(c -> summonDefault((CommandSourceStack)c.getSource())))
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("pos", Vec3Argument.vec3())
                           .executes(c -> summonAtPos((CommandSourceStack)c.getSource(), Vec3Argument.getVec3(c, "pos"), 1.1F)))
                        .then(
                           Commands.argument("escala", FloatArgumentType.floatArg(0.6F, 2.0F))
                              .executes(
                                 c -> summonAtPos((CommandSourceStack)c.getSource(), Vec3Argument.getVec3(c, "pos"), FloatArgumentType.getFloat(c, "escala"))
                              )
                        )
                  ))
               .then(
                  Commands.literal("cerca")
                     .then(
                        Commands.argument("jugador", EntityArgument.player())
                           .executes(c -> summonNearPlayer((CommandSourceStack)c.getSource(), EntityArgument.getPlayer(c, "jugador")))
                     )
               ))
            .then(Commands.literal("quitar").executes(c -> clearCommand((CommandSourceStack)c.getSource()))))
         .then(Commands.literal("limpiar").executes(c -> clearCommand((CommandSourceStack)c.getSource())));
   }

   private static int summonDefault(CommandSourceStack source) {
      ServerLevel level = source.getLevel();
      if (source.getEntity() instanceof ServerPlayer player) {
         Vec3 pos = aheadOnSurface(level, player.position(), player.getLookAngle(), player.getYRot(), 18.0);
         return spawnWithFeedback(source, level, pos, 1.1F, "frente a vos");
      } else {
         return spawnWithFeedback(source, level, source.getPosition(), 1.1F, "en la posición indicada");
      }
   }

   private static int summonAtPos(CommandSourceStack source, Vec3 pos, float scale) {
      String label = String.format(Locale.ROOT, "en (%.1f, %.1f, %.1f)", new Object[]{pos.x, pos.y, pos.z});
      return spawnWithFeedback(source, source.getLevel(), pos, scale, label);
   }

   private static int summonNearPlayer(CommandSourceStack source, ServerPlayer target) {
      TornadoEntity spawned = spawnNear(target);
      if (spawned != null) {
         spawned.markManual();
         source.sendSuccess(() -> Component.literal("Tornado gigante invocado cerca de " + target.getName().getString() + "."), true);
         return 1;
      } else {
         Vec3 fallback = aheadOnSurface((ServerLevel)target.level(), target.position(), target.getLookAngle(), target.getYRot(), 20.0);
         return spawnWithFeedback(source, (ServerLevel)target.level(), fallback, 1.1F, "cerca de " + target.getName().getString());
      }
   }

   private static int clearCommand(CommandSourceStack source) {
      int removed = clearCount(source.getServer());
      if (removed == 0) {
         source.sendSuccess(() -> Component.literal("No había tornados activos."), false);
      } else {
         source.sendSuccess(() -> Component.literal("Se eliminaron " + removed + (removed == 1 ? " tornado activo." : " tornados activos.")), true);
      }

      return 1;
   }

   private static int spawnWithFeedback(CommandSourceStack source, ServerLevel level, Vec3 pos, float scale, String label) {
      TornadoEntity spawned = spawnAt(level, pos, scale, true);
      if (spawned == null) {
         source.sendFailure(Component.literal("No se pudo invocar el tornado en esa posición (chunk sin cargar o fuera del borde del mundo)."));
         return 0;
      } else {
         String scaleText = String.format(Locale.ROOT, "%.2f", new Object[]{spawned.tornadoScale()});
         source.sendSuccess(() -> Component.literal("Tornado gigante invocado " + label + " (escala " + scaleText + ")."), true);
         return 1;
      }
   }

   private static Vec3 aheadOnSurface(ServerLevel level, Vec3 origin, Vec3 look, float yRot, double dist) {
      double horizLen = Math.hypot(look.x, look.z);
      double dirX = horizLen > 1.0E-4 ? look.x / horizLen : -Math.sin(Math.toRadians(yRot));
      double dirZ = horizLen > 1.0E-4 ? look.z / horizLen : Math.cos(Math.toRadians(yRot));
      int tx = Mth.floor(origin.x + dirX * dist);
      int tz = Mth.floor(origin.z + dirZ * dist);
      int y = groundY(level, tx, tz);
      return new Vec3(tx + 0.5, y, tz + 0.5);
   }

   private static int groundY(ServerLevel level, int x, int z) {
      return Math.clamp(level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), P.getMinY(level) + 1, P.getMaxY(level) - 2);
   }

   static void tick(MinecraftServer server) {
      if (RouletteRevilMoments.isActive(RouletteRevilMoment.GIANT_TORNADO)) {
         if (server.getTickCount() % 40 == 0) {
            Map<ServerLevel, List<TornadoEntity>> activeByLevel = new IdentityHashMap();

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
               if (eligible(player)) {
                  ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
                  if (!level.dimensionType().hasCeiling() && !Gulag.inMap(level) && !SpaceWorld.is(level)) {
                     List<TornadoEntity> active = (List<TornadoEntity>)activeByLevel.computeIfAbsent(
                        level, l -> new ArrayList(l.getEntities(TYPE, Entity::isAlive))
                     );
                     if (active.size() < 3) {
                        boolean alreadyNear = active.stream().anyMatch(t -> t.distanceToSqr(player) <= 8100.0);
                        if (!alreadyNear) {
                           TornadoEntity spawned = spawnNear(player);
                           if (spawned != null) {
                              active.add(spawned);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   static boolean eligible(ServerPlayer player) {
      return player.isAlive()
         && !player.isSpectator()
         && !player.isCreative()
         && !player.hasDisconnected()
         && AuthManager.getInstance().isAuthenticated(player)
         && !RefugeEvent.isInside(player);
   }

   public static TornadoEntity spawnAt(ServerLevel level, Vec3 pos, float scale, boolean manual) {
      BlockPos blockPos = BlockPos.containing(pos);
      if (level.hasChunkAt(blockPos) && level.getWorldBorder().isWithinBounds(blockPos)) {
         float seed = level.getRandom().nextFloat() * 1000.0F;
         TornadoEntity tornado = new TornadoEntity(level, pos, scale, seed);
         if (manual) {
            tornado.markManual();
         }

         if (!level.addFreshEntity(tornado)) {
            return null;
         }

         level.playSound(null, pos.x, pos.y + 10.0, pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.8F, 0.55F);
         return tornado;
      } else {
         return null;
      }
   }

   public static TornadoEntity spawnNear(ServerPlayer player) {
      ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
      RandomSource random = level.getRandom();

      for (int attempt = 0; attempt < 10; attempt++) {
         double angle = random.nextDouble() * Math.PI * 2.0;
         double distance = 26.0 + random.nextDouble() * 16.0;
         int tx = Mth.floor(player.getX() + Math.cos(angle) * distance);
         int tz = Mth.floor(player.getZ() + Math.sin(angle) * distance);
         BlockPos col = new BlockPos(tx, player.blockPosition().getY(), tz);
         if (level.hasChunkAt(col) && level.getWorldBorder().isWithinBounds(col)) {
            int y = groundY(level, tx, tz);
            BlockPos targetPos = new BlockPos(tx, y, tz);
            if (!SpawnProtection.isSpawnArea(level, targetPos) && !Dungeons.building(level, targetPos)) {
               float scale = 0.95F + random.nextFloat() * 0.35F;
               TornadoEntity tornado = spawnAt(level, new Vec3(tx + 0.5, y, tz + 0.5), scale, false);
               if (tornado != null) {
                  return tornado;
               }
            }
         }
      }

      return null;
   }

   public static int clearCount(MinecraftServer server) {
      if (server == null) {
         return 0;
      }

      int removed = 0;

      for (ServerLevel level : server.getAllLevels()) {
         for (TornadoEntity tornado : List.copyOf(level.getEntities(TYPE, e -> true))) {
            tornado.discard();
            removed++;
         }
      }

      return removed;
   }

   public static void clear(MinecraftServer server) {
      clearCount(server);
   }
}
