package ar.hombrosafio;

import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.LoggerFactory;

public final class BankAdminCommands {
   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> {
               LiteralArgumentBuilder<CommandSourceStack> node = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("fichas")
                  .requires(s -> AuthManager.isConsoleSource(s) || s.getEntity() instanceof ServerPlayer p && SpawnProtection.isOp(p));

               for (String action : List.of("ver", "establecer", "agregar", "quitar")) {
                  RequiredArgumentBuilder<CommandSourceStack, String> target = Commands.argument("jugador", StringArgumentType.word()).suggests((c, b) -> {
                     for (String name : Hombrosafio.instance().savedPlayerNames(false).values()) {
                        if (name.toLowerCase(Locale.ROOT).startsWith(b.getRemainingLowerCase())) {
                           b.suggest(name);
                        }
                     }

                     return b.buildFuture();
                  });
                  if (action.equals("ver")) {
                     target.executes(c -> execute(c, action));
                  } else {
                     target.then(
                        Commands.argument("rojas", LongArgumentType.longArg(0L))
                           .then(
                              Commands.argument("verdes", LongArgumentType.longArg(0L))
                                 .then(Commands.argument("azules", LongArgumentType.longArg(0L)).executes(c -> execute(c, action)))
                           )
                     );
                  }

                  node.then(Commands.literal(action).then(target));
               }

               d.register((LiteralArgumentBuilder)HombrosafioCommandAccess.root().then(HombrosafioCommandAccess.admin().then(node)));
            }
         );
      DeditasAdmin.register();
   }

   private static int execute(CommandContext<CommandSourceStack> c, String action) {
      CommandSourceStack source = (CommandSourceStack)c.getSource();
      Hombrosafio mod = Hombrosafio.instance();
      String name = StringArgumentType.getString(c, "jugador");
      List<Entry<UUID, String>> matches = mod.savedPlayerNames(false)
         .entrySet()
         .stream()
         .filter(x -> ((String)x.getValue()).equalsIgnoreCase(name) || ((UUID)x.getKey()).toString().equals(name))
         .toList();
      if (matches.size() != 1) {
         source.sendFailure(Component.literal(matches.isEmpty() ? "Jugador desconocido." : "Nombre ambiguo; usá el UUID."));
         return 0;
      }

      Entry<UUID, String> target = (Entry<UUID, String>)matches.getFirst();
      PlayerState account = mod.findPlayerState((UUID)target.getKey());
      SafeFunds before = SafeFunds.ofRaw(account.safeRed, account.safeGreen, account.safeBlue);
      if (action.equals("ver")) {
         source.sendSuccess(() -> Component.literal((String)target.getValue() + ": " + format(before)), false);
         return 1;
      }

      SafeFunds after;
      try {
         SafeFunds amount = SafeFunds.ofRaw(LongArgumentType.getLong(c, "rojas"), LongArgumentType.getLong(c, "verdes"), LongArgumentType.getLong(c, "azules"));

         after = switch (action) {
            case "establecer" -> amount;
            case "agregar" -> before.credit(10000L, amount.red()).credit(100L, amount.green()).credit(1L, amount.blue());
            default -> before.debit(10000L, amount.red()).debit(100L, amount.green()).debit(1L, amount.blue());
         };
      } catch (IllegalArgumentException | ArithmeticException ex) {
         source.sendFailure(Component.literal("Saldo insuficiente o cantidad fuera del límite. No se modificó la cuenta."));
         return 0;
      }

      account.safeRed = after.red();
      account.safeGreen = after.green();
      account.safeBlue = after.blue();

      try {
         mod.persist();
      } catch (RuntimeException ex) {
         account.safeRed = before.red();
         account.safeGreen = before.green();
         account.safeBlue = before.blue();
         source.sendFailure(Component.literal("No se pudo guardar el saldo. Se conservó el anterior."));
         return 0;
      }

      ServerPlayer online = source.getServer().getPlayerList().getPlayer((UUID)target.getKey());
      if (online != null) {
         SafeManager.sync(online);
         online.containerMenu.broadcastChanges();
      }

      BankRankings.sync(source.getServer());
      source.sendSuccess(() -> Component.literal((String)target.getValue() + ": " + format(before) + " → " + format(after)), true);
      LoggerFactory.getLogger("hombrosafio-bank")
         .info(
            "Bank admin actor={} action={} target={} uuid={} before={} after={}",
            new Object[]{source.getTextName(), action, target.getValue(), target.getKey(), before, after}
         );
      return 1;
   }

   private static String format(SafeFunds f) {
      return f.red() + " rojas, " + f.green() + " verdes, " + f.blue() + " azules";
   }

   private BankAdminCommands() {
   }
}
