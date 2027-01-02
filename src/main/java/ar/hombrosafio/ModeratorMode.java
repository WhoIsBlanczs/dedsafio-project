package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.gulag.Gulag;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.GameType;

public final class ModeratorMode {
   private static final String PREFIX = "hs_mod_mode_previous_";

   private ModeratorMode() {
   }

   public static void register() {
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> stop(handler.player, true, "reconexion"));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> stop(handler.player, true, "desconexion"));
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (active(p)) {
               if (!ModeratorAccess.allowed(p) || !p.isAlive() || Hombrosafio.instance().getPlayerState(p).eliminated || Gulag.managed(p)) {
                  stop(p, !Gulag.managed(p), "estado o permisos modificados");
               } else if (p.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) {
                  stop(p, false, "cambio de modo de juego");
               }
            }
         }
      });
   }

   public static boolean active(ServerPlayer p) {
      return P.entityTags(p).stream().anyMatch(tag -> tag.startsWith("hs_mod_mode_previous_"));
   }

   public static void set(ServerPlayer p, boolean enabled) {
      if (!ModeratorAccess.allowed(p)) {
         throw new IllegalStateException("Necesitás rango moderador u OP y una sesión iniciada.");
      }

      if (!enabled) {
         stop(p, true, "comando");
         p.sendSystemMessage(Component.literal("Modo moderador desactivado."));
      } else if (active(p)) {
         p.sendSystemMessage(Component.literal("El modo moderador ya está activo."));
      } else if (p.isAlive() && !Hombrosafio.instance().getPlayerState(p).eliminated && !Gulag.managed(p) && !Gulag.inMap(p.level())) {
         p.closeContainer();
         p.addTag("hs_mod_mode_previous_" + p.gameMode.getGameModeForPlayer().getName());
         p.setGameMode(GameType.SURVIVAL);
         Abilities abilities = p.getAbilities();
         abilities.instabuild = false;
         abilities.mayBuild = true;
         abilities.invulnerable = true;
         abilities.mayfly = true;
         abilities.flying = true;
         p.fallDistance = (float)(0.0);
         p.onUpdateAbilities();
         ModerationAudit.action(p.createCommandSourceStack(), "modo moderador activado");
         p.sendSystemMessage(Component.literal("Modo moderador activado: vuelo e invulnerabilidad, sin inventario creativo."));
      } else {
         throw new IllegalStateException("No podés activar este modo estando eliminado o dentro del gulag.");
      }
   }

   static void stop(ServerPlayer p, boolean restore, String reason) {
      String marker = (String)P.entityTags(p).stream().filter(tag -> tag.startsWith("hs_mod_mode_previous_")).findFirst().orElse(null);
      if (marker != null) {
         GameType previous = GameType.byName(marker.substring("hs_mod_mode_previous_".length()));
         P.entityTags(p).removeIf(tag -> tag.startsWith("hs_mod_mode_previous_"));
         if (restore && (p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL || p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE)) {
            p.setGameMode(previous);
         }

         p.gameMode.getGameModeForPlayer().updatePlayerAbilities(p.getAbilities());
         p.fallDistance = (float)(0.0);
         p.onUpdateAbilities();
         ModerationAudit.action(p.createCommandSourceStack(), "modo moderador desactivado: " + reason);
      }
   }
}
