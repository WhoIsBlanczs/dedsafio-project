package ar.hombrosafio;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class RoulettePreview {
   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(RoulettePreviewPayload.TYPE, RoulettePreviewPayload.CODEC);
   }

   public static LiteralArgumentBuilder<CommandSourceStack> command() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("probar")
            .executes(c -> preview((CommandSourceStack)c.getSource(), null)))
         .then(Commands.argument("color", StringArgumentType.word()).suggests((c, b) -> {
            for (RouletteColor col : RouletteColor.values()) {
               b.suggest(col.command);
            }

            return b.buildFuture();
         }).executes(c -> preview((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "color"))));
   }

   private static int preview(CommandSourceStack source, String colorId) {
      RouletteColor color = null;
      if (colorId == null) {
         color = RouletteColor.values()[source.getServer().overworld().getRandom().nextInt(RouletteColor.values().length)];
      } else {
         for (RouletteColor c : RouletteColor.values()) {
            if (c.command.equals(colorId)) {
               color = c;
            }
         }
      }

      if (color == null) {
         source.sendFailure(Component.literal("No existe el color " + colorId + "."));
         return 0;
      }

      if (source.getEntity() instanceof ServerPlayer player) {
         if (RouletteManager.active() || RouletteBreak.active()) {
            source.sendFailure(Component.literal("Hay una ruleta girando. Probala cuando termine."));
            return 0;
         } else if (!ServerPlayNetworking.canSend(player, RoulettePreviewPayload.TYPE)) {
            source.sendFailure(Component.literal("Tu cliente no tiene esta versión del mod."));
            return 0;
         } else {
            ServerPlayNetworking.send(player, new RoulettePreviewPayload(color.ordinal()));
            RouletteColor picked = color;
            source.sendSuccess(() -> Component.literal("Probando la ruleta con " + picked.command + " (solo en tu pantalla, sin anuncio)."), false);
            return 1;
         }
      } else {
         source.sendFailure(Component.literal("La prueba se ve en tu pantalla: usala desde el juego."));
         return 0;
      }
   }

   private RoulettePreview() {
   }
}
