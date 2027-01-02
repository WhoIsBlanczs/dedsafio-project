package ar.hombrosafio.jurasico;

import ar.hombrosafio.ModeratorAccess;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class QueenArenaCommands {
   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> d.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("reina")
                           .requires(ModeratorAccess::admin))
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "arena"
                                             )
                                             .then(
                                                Commands.literal("construir")
                                                   .executes(c -> run((CommandSourceStack)c.getSource(), s -> QueenArena.prepareAt(s.getPlayerOrException())))
                                             ))
                                          .then(
                                             Commands.literal("quitar")
                                                .executes(
                                                   c -> run(
                                                      (CommandSourceStack)c.getSource(),
                                                      s -> QueenArena.remove(s.getEntity() == null ? null : s.getEntity().getUUID())
                                                   )
                                                )
                                          ))
                                       .then(
                                          Commands.literal("restaurar")
                                             .executes(
                                                c -> run(
                                                   (CommandSourceStack)c.getSource(),
                                                   s -> QueenArena.undoRemoval(s.getEntity() == null ? null : s.getEntity().getUUID())
                                                )
                                             )
                                       ))
                                    .then(Commands.literal("estado").executes(c -> run((CommandSourceStack)c.getSource(), s -> QueenArena.status()))))
                                 .then(
                                    Commands.literal("ir")
                                       .executes(
                                          c -> run(
                                             (CommandSourceStack)c.getSource(),
                                             s -> QueenArena.visit(s.getPlayerOrException(), QueenArena.level(s.getServer()))
                                          )
                                       )
                                 ))
                              .then(Commands.literal("cancelar").executes(c -> run((CommandSourceStack)c.getSource(), s -> {
                                 QueenArena.cancel();
                                 return "Operación detenida; las copias se conservan.";
                              })))
                        ))
                     .then(
                        Commands.literal("invocar")
                           .executes(
                              c -> {
                                 ((CommandSourceStack)c.getSource())
                                    .getServer()
                                    .getCommands()
                                    .performPrefixedCommand((CommandSourceStack)c.getSource(), "micosafio admin jurasico invocar");
                                 return 1;
                              }
                           )
                     ))
                  .then(
                     Commands.literal("cancelar")
                        .executes(
                           c -> {
                              ((CommandSourceStack)c.getSource())
                                 .getServer()
                                 .getCommands()
                                 .performPrefixedCommand((CommandSourceStack)c.getSource(), "micosafio admin jurasico cancelar");
                              return 1;
                           }
                        )
                  )
            )
         );
   }

   private static int run(CommandSourceStack source, QueenArenaCommands.Action action) {
      try {
         String message = action.run(source);
         source.sendSuccess(() -> Component.literal(message), false);
         return 1;
      } catch (Exception ex) {
         source.sendFailure(Component.literal(ex.getMessage() == null ? "No se pudo editar la arena." : ex.getMessage()));
         return 0;
      }
   }

   private interface Action {
      String run(CommandSourceStack var1) throws Exception;
   }
}
