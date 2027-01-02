package ar.hombrosafio.config;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.ModeratorAccess;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class SeasonGates {
   private SeasonGates() {
   }

   public static boolean open(Feature feature, Player player) {
      return feature.on() || player instanceof ServerPlayer p && ModeratorAccess.isAdmin(p);
   }

   public static void tellClosed(Player player, Feature feature) {
      if (player instanceof ServerPlayer p) {
         P.sendOverlayMessage(p, Component.literal(feature.title + ": todavía no está disponible.").withStyle(ChatFormatting.RED));
      }
   }
}
