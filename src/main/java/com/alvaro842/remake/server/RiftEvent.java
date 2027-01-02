package com.alvaro842.remake.server;

import ar.hombrosafio.ModeratorAccess;
import com.alvaro842.remake.RiftTimeline;
import com.alvaro842.remake.network.RiftStylePayload;
import com.alvaro842.remake.network.RiftSyncPayload;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class RiftEvent {
   private static RiftSyncPayload state = RiftSyncPayload.NONE;
   private static boolean orange;

   public static boolean orange() {
      return orange;
   }

   private RiftEvent() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("cielo")
                     .requires(ModeratorAccess::admin))
                  .then(Commands.literal("naranja").executes(ctx -> {
                     startOrange(((CommandSourceStack)ctx.getSource()).getServer());
                     ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Cielo naranja activado, sin grieta."), false);
                     return 1;
                  })))
               .then(Commands.literal("rojo").executes(ctx -> start((CommandSourceStack)ctx.getSource(), true))))
            .then(Commands.literal("normal").executes(ctx -> stop((CommandSourceStack)ctx.getSource())))
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dedsafio")
                     .requires(ar.hombrosafio.compat.P.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                  .then(Commands.literal("start").executes(ctx -> start((CommandSourceStack)ctx.getSource(), false))))
               .then(Commands.literal("reset").executes(ctx -> start((CommandSourceStack)ctx.getSource(), true))))
            .then(Commands.literal("stop").executes(ctx -> stop((CommandSourceStack)ctx.getSource())))
      );
   }

   public static void syncTo(ServerPlayer player) {
      if (ServerPlayNetworking.canSend(player, RiftStylePayload.TYPE)) {
         ServerPlayNetworking.send(player, new RiftStylePayload(orange));
      }

      if (ServerPlayNetworking.canSend(player, RiftSyncPayload.TYPE)) {
         ServerPlayNetworking.send(player, state);
      }
   }

   public static void clear() {
      state = RiftSyncPayload.NONE;
      orange = false;
   }

   public static RiftSyncPayload snapshot() {
      return state;
   }

   public static boolean start(MinecraftServer server, boolean restart) {
      ServerLevel overworld = server.overworld();
      long now = overworld.getGameTime();
      if (!restart && !orange && RiftTimeline.isRunning(now, state.startTick(), state.stopTick())) {
         return false;
      }

      orange = false;
      state = new RiftSyncPayload(now, -1L, overworld.getRandom().nextInt());
      server.getPlayerList().getPlayers().forEach(RiftEvent::syncTo);
      return true;
   }

   public static boolean startOrange(MinecraftServer server) {
      orange = true;
      state = new RiftSyncPayload(server.overworld().getGameTime(), -1L, server.overworld().getRandom().nextInt());
      server.getPlayerList().getPlayers().forEach(RiftEvent::syncTo);
      return true;
   }

   public static boolean stop(MinecraftServer server) {
      long now = server.overworld().getGameTime();
      if (!RiftTimeline.isRunning(now, state.startTick(), state.stopTick())) {
         return false;
      }

      state = new RiftSyncPayload(state.startTick(), now, state.seed());
      server.getPlayerList().getPlayers().forEach(RiftEvent::syncTo);
      return true;
   }

   private static int start(CommandSourceStack source, boolean restart) {
      if (!start(source.getServer(), restart)) {
         return 0;
      }

      source.sendSuccess(() -> Component.literal("Momento Revil activo hasta /dedsafio stop."), false);
      return 1;
   }

   private static int stop(CommandSourceStack source) {
      if (!stop(source.getServer())) {
         return 0;
      }

      source.sendSuccess(() -> Component.literal("El cielo personalizado se está cerrando."), false);
      return 1;
   }
}
