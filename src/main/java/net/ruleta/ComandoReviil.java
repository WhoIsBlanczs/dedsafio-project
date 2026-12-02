package net.ruleta;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/** /reviil [cielo] [grieta] [musica] [cabezazo] [parar]: las piezas del Momento Reviil por separado (como en 1.3.1). */
public final class ComandoReviil {
   private ComandoReviil() {
   }

   public static void alRegistrar(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         Commands.literal("reviil")
            .requires(s -> net.ruleta.compat.Compat.permiso(s, 2))
            .executes(ctx -> {
               ctx.getSource().sendSuccess(() -> Component.literal("/reviil [cielo] [grieta] [musica] [cabezazo] [parar] (combínalas como quieras)"), false);
               return 1;
            })
            .then(Commands.argument("piezas", StringArgumentType.greedyString()).executes(ComandoReviil::ejecutar))
      );
   }

   private static int ejecutar(CommandContext<CommandSourceStack> ctx) {
      MinecraftServer server = ctx.getSource().getServer();
      List<String> piezas = List.of(StringArgumentType.getString(ctx, "piezas").toLowerCase(Locale.ROOT).trim().split("\\s+"));
      if (piezas.contains("parar")) {
         MomentoReviil.terminar(server);
         ctx.getSource().sendSuccess(() -> Component.literal("Momento Reviil detenido: cielo, grieta y música."), true);
         return 1;
      }

      List<String> hecho = new ArrayList<>();
      if (piezas.contains("cielo")) {
         if (MomentoReviil.piezaCielo(server)) {
            hecho.add("cielo");
         } else {
            ctx.getSource().sendFailure(Component.literal("El cielo de Reviil ya está puesto (/reviil parar para quitarlo)."));
         }
      }

      if (piezas.contains("grieta")) {
         if (MomentoReviil.piezaGrieta(server)) {
            hecho.add("grieta");
         } else {
            ctx.getSource().sendFailure(Component.literal("La grieta de Reviil ya está abierta (/reviil parar para quitarla)."));
         }
      }

      if (piezas.contains("musica")) {
         RedJuego.enviarATodos(server, new ReviilPayload("tema_momento", 1, Component.empty(), Component.empty()));
         hecho.add("musica");
      }

      if (piezas.contains("cabezazo")) {
         if (MomentoReviil.grietaAbierta()) {
            RedJuego.enviarATodos(server, new ReviilPayload("cabezazo", 1, Component.empty(), Component.empty()));
            hecho.add("cabezazo");
         } else {
            ctx.getSource().sendFailure(Component.literal("El cabezazo necesita la grieta abierta: ponla antes con /reviil grieta."));
         }
      }

      if (hecho.isEmpty()) {
         return 0;
      }

      String lista = String.join(", ", hecho);
      ctx.getSource().sendSuccess(() -> Component.literal("Reviil: " + lista + " (/reviil parar para acabarlo)."), true);
      return 1;
   }
}
