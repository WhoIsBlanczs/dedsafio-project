package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.Locale;
import java.util.concurrent.Callable;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ColiseoInicio implements ModInitializer {
   private static boolean admin(CommandSourceStack var0) {
      return var0.getEntity() instanceof ServerPlayer var1
         ? P.permissions(var0).hasPermission(Permissions.COMMANDS_GAMEMASTER) && AuthManager.getInstance().isAuthenticated(var1)
         : AuthManager.isConsoleSource(var0);
   }

   private static int hacer(CommandContext<CommandSourceStack> var0, Callable<String> var1) {
      try {
         String var2 = (String)var1.call();
         ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal(var2), false);
         return 1;
      } catch (Exception var3) {
         ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal(var3.getMessage() == null ? "No se pudo." : var3.getMessage()));
         return 0;
      }
   }

   static long valor(long var0, String var2) {
      String var3 = var2.toLowerCase(Locale.ROOT);
      long var4 = var3.startsWith("roj") ? 10000L : (var3.startsWith("ver") ? 100L : (var3.startsWith("az") ? 1L : 0L));
      if (var4 == 0L) {
         throw new IllegalArgumentException("Color no válido: usá azul, verde o roja.");
      } else {
         return Math.multiplyExact(var0, var4);
      }
   }

   public void onInitialize() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(var0, var1, var2) -> {
               var0.register(
                  (LiteralArgumentBuilder)Commands.literal("gulag")
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("coliseo")
                                       .requires(ColiseoInicio::admin))
                                    .executes(
                                       var0x -> hacer(var0x, () -> "/gulag coliseo nuevo|evento · /gulag abrir · /gulag coliseo iniciar <ganadores> [segundos]")
                                    ))
                                 .then(Commands.literal("nuevo").executes(var0x -> hacer(var0x, () -> ColiseoGulag.preparar(false)))))
                              .then(Commands.literal("evento").executes(var0x -> hacer(var0x, () -> ColiseoGulag.preparar(true)))))
                           .then(
                              Commands.literal("iniciar")
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("ganadores", IntegerArgumentType.integer(1, 59))
                                          .executes(var0x -> hacer(var0x, () -> ColiseoGulag.iniciar(IntegerArgumentType.getInteger(var0x, "ganadores"), 900))))
                                       .then(
                                          Commands.argument("segundos", IntegerArgumentType.integer(30, 1800))
                                             .executes(
                                                var0x -> hacer(
                                                   var0x,
                                                   () -> ColiseoGulag.iniciar(
                                                      IntegerArgumentType.getInteger(var0x, "ganadores"), IntegerArgumentType.getInteger(var0x, "segundos")
                                                   )
                                                )
                                             )
                                       )
                                 )
                           )
                     )
               );
               var0.register(
                  (LiteralArgumentBuilder)Commands.literal("gulag")
                     .then(
                        Commands.literal("apostar")
                           .then(
                              Commands.argument("participante", StringArgumentType.word())
                                 .then(
                                    Commands.argument("azules", LongArgumentType.longArg(1L, 1000000000L))
                                       .then(
                                          Commands.argument("color", StringArgumentType.word())
                                             .suggests((var0x, var1x) -> var1x.suggest("azul").suggest("verde").suggest("roja").buildFuture())
                                             .executes(
                                                var0x -> hacer(
                                                   var0x,
                                                   () -> {
                                                      GulagBets.bet(
                                                         ((CommandSourceStack)var0x.getSource()).getPlayerOrException(),
                                                         StringArgumentType.getString(var0x, "participante"),
                                                         valor(LongArgumentType.getLong(var0x, "azules"), StringArgumentType.getString(var0x, "color"))
                                                      );
                                                      return "Apuesta registrada y descontada del cajero.";
                                                   }
                                                )
                                             )
                                       )
                                 )
                           )
                     )
               );
            }
         );
   }
}
