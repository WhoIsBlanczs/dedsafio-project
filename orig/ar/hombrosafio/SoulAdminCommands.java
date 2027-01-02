package ar.hombrosafio;

import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.limbo.SoulStatus;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class SoulAdminCommands {
   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> d.register(
               (LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                  .then(
                     HombrosafioCommandAccess.admin()
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("alma")
                                    .requires(s -> AuthManager.isConsoleSource(s) || s.getEntity() instanceof ServerPlayer p && SpawnProtection.isOp(p)))
                                 .then(action("devolver", true)))
                              .then(action("quitar", false))
                        )
                  )
            )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> action(String verb, boolean available) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(verb)
         .then(
            Commands.argument("jugador", StringArgumentType.word())
               .suggests((c, b) -> {
                  for (String name : Hombrosafio.instance().savedPlayerNames(false).values()) {
                     if (name.toLowerCase(Locale.ROOT).startsWith(b.getRemainingLowerCase())) {
                        b.suggest(name);
                     }
                  }

                  return b.buildFuture();
               })
               .executes(
                  c -> {
                     Hombrosafio mod = Hombrosafio.instance();
                     String name = StringArgumentType.getString(c, "jugador");
                     List<Entry<UUID, String>> matches = mod.savedPlayerNames(false)
                        .entrySet()
                        .stream()
                        .filter(x -> ((String)x.getValue()).equalsIgnoreCase(name) || ((UUID)x.getKey()).toString().equals(name))
                        .toList();
                     if (matches.size() != 1) {
                        ((CommandSourceStack)c.getSource())
                           .sendFailure(
                              Component.literal(
                                 matches.isEmpty()
                                    ? "Jugador desconocido. Debe haber ingresado al servidor alguna vez."
                                    : "Nombre ambiguo; usá el UUID del jugador."
                              )
                           );
                        return 0;
                     }

                     Entry<UUID, String> target = (Entry<UUID, String>)matches.getFirst();
                     boolean changed = mod.setPersonalSoul((UUID)target.getKey(), available);
                     ServerPlayer online = ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getPlayer((UUID)target.getKey());
                     if (online != null) {
                        SoulStatus.sync(online);
                     }

                     if (changed && available) {
                        SoulStatus.announceRecovery(((CommandSourceStack)c.getSource()).getServer(), (String)target.getValue());
                     }

                     ((CommandSourceStack)c.getSource())
                        .sendSuccess(
                           () -> Component.literal(
                              (String)target.getValue() + ": " + (available ? "alma disponible" : "alma quitada") + (changed ? "." : " (ya estaba así).")
                           ),
                           true
                        );
                     return 1;
                  }
               )
         );
   }

   private SoulAdminCommands() {
   }
}
