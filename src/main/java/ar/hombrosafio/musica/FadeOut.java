package ar.hombrosafio.musica;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FadeOut {
   public static final int DEFAULT_SECONDS = 60;
   private static boolean active;
   private static long started;
   private static int duration;

   private FadeOut() {
   }

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(FadePayload.TYPE, FadePayload.CODEC);
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("oscuridad")
                           .requires(ar.hombrosafio.compat.P.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                        .executes(c -> start((CommandSourceStack)c.getSource(), 60)))
                     .then(
                        Commands.argument("segundos", IntegerArgumentType.integer(1, 3600))
                           .executes(c -> start((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "segundos")))
                     ))
                  .then(Commands.literal("cancelar").executes(c -> cancel((CommandSourceStack)c.getSource())))
            )
         );
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         if (active) {
            sync(server, handler.player);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> active = false);
   }

   public static boolean active() {
      return active;
   }

   public static int start(CommandSourceStack source, int seconds) {
      MinecraftServer server = source.getServer();
      active = true;
      started = server.getTickCount();
      duration = seconds * 20;
      server.getPlayerList().getPlayers().forEach(p -> sync(server, p));
      source.sendSuccess(() -> Component.literal("Oscureciendo en " + seconds + " s. Queda así hasta /oscuridad cancelar."), true);
      return 1;
   }

   public static int cancel(CommandSourceStack source) {
      if (!active) {
         source.sendFailure(Component.literal("No hay una oscuridad activa."));
         return 0;
      } else {
         active = false;
         MinecraftServer server = source.getServer();
         server.getPlayerList().getPlayers().forEach(p -> sync(server, p));
         source.sendSuccess(() -> Component.literal("Oscuridad cancelada."), true);
         return 1;
      }
   }

   private static void sync(MinecraftServer server, ServerPlayer p) {
      if (ServerPlayNetworking.canSend(p, FadePayload.TYPE)) {
         int elapsed = (int)Math.min(2147483647L, server.getTickCount() - started);
         ServerPlayNetworking.send(p, new FadePayload(active, duration, active ? elapsed : 0));
      }
   }
}
