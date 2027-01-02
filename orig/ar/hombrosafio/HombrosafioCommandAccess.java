package ar.hombrosafio;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class HombrosafioCommandAccess {
   private HombrosafioCommandAccess() {
   }

   public static LiteralArgumentBuilder<CommandSourceStack> root() {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("micosafio").requires(ModeratorAccess::admin);
   }

   public static LiteralArgumentBuilder<CommandSourceStack> admin() {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("admin").requires(ModeratorAccess::admin);
   }

   public static boolean isCommand(String input) {
      String command = input.stripLeading();
      if (command.startsWith("/")) {
         command = command.substring(1);
      }

      return command.split("\\s+", 2)[0].equals("micosafio");
   }

   public static boolean allow(CommandSourceStack source, String input) {
      if (isCommand(input) && !ModeratorAccess.admin(source)) {
         source.sendFailure(Component.literal("Solo un administrador autenticado puede usar este comando."));
         return false;
      } else {
         return true;
      }
   }
}
