package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.RespawnData;
import ar.hombrosafio.config.Feature;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

public final class EndAccess {
   public static boolean closed() {
      return !Feature.END.on();
   }

   private EndAccess() {
   }

   public static boolean blocked(Level level) {
      return closed() && Level.END.equals(level.dimension());
   }

   public static CompoundTag redirectSavedPlayer(CompoundTag original) {
      if (closed() && original.getString("Dimension").equals(Level.END.location().toString())) {
         CompoundTag redirected = original.copy();
         redirected.putString("Dimension", Level.OVERWORLD.location().toString());
         redirected.remove("Pos");
         redirected.remove("Rotation");
         return redirected;
      } else {
         return original;
      }
   }

   public static DimensionTransition exit(ServerPlayer player) {
      ServerLevel overworld = player.level().getServer().overworld();
      RespawnData spawn = P.getRespawnData(overworld);
      BlockPos safe = player.adjustSpawnLocation(overworld, spawn.pos());
      return new DimensionTransition(overworld, Vec3.atBottomCenterOf(safe), Vec3.ZERO, spawn.yaw(), spawn.pitch(), DimensionTransition.DO_NOTHING);
   }

   public static void evacuate(ServerPlayer player) {
      if (blocked(player.level()) && !player.isRemoved()) {
         player.setCamera(null);
         player.stopRiding();
         if (ar.hombrosafio.compat.P.teleport(player, exit(player)) != null) {
            player.fallDistance = (float)(0.0);
         }
      }
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> {
         RespawnData spawn = P.getRespawnData(server.overworld());
         if (closed() && Level.END.equals(spawn.dimension())) {
            P.setRespawnData(server, RespawnData.of(Level.OVERWORLD, spawn.pos(), spawn.yaw(), spawn.pitch()));
         }
      });
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> evacuate(handler.player));
      ServerTickEvents.END_SERVER_TICK.register(EndAccess::evacuatePlayers);
   }

   private static void evacuatePlayers(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         evacuate(player);
      }
   }
}
