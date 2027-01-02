package ar.hombrosafio.team;

import ar.hombrosafio.compat.P;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.ChatFormatting;

public final class TeamCommands {
   private TeamCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      LiteralArgumentBuilder<CommandSourceStack> teamCmd = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                      "equipo"
                                                   )
                                                   .executes(c -> showDefaultInfo((CommandSourceStack)c.getSource())))
                                                .then(Commands.literal("ayuda").executes(c -> showHelp((CommandSourceStack)c.getSource()))))
                                             .then(
                                                Commands.literal("crear")
                                                   .then(
                                                      Commands.argument("nombre", StringArgumentType.greedyString())
                                                         .executes(
                                                            c -> {
                                                               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                               String name = StringArgumentType.getString(c, "nombre");

                                                               try {
                                                                  Team t = TeamManager.getInstance().createTeam(p, name);
                                                                  ((CommandSourceStack)c.getSource())
                                                                     .sendSuccess(
                                                                        () -> Component.literal("¡Equipo ")
                                                                           .withStyle(ChatFormatting.GREEN)
                                                                           .append(
                                                                              Component.literal("[" + t.getName() + "]")
                                                                                 .withStyle(s -> s.withColor(P.textColor(t.getColor())).withBold(true))
                                                                           )
                                                                           .append(Component.literal(" creado exitosamente!").withStyle(ChatFormatting.GREEN)),
                                                                        false
                                                                     );
                                                                  return 1;
                                                               } catch (Exception e) {
                                                                  ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                                                  return 0;
                                                               }
                                                            }
                                                         )
                                                   )
                                             ))
                                          .then(Commands.literal("invitar").then(Commands.argument("jugador", EntityArgument.player()).executes(c -> {
                                             ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                             ServerPlayer target = EntityArgument.getPlayer(c, "jugador");

                                             try {
                                                TeamManager.getInstance().invitePlayer(p, target);
                                                return 1;
                                             } catch (Exception e) {
                                                ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                                return 0;
                                             }
                                          }))))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("aceptar")
                                                .executes(
                                                   c -> {
                                                      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                                                      try {
                                                         Team t = TeamManager.getInstance().acceptInvite(p, null);
                                                         ((CommandSourceStack)c.getSource())
                                                            .sendSuccess(
                                                               () -> Component.literal("Te uniste al equipo ")
                                                                  .withStyle(ChatFormatting.GREEN)
                                                                  .append(
                                                                     Component.literal("[" + t.getName() + "]")
                                                                        .withStyle(s -> s.withColor(P.textColor(t.getColor())).withBold(true))
                                                                  ),
                                                               false
                                                            );
                                                         return 1;
                                                      } catch (Exception e) {
                                                         ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                                         return 0;
                                                      }
                                                   }
                                                ))
                                             .then(
                                                Commands.argument("nombre", StringArgumentType.greedyString())
                                                   .executes(
                                                      c -> {
                                                         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                         String name = StringArgumentType.getString(c, "nombre");

                                                         try {
                                                            Team t = TeamManager.getInstance().acceptInvite(p, name);
                                                            ((CommandSourceStack)c.getSource())
                                                               .sendSuccess(
                                                                  () -> Component.literal("Te uniste al equipo ")
                                                                     .withStyle(ChatFormatting.GREEN)
                                                                     .append(
                                                                        Component.literal("[" + t.getName() + "]")
                                                                           .withStyle(s -> s.withColor(P.textColor(t.getColor())).withBold(true))
                                                                     ),
                                                                  false
                                                               );
                                                            return 1;
                                                         } catch (Exception e) {
                                                            ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                                            return 0;
                                                         }
                                                      }
                                                   )
                                             )
                                       ))
                                    .then(((LiteralArgumentBuilder)Commands.literal("rechazar").executes(c -> {
                                       ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                                       try {
                                          TeamManager.getInstance().rejectInvite(p, null);
                                          return 1;
                                       } catch (Exception e) {
                                          ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                          return 0;
                                       }
                                    })).then(Commands.argument("nombre", StringArgumentType.greedyString()).executes(c -> {
                                       ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                       String name = StringArgumentType.getString(c, "nombre");

                                       try {
                                          TeamManager.getInstance().rejectInvite(p, name);
                                          return 1;
                                       } catch (Exception e) {
                                          ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                          return 0;
                                       }
                                    }))))
                                 .then(Commands.literal("salir").executes(c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                                    try {
                                       TeamManager.getInstance().leaveTeam(p);
                                       return 1;
                                    } catch (Exception e) {
                                       ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                       return 0;
                                    }
                                 })))
                              .then(
                                 Commands.literal("rango")
                                    .then(
                                       Commands.argument("jugador", StringArgumentType.word())
                                          .suggests((c, b) -> {
                                             ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayer();
                                             Team team = player == null ? null : TeamManager.getInstance().getTeamByPlayer(player.getUUID());
                                             if (team != null) {
                                                for (UUID member : team.getMembers()) {
                                                   b.suggest(TeamManager.getInstance().getPlayerName(member));
                                                }
                                             }

                                             return b.buildFuture();
                                          })
                                          .then(
                                             Commands.argument("rango", StringArgumentType.word())
                                                .suggests((c, b) -> {
                                                   for (TeamRank rank : TeamRank.values()) {
                                                      if (rank != TeamRank.LEADER) {
                                                         b.suggest(rank.id);
                                                      }
                                                   }

                                                   return b.buildFuture();
                                                })
                                                .executes(
                                                   c -> {
                                                      ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                      Team team = TeamManager.getInstance().getTeamByPlayer(player.getUUID());
                                                      if (team == null) {
                                                         ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("No pertenecés a ningún equipo."));
                                                         return 0;
                                                      }

                                                      String name = StringArgumentType.getString(c, "jugador");
                                                      Optional<UUID> target = team.getMembers()
                                                         .stream()
                                                         .filter(id -> TeamManager.getInstance().getPlayerName(id).equalsIgnoreCase(name))
                                                         .findFirst();
                                                      TeamRank rank = TeamRank.parse(StringArgumentType.getString(c, "rango"));
                                                      if (!target.isEmpty() && rank != null) {
                                                         try {
                                                            TeamManager.getInstance().setMemberRank(player, (UUID)target.get(), rank);
                                                            return 1;
                                                         } catch (IllegalArgumentException | IllegalStateException e) {
                                                            ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                                            return 0;
                                                         }
                                                      } else {
                                                         ((CommandSourceStack)c.getSource())
                                                            .sendFailure(Component.literal("Jugador o rango inválido. Rangos: colider, oficial, miembro."));
                                                         return 0;
                                                      }
                                                   }
                                                )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("expulsar")
                                 .then(
                                    Commands.argument("jugador", StringArgumentType.word())
                                       .suggests((c, b) -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayer();
                                          if (p != null) {
                                             Team t = TeamManager.getInstance().getTeamByPlayer(p.getUUID());
                                             if (t != null && t.hasRank(p.getUUID(), TeamRank.CO_LEADER)) {
                                                for (UUID m : t.getMembers()) {
                                                   if (!m.equals(p.getUUID()) && t.getRank(m).priority < t.getRank(p.getUUID()).priority) {
                                                      b.suggest(TeamManager.getInstance().getPlayerName(m));
                                                   }
                                                }
                                             }
                                          }

                                          return b.buildFuture();
                                       })
                                       .executes(
                                          c -> {
                                             ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                             String targetName = StringArgumentType.getString(c, "jugador");
                                             Team t = TeamManager.getInstance().getTeamByPlayer(p.getUUID());
                                             if (t == null) {
                                                ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("No pertenecés a ningún equipo."));
                                                return 0;
                                             }

                                             UUID targetUuid = null;

                                             for (UUID m : t.getMembers()) {
                                                if (TeamManager.getInstance().getPlayerName(m).equalsIgnoreCase(targetName)) {
                                                   targetUuid = m;
                                                   break;
                                                }
                                             }

                                             if (targetUuid == null) {
                                                ((CommandSourceStack)c.getSource())
                                                   .sendFailure(
                                                      Component.literal("No se encontró ningún miembro con el nombre '" + targetName + "' en tu equipo.")
                                                   );
                                                return 0;
                                             }

                                             try {
                                                TeamManager.getInstance().kickMember(p, targetUuid);
                                                return 1;
                                             } catch (Exception e) {
                                                ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                                return 0;
                                             }
                                          }
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("transferir")
                              .then(
                                 Commands.argument("jugador", StringArgumentType.word())
                                    .suggests((c, b) -> {
                                       ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayer();
                                       if (p != null) {
                                          Team t = TeamManager.getInstance().getTeamByPlayer(p.getUUID());
                                          if (t != null && t.isLeader(p.getUUID())) {
                                             for (UUID m : t.getMembers()) {
                                                if (!m.equals(p.getUUID())) {
                                                   b.suggest(TeamManager.getInstance().getPlayerName(m));
                                                }
                                             }
                                          }
                                       }

                                       return b.buildFuture();
                                    })
                                    .executes(
                                       c -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          String targetName = StringArgumentType.getString(c, "jugador");
                                          Team t = TeamManager.getInstance().getTeamByPlayer(p.getUUID());
                                          if (t == null) {
                                             ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("No pertenecés a ningún equipo."));
                                             return 0;
                                          }

                                          UUID targetUuid = null;

                                          for (UUID m : t.getMembers()) {
                                             if (TeamManager.getInstance().getPlayerName(m).equalsIgnoreCase(targetName)) {
                                                targetUuid = m;
                                                break;
                                             }
                                          }

                                          if (targetUuid == null) {
                                             ((CommandSourceStack)c.getSource())
                                                .sendFailure(
                                                   Component.literal("No se encontró ningún miembro con el nombre '" + targetName + "' en tu equipo.")
                                                );
                                             return 0;
                                          }

                                          try {
                                             TeamManager.getInstance().transferLeader(p, targetUuid);
                                             return 1;
                                          } catch (Exception e) {
                                             ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                             return 0;
                                          }
                                       }
                                    )
                              )
                        ))
                     .then(Commands.literal("disolver").executes(c -> {
                        ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                        try {
                           TeamManager.getInstance().disbandTeam(p);
                           return 1;
                        } catch (Exception e) {
                           ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                           return 0;
                        }
                     })))
                  .then(
                     Commands.literal("color")
                        .then(
                           Commands.argument("color", StringArgumentType.word())
                              .suggests((c, b) -> {
                                 for (ChatFormatting tc : ChatFormatting.values()) {
                                    b.suggest(tc.name().toLowerCase());
                                 }

                                 return b.buildFuture();
                              })
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    String colorName = StringArgumentType.getString(c, "color");
                                    ChatFormatting color = null;

                                    for (ChatFormatting tc : ChatFormatting.values()) {
                                       if (tc.name().equalsIgnoreCase(colorName)) {
                                          color = tc;
                                          break;
                                       }
                                    }

                                    if (color == null) {
                                       ((CommandSourceStack)c.getSource())
                                          .sendFailure(
                                             Component.literal("Color inválido. Colores disponibles: aqua, gold, green, red, light_purple, yellow, blue, etc.")
                                          );
                                       return 0;
                                    }

                                    try {
                                       TeamManager.getInstance().setTeamColor(p, color);
                                       return 1;
                                    } catch (Exception e) {
                                       ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
                                       return 0;
                                    }
                                 }
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("info")
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayer();
                              if (p == null) {
                                 return showHelp((CommandSourceStack)c.getSource());
                              } else {
                                 Team t = TeamManager.getInstance().getTeamByPlayer(p.getUUID());
                                 if (t == null) {
                                    ((CommandSourceStack)c.getSource())
                                       .sendFailure(Component.literal("No pertenecés a ningún equipo. Usá /equipo crear <nombre> o /equipo info <nombre>."));
                                    return 0;
                                 } else {
                                    showTeamInfo((CommandSourceStack)c.getSource(), t);
                                    return 1;
                                 }
                              }
                           }
                        ))
                     .then(Commands.argument("nombre", StringArgumentType.greedyString()).suggests((c, b) -> {
                        for (Team t : TeamManager.getInstance().getAllTeams()) {
                           b.suggest(t.getName());
                        }

                        return b.buildFuture();
                     }).executes(c -> {
                        String name = StringArgumentType.getString(c, "nombre");
                        Team t = TeamManager.getInstance().getTeam(name);
                        if (t == null) {
                           ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("No se encontró ningún equipo llamado '" + name + "'."));
                           return 0;
                        } else {
                           showTeamInfo((CommandSourceStack)c.getSource(), t);
                           return 1;
                        }
                     }))
               ))
            .then(
               Commands.literal("lista")
                  .executes(
                     c -> {
                        Collection<Team> all = TeamManager.getInstance().getAllTeams();
                        if (all.isEmpty()) {
                           ((CommandSourceStack)c.getSource())
                              .sendSuccess(
                                 () -> Component.literal("No hay ningún equipo creado actualmente en el servidor.").withStyle(ChatFormatting.YELLOW), false
                              );
                           return 1;
                        }

                        MutableComponent msg = Component.literal("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
                           .withStyle(ChatFormatting.GOLD)
                           .append(
                              Component.literal("EQUIPOS REGISTRADOS (" + all.size() + "):\n")
                                 .withStyle(new ChatFormatting[]{ChatFormatting.YELLOW, ChatFormatting.BOLD})
                           );

                        for (Team t : all) {
                           msg.append(Component.literal(" • ").withStyle(ChatFormatting.GRAY))
                              .append(Component.literal("[" + t.getName() + "]").withStyle(s -> s.withColor(P.textColor(t.getColor())).withBold(true)))
                              .append(
                                 Component.literal(
                                       " - " + t.getMembers().size() + " miembros (Líder: " + TeamManager.getInstance().getPlayerName(t.getLeader()) + ")\n"
                                    )
                                    .withStyle(ChatFormatting.WHITE)
                              );
                        }

                        msg.append(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n").withStyle(ChatFormatting.GOLD));
                        ((CommandSourceStack)c.getSource()).sendSuccess(() -> msg, false);
                        return 1;
                     }
                  )
            ))
         .then(Commands.literal("chat").then(Commands.argument("mensaje", StringArgumentType.greedyString()).executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            String msg = StringArgumentType.getString(c, "mensaje");

            try {
               TeamManager.getInstance().sendTeamChat(p, msg);
               return 1;
            } catch (Exception e) {
               ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
               return 0;
            }
         })));
      dispatcher.register(teamCmd);
      dispatcher.register((LiteralArgumentBuilder)Commands.literal("ec").then(Commands.argument("mensaje", StringArgumentType.greedyString()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         String msg = StringArgumentType.getString(c, "mensaje");

         try {
            TeamManager.getInstance().sendTeamChat(p, msg);
            return 1;
         } catch (Exception e) {
            ((CommandSourceStack)c.getSource()).sendFailure(Component.literal(e.getMessage()));
            return 0;
         }
      })));
   }

   private static int showDefaultInfo(CommandSourceStack source) {
      ServerPlayer p = source.getPlayer();
      if (p != null) {
         Team t = TeamManager.getInstance().getTeamByPlayer(p.getUUID());
         if (t != null) {
            showTeamInfo(source, t);
            return 1;
         }
      }

      return showHelp(source);
   }

   private static void showTeamInfo(CommandSourceStack source, Team team) {
      MinecraftServer server = source.getServer();
      String leaderName = TeamManager.getInstance().getPlayerName(team.getLeader());
      MutableComponent box = Component.literal("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
         .withStyle(ChatFormatting.GOLD)
         .append(Component.literal("INFORMACIÓN DEL EQUIPO\n").withStyle(new ChatFormatting[]{ChatFormatting.YELLOW, ChatFormatting.BOLD}))
         .append(Component.literal("Nombre: ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal("[" + team.getName() + "]\n").withStyle(s -> s.withColor(P.textColor(team.getColor())).withBold(true)))
         .append(Component.literal("Color: ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(team.getColor().name().toLowerCase() + "\n").withStyle(s -> s.withColor(P.textColor(team.getColor()))))
         .append(Component.literal("Líder: ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(leaderName + "\n").withStyle(ChatFormatting.GOLD))
         .append(Component.literal("Miembros (" + team.getMembers().size() + "):\n").withStyle(ChatFormatting.GRAY));

      for (UUID memberUuid : team.getMembers().stream().sorted(Comparator.comparingInt((UUID id) -> team.getRank(id).priority).reversed()).toList()) {
         boolean isOnline = server != null && server.getPlayerList().getPlayer(memberUuid) != null;
         String memberName = TeamManager.getInstance().getPlayerName(memberUuid);
         boolean isLeader = team.isLeader(memberUuid);
         box.append(Component.literal(" • ").withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.literal(memberName).withStyle(isOnline ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY))
            .append(Component.literal(" [" + team.getRank(memberUuid).label + "]").withStyle(ChatFormatting.GOLD))
            .append(Component.literal(isOnline ? " (En línea)" : " (Desconectado)").withStyle(ChatFormatting.GRAY))
            .append(Component.literal("\n"));
      }

      box.append(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n").withStyle(ChatFormatting.GOLD));
      source.sendSuccess(() -> box, false);
   }

   private static int showHelp(CommandSourceStack source) {
      MutableComponent help = Component.literal("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
         .withStyle(ChatFormatting.GOLD)
         .append(Component.literal("COMANDOS DE EQUIPO (/equipo):\n").withStyle(new ChatFormatting[]{ChatFormatting.YELLOW, ChatFormatting.BOLD}))
         .append(Component.literal(" • /equipo crear <nombre>").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Crea un equipo nuevo\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo invitar <jugador>").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Invita a un jugador a tu equipo\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo aceptar [nombre]").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Acepta una invitación de equipo\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo rechazar [nombre]").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Rechaza una invitación\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo chat <mensaje>").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Chat privado de tu equipo\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /ec <mensaje>").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Acceso rápido al chat de equipo\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo salir").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Abandoná tu equipo actual\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo expulsar <jugador>").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Expulsa a un miembro de rango inferior (líder o colíder)\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo rango <jugador> <colider|oficial|miembro>").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Asigna un rango inferior al tuyo\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo transferir <jugador>").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Transfiere el liderazgo (solo líder)\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo color <color>").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Cambia el color del equipo (solo líder)\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo disolver").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Disuelve el equipo (solo líder)\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo info [nombre]").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Muestra detalles de un equipo\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" • /equipo lista").withStyle(ChatFormatting.YELLOW))
         .append(Component.literal(" - Lista todos los equipos\n").withStyle(ChatFormatting.WHITE))
         .append(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n").withStyle(ChatFormatting.GOLD));
      source.sendSuccess(() -> help, false);
      return 1;
   }
}
