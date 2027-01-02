package ar.hombrosafio.auth;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Permissions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class AuthCommands {
   private AuthCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)Commands.literal("register")
            .then(
               Commands.argument("contraseña", StringArgumentType.string())
                  .then(Commands.argument("repetir_contraseña", StringArgumentType.string()).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     String pass1 = StringArgumentType.getString(c, "contraseña");
                     String pass2 = StringArgumentType.getString(c, "repetir_contraseña");

                     try {
                        AuthManager.getInstance().register(p, pass1, pass2);
                        return 1;
                     } catch (Exception e) {
                        ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("§c" + e.getMessage()));
                        return 0;
                     }
                  }))
            )
      );
      dispatcher.register((LiteralArgumentBuilder)Commands.literal("login").then(Commands.argument("contraseña", StringArgumentType.string()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         String pass = StringArgumentType.getString(c, "contraseña");

         try {
            AuthManager.getInstance().login(p, pass);
            return 1;
         } catch (Exception e) {
            ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("§c" + e.getMessage()));
            return 0;
         }
      })));
      dispatcher.register(
         (LiteralArgumentBuilder)Commands.literal("changepassword")
            .then(Commands.argument("antigua", StringArgumentType.string()).then(Commands.argument("nueva", StringArgumentType.string()).executes(c -> {
               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
               String oldP = StringArgumentType.getString(c, "antigua");
               String newP = StringArgumentType.getString(c, "nueva");

               try {
                  AuthManager.getInstance().changePassword(p, oldP, newP);
                  return 1;
               } catch (Exception e) {
                  ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("§c" + e.getMessage()));
                  return 0;
               }
            })))
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("auth")
                     .requires(s -> P.permissions(s).hasPermission(Permissions.COMMANDS_GAMEMASTER) || s.getServer() != null && s.getServer().isSingleplayer()))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("setpassword").requires(AuthManager::isConsoleSource))
                        .then(
                           Commands.argument("jugador", StringArgumentType.word())
                              .then(
                                 Commands.argument("contraseña", StringArgumentType.string())
                                    .executes(
                                       c -> {
                                          if (!AuthManager.isConsoleSource((CommandSourceStack)c.getSource())) {
                                             return 0;
                                          }

                                          try {
                                             AuthManager.getInstance()
                                                .setPasswordFromConsole(
                                                   StringArgumentType.getString(c, "jugador"), StringArgumentType.getString(c, "contraseña")
                                                );
                                             ((CommandSourceStack)c.getSource())
                                                .sendSuccess(
                                                   () -> Component.literal("Acceso preparado. El jugador debe iniciar sesión; no se modificaron sus permisos."),
                                                   false
                                                );
                                             return 1;
                                          } catch (IllegalArgumentException e) {
                                             ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                             return 0;
                                          }
                                       }
                                    )
                              )
                        )
                  ))
               .then(Commands.literal("reset").then(Commands.argument("jugador", StringArgumentType.word()).executes(c -> {
                  String user = StringArgumentType.getString(c, "jugador");

                  try {
                     AuthManager.getInstance().resetAccount(user);
                     ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("§aCuenta de " + user + " reseteada correctamente."), true);
                     return 1;
                  } catch (Exception e) {
                     ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("§c" + e.getMessage()));
                     return 0;
                  }
               }))))
            .then(Commands.literal("recargar").executes(c -> {
               AuthManager.getInstance().load();
               SkinManager.getInstance().load();
               ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("§aMódulos de Auth y Skins recargados."), true);
               return 1;
            }))
      );
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("skin")
                  .executes(
                     c -> {
                        ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                        String current = SkinManager.getInstance().getPlayerSkin(p.getUUID());
                        if (current == null) {
                           current = p.getName().getString() + " (por defecto)";
                        }

                        String finalCurrent = current;
                        ((CommandSourceStack)c.getSource())
                           .sendSuccess(
                              () -> Component.literal(
                                 "§6[Skins] §eTu skin actual es: §f"
                                    + finalCurrent
                                    + "\n§7Usá §b/skin <nombre> §7para cambiarla o §b/skin reset §7para restaurarla."
                              ),
                              false
                           );
                        return 1;
                     }
                  ))
               .then(Commands.literal("reset").executes(c -> {
                  ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                  SkinManager.getInstance().resetPlayerSkin(p);
                  return 1;
               })))
            .then(
               Commands.argument("nombre", StringArgumentType.word())
                  .executes(
                     c -> {
                        ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                        String skinName = StringArgumentType.getString(c, "nombre");
                        ((CommandSourceStack)c.getSource())
                           .sendSuccess(() -> Component.literal("§6[Skins] §7Buscando y aplicando la skin de §e" + skinName + "§7..."), false);
                        SkinManager.getInstance().setPlayerSkin(p, skinName);
                        return 1;
                     }
                  )
            )
      );
   }
}
