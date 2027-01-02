package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.coliseo.MapacheBoss;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.gulag.Gulag;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class SpawnProtection {
   public static final int DEFAULT_SPAWN_RADIUS = 32;

   private SpawnProtection() {
   }

   public static boolean isOp(Player player) {
      if (player instanceof ServerPlayer sp && !AuthManager.getInstance().isAuthenticated(sp)) {
         return false;
      } else {
         if (P.permissions(player).hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return true;
         }

         MinecraftServer srv = player.level().getServer();
         return srv != null && P.isOp(srv.getPlayerList(), P.nameAndId(player));
      }
   }

   public static boolean canBuildAtSpawn(Player player) {
      return player instanceof ServerPlayer sp && AuthManager.getInstance().isAuthenticated(sp) && (isOp(player) || ModeratorAccess.moderator(sp));
   }

   public static boolean isSpawnArea(Level level, BlockPos pos) {
      if (!Feature.PROTECCION_SPAWN.on()) {
         return false;
      }

      if (level != null && level.dimension().equals(Level.OVERWORLD)) {
         MinecraftServer srv = level.getServer();
         int radius = 32;
         if (srv instanceof DedicatedServer ds) {
            int r = P.spawnProtectionRadius(ds);
            if (r > 0) {
               radius = r;
            }
         }

         BlockPos spawn = P.getRespawnData(level).pos();
         int dx = Math.abs(pos.getX() - spawn.getX());
         int dz = Math.abs(pos.getZ() - spawn.getZ());
         return Math.max(dx, dz) <= radius;
      } else {
         return false;
      }
   }

   public static boolean isPvpAllowed(Level level) {
      return level instanceof ServerLevel sl ? P.isPvpAllowed(sl) : true;
   }

   public static boolean isSpawnStorage(BlockState state) {
      return state.is(Blocks.ENDER_CHEST)
         || state.getBlock() instanceof PersonalSafeBlock
         || state.getBlock() instanceof SafeBlock
         || state.getBlock() instanceof DisasterBombBlock;
   }

   public static void register() {
      ServerLivingEntityEvents.ALLOW_DAMAGE
         .register(
            (AllowDamage)(entity, damage, amount) -> {
               if (entity instanceof ServerPlayer victim) {
                  Entity attacker = damage.getEntity();
                  Entity direct = damage.getDirectEntity();
                  boolean isPvp = attacker instanceof ServerPlayer || direct instanceof ServerPlayer;
                  if (isPvp) {
                     if (MapacheBoss.fightAllowed(victim, attacker != null ? attacker : direct)) {
                        return true;
                     }

                     if (attacker instanceof ServerPlayer ap && Gulag.pillarInteractive(victim) && Gulag.pillarInteractive(ap)) {
                        return true;
                     }

                     if (attacker instanceof ServerPlayer ap && Gulag.deathmatchInteractive(victim) && Gulag.deathmatchInteractive(ap)) {
                        return true;
                     }

                     if (!isPvpAllowed(victim.level())) {
                        return false;
                     }

                     if (isSpawnArea(victim.level(), victim.blockPosition())
                        || attacker != null && isSpawnArea(attacker.level(), attacker.blockPosition())
                        || direct != null && isSpawnArea(direct.level(), direct.blockPosition())) {
                        return false;
                     }
                  }
               }

               return true;
            }
         );
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hitResult) -> {
         if (!level.isClientSide() && entity instanceof ServerPlayer victim && player instanceof ServerPlayer attacker) {
            InteractionResult travel = ModerationTravel.handleAttack(attacker, victim);
            if (travel != InteractionResult.PASS) {
               return travel;
            }

            if (Gulag.pillarInteractive(victim) && Gulag.pillarInteractive(attacker)) {
               return InteractionResult.PASS;
            }

            if (Gulag.deathmatchInteractive(victim) && Gulag.deathmatchInteractive(attacker)) {
               return InteractionResult.PASS;
            }

            if (MapacheBoss.fightAllowed(victim, attacker)) {
               return InteractionResult.PASS;
            }

            if (!isPvpAllowed(level)) {
               notify(attacker, "§c[PvP] El combate entre jugadores está desactivado en el servidor.");
               return InteractionResult.FAIL;
            }

            if (isSpawnArea(level, victim.blockPosition()) || isSpawnArea(level, attacker.blockPosition())) {
               notify(attacker, "§c[Spawn] El PvP está desactivado en la zona de spawn.");
               return InteractionResult.FAIL;
            }
         }

         return InteractionResult.PASS;
      });
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, blockEntity) -> {
         if (!level.isClientSide() && !canBuildAtSpawn(player) && isSpawnArea(level, pos)) {
            notify(player, "§c[Spawn] Esta zona está protegida contra construcción y destrucción.");
            return false;
         } else {
            return true;
         }
      });
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, level, hand, hitResult) -> {
               if (!level.isClientSide() && !canBuildAtSpawn(player) && isSpawnArea(level, hitResult.getBlockPos())) {
                  BlockState state = level.getBlockState(hitResult.getBlockPos());
                  if (isSpawnStorage(state)) {
                     if (player instanceof ServerPlayer sp && !sp.isSpectator() && AuthManager.getInstance().isAuthenticated(sp)) {
                        InteractionResult result = state.useWithoutItem(level, player, hitResult);
                        return (InteractionResult)(result.consumesAction() ? result : InteractionResult.FAIL);
                     } else {
                        return InteractionResult.FAIL;
                     }
                  } else if (level.getBlockState(hitResult.getBlockPos()).getBlock() instanceof TallPedestalBlock
                     && player instanceof ServerPlayer sp
                     && AuthManager.getInstance().isAuthenticated(sp)) {
                     return InteractionResult.PASS;
                  } else {
                     if (level.getBlockState(hitResult.getBlockPos()).getBlock() instanceof SlotMachineBlock) {
                        return InteractionResult.PASS;
                     }

                     notify(player, "§c[Spawn] Esta zona está protegida.");
                     return InteractionResult.FAIL;
                  }
               } else {
                  return InteractionResult.PASS;
               }
            }
         );
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof Enemy && isSpawnArea(level, entity.blockPosition())) {
            entity.discard();
         }
      });
   }

   private static void notify(Player player, String message) {
      if (player instanceof ServerPlayer sp) {
         sp.sendSystemMessage(Component.literal(message), true);
      }
   }
}
