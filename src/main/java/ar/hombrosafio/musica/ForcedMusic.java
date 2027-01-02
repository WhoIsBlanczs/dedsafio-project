package ar.hombrosafio.musica;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ForcedMusic {
   public static final Map<String, String> SONGS = Map.of("clark", "hombrosafio:music.clark", "sweden", "hombrosafio:music.sweden");

   private ForcedMusic() {
   }

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(ForcedMusicPayload.TYPE, ForcedMusicPayload.CODEC);
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registries, selection) -> {
               LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("musica")
                     .requires(ar.hombrosafio.compat.P.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                  .then(Commands.literal("parar").executes(c -> stop((CommandSourceStack)c.getSource())));

               for (String song : SONGS.keySet()) {
                  root.then(Commands.literal(song).executes(c -> play((CommandSourceStack)c.getSource(), song)));
               }

               dispatcher.register(root);
            }
         );
   }

   public static int play(CommandSourceStack source, String song) {
      int sent = send(source.getServer(), (String)SONGS.get(song));
      source.sendSuccess(() -> Component.literal("Sonando «" + song + "» para " + sent + " jugadores."), true);
      return 1;
   }

   public static int stop(CommandSourceStack source) {
      send(source.getServer(), "");
      source.sendSuccess(() -> Component.literal("Música detenida."), true);
      return 1;
   }

   private static int send(MinecraftServer server, String sound) {
      int sent = 0;

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (ServerPlayNetworking.canSend(p, ForcedMusicPayload.TYPE)) {
            ServerPlayNetworking.send(p, new ForcedMusicPayload(sound));
            sent++;
         }
      }

      return sent;
   }
}
