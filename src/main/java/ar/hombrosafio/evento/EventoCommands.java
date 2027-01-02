package ar.hombrosafio.evento;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Permissions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class EventoCommands {
   private EventoCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("palo")
                  .requires(s -> P.permissions(s).hasPermission(Permissions.COMMANDS_GAMEMASTER)))
               .executes(c -> {
                  ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                  p.getInventory().add(PaloMontana.create());
                  ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("§a[Micosafío] ¡Recibiste la Vara de la Montaña!"), false);
                  return 1;
               }))
            .then(
               Commands.argument("jugador", EntityArgument.player())
                  .executes(
                     c -> {
                        ServerPlayer target = EntityArgument.getPlayer(c, "jugador");
                        target.getInventory().add(PaloMontana.create());
                        ((CommandSourceStack)c.getSource())
                           .sendSuccess(() -> Component.literal("§a[Micosafío] Le diste la Vara de la Montaña a §e" + target.getName().getString()), true);
                        return 1;
                     }
                  )
            )
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("evento")
               .requires(s -> P.permissions(s).hasPermission(Permissions.COMMANDS_GAMEMASTER)))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("palo").executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     p.getInventory().add(PaloMontana.create());
                     ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("§a[Micosafío] ¡Recibiste la Vara de la Montaña!"), false);
                     return 1;
                  }))
                  .then(
                     Commands.argument("jugador", EntityArgument.player())
                        .executes(
                           c -> {
                              ServerPlayer target = EntityArgument.getPlayer(c, "jugador");
                              target.getInventory().add(PaloMontana.create());
                              ((CommandSourceStack)c.getSource())
                                 .sendSuccess(() -> Component.literal("§a[Micosafío] Le diste la Vara de la Montaña a §e" + target.getName().getString()), true);
                              return 1;
                           }
                        )
                  )
            )
      );
   }
}
