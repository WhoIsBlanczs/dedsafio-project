package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class GulagCommands {
   private static int run(CommandSourceStack s, GulagCommands.Action action) {
      try {
         String result = action.run();
         s.sendSuccess(() -> Component.literal(result), false);
         return 1;
      } catch (Exception e) {
         s.sendFailure(Component.literal(e.getMessage() == null ? "No se pudo completar la operación del gulag." : e.getMessage()));
         return 0;
      }
   }

   private static boolean admin(CommandSourceStack s) {
      return s.getEntity() instanceof ServerPlayer p
         ? P.permissions(s).hasPermission(Permissions.COMMANDS_GAMEMASTER) && AuthManager.getInstance().isAuthenticated(p)
         : AuthManager.isConsoleSource(s);
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                        "gulag"
                                                                     )
                                                                     .requires(var0x -> true))
                                                                  .executes(c -> run((CommandSourceStack)c.getSource(), Gulag::status)))
                                                               .then(
                                                                  Commands.literal("ayuda")
                                                                     .executes(
                                                                        c -> run(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           () -> "/gulag apostar <nick> <azules> · /gulag apuestas\nPilares: /gulag pilares nuevo|evento · /gulag pilares mapa <mapa> · /gulag abrir · /gulag pilares iniciar <rondas> <ganadores> [segundos]\nFundición: /gulag fundicion nuevo|evento · /gulag abrir · /gulag fundicion iniciar <ganadores> [segundos]\nPapa Caliente: /gulag papa nuevo|evento · /gulag abrir · /gulag papa iniciar <ganadores> [segundos]\nCarrera de naves: /gulag carrera nuevo|evento · /gulag abrir · /gulag carrera iniciar <ganadores> [vueltas]\nDuelo Orbital (0G): /gulag deathmatch nuevo|evento · /gulag deathmatch mapa tierra|gleba|thalassa · /gulag abrir · /gulag deathmatch iniciar <ganadores> [segundos] [bajas]\nPisos: /gulag pisos nuevo|evento · /gulag abrir · /gulag pisos iniciar <segundos> <ganadores>\nAdmin: /gulag nuevo (resurrección) · /gulag evento (todos, premios manuales) · /gulag participantes agregar|quitar <nick> · /gulag abrir · /gulag iniciar <colas> <segundos> <ganadores> · /gulag finalizar <ganadores> · /gulag cancelar"
                                                                        )
                                                                     )
                                                               ))
                                                            .then(Commands.literal("provocar").executes(c -> {
                                                               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                               return Gulag.provoke(p) ? 1 : 0;
                                                            })))
                                                         .then(Commands.literal("estado").executes(c -> run((CommandSourceStack)c.getSource(), Gulag::status))))
                                                      .then(
                                                         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                           "fundicion"
                                                                        )
                                                                        .requires(GulagCommands::admin))
                                                                     .executes(
                                                                        c -> run(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           () -> "/gulag fundicion nuevo|evento · /gulag abrir · /gulag fundicion iniciar <ganadores> [segundos por oleada: 10–60]"
                                                                        )
                                                                     ))
                                                                  .then(Commands.literal("nuevo").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                     Gulag.newFoundry(false);
                                                                     return "La fundición preparada para muertos; podés agregar personas.";
                                                                  }))))
                                                               .then(Commands.literal("evento").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                  Gulag.newFoundry(true);
                                                                  return "La fundición preparada para todos. Premios manuales.";
                                                               }))))
                                                            .then(
                                                               Commands.literal("iniciar")
                                                                  .then(
                                                                     ((RequiredArgumentBuilder)Commands.argument(
                                                                              "ganadores", IntegerArgumentType.integer(1, 215)
                                                                           )
                                                                           .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                              Gulag.startFoundry(IntegerArgumentType.getInteger(c, "ganadores"), 20);
                                                                              return "La fundición iniciada.";
                                                                           })))
                                                                        .then(
                                                                           Commands.argument("segundos", IntegerArgumentType.integer(10, 60))
                                                                              .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                                 Gulag.startFoundry(
                                                                                    IntegerArgumentType.getInteger(c, "ganadores"),
                                                                                    IntegerArgumentType.getInteger(c, "segundos")
                                                                                 );
                                                                                 return "La fundición iniciada.";
                                                                              }))
                                                                        )
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                        "papa"
                                                                     )
                                                                     .requires(GulagCommands::admin))
                                                                  .executes(
                                                                     c -> run(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        () -> "/gulag papa nuevo|evento · /gulag abrir · /gulag papa iniciar <ganadores> [segundos de la primera mecha: 15–60]"
                                                                     )
                                                                  ))
                                                               .then(Commands.literal("nuevo").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                  Gulag.newPotato(false);
                                                                  return "Papa Caliente preparada para muertos; podés agregar personas.";
                                                               }))))
                                                            .then(Commands.literal("evento").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                               Gulag.newPotato(true);
                                                               return "Papa Caliente preparada para todos. Premios manuales.";
                                                            }))))
                                                         .then(
                                                            Commands.literal("iniciar")
                                                               .then(
                                                                  ((RequiredArgumentBuilder)Commands.argument("ganadores", IntegerArgumentType.integer(1, 215))
                                                                        .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                           Gulag.startPotato(IntegerArgumentType.getInteger(c, "ganadores"), 30);
                                                                           return "Papa Caliente iniciada.";
                                                                        })))
                                                                     .then(
                                                                        Commands.argument("segundos", IntegerArgumentType.integer(15, 60))
                                                                           .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                              Gulag.startPotato(
                                                                                 IntegerArgumentType.getInteger(c, "ganadores"),
                                                                                 IntegerArgumentType.getInteger(c, "segundos")
                                                                              );
                                                                              return "Papa Caliente iniciada.";
                                                                           }))
                                                                     )
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                        "carrera"
                                                                     )
                                                                     .requires(GulagCommands::admin))
                                                                  .executes(
                                                                     c -> run(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        () -> "/gulag carrera nuevo|evento · /gulag abrir · /gulag carrera iniciar <ganadores> [vueltas: 1–10, 3 si no se indica]"
                                                                     )
                                                                  ))
                                                               .then(Commands.literal("nuevo").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                  Gulag.newRace(false);
                                                                  return "Carrera de naves preparada para muertos; podés agregar personas.";
                                                               }))))
                                                            .then(Commands.literal("evento").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                               Gulag.newRace(true);
                                                               return "Carrera de naves preparada para todos. Premios manuales.";
                                                            }))))
                                                         .then(
                                                            Commands.literal("iniciar")
                                                               .then(
                                                                  ((RequiredArgumentBuilder)Commands.argument("ganadores", IntegerArgumentType.integer(1, 59))
                                                                        .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                           Gulag.startRace(IntegerArgumentType.getInteger(c, "ganadores"), 3);
                                                                           return "Carrera de naves iniciada: cinco segundos para la largada.";
                                                                        })))
                                                                     .then(
                                                                        Commands.argument("vueltas", IntegerArgumentType.integer(1, 10))
                                                                           .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                              Gulag.startRace(
                                                                                 IntegerArgumentType.getInteger(c, "ganadores"),
                                                                                 IntegerArgumentType.getInteger(c, "vueltas")
                                                                              );
                                                                              return "Carrera de naves iniciada: cinco segundos para la largada.";
                                                                           }))
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                           "larga"
                                                                        )
                                                                        .executes(
                                                                           c -> run(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              () -> "/gulag carrera larga nuevo|evento · /gulag carrera larga mapa tierra|gleba|thalassa · /gulag abrir · /gulag carrera larga iniciar <ganadores> [vueltas: 1–5, 2 si no se indica]"
                                                                           )
                                                                        ))
                                                                     .then(
                                                                        Commands.literal("nuevo")
                                                                           .executes(
                                                                              c -> run(
                                                                                 (CommandSourceStack)c.getSource(),
                                                                                 () -> {
                                                                                    Gulag.newLongRace(false);
                                                                                    return "Carrera larga (Gran Premio Orbital) preparada para muertos, en el espacio "
                                                                                       + Gulag.longRaceMapLabel()
                                                                                       + ". Podés cambiar el mapa con /gulag carrera larga mapa.";
                                                                                 }
                                                                              )
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     Commands.literal("evento")
                                                                        .executes(
                                                                           c -> run(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              () -> {
                                                                                 Gulag.newLongRace(true);
                                                                                 return "Carrera larga (Gran Premio Orbital) preparada para todos, en el espacio "
                                                                                    + Gulag.longRaceMapLabel()
                                                                                    + ". Premios manuales. Podés cambiar el mapa con /gulag carrera larga mapa.";
                                                                              }
                                                                           )
                                                                        )
                                                                  ))
                                                               .then(
                                                                  Commands.literal("mapa")
                                                                     .then(Commands.argument("mapa", StringArgumentType.word()).suggests((c, b) -> {
                                                                        Gulag.LONG_RACE_MAPS.keySet().forEach(b::suggest);
                                                                        return b.buildFuture();
                                                                     }).executes(
                                                                        c -> run(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           () -> Gulag.longRaceMap(StringArgumentType.getString(c, "mapa"))
                                                                        )
                                                                     ))
                                                               ))
                                                            .then(
                                                               Commands.literal("iniciar")
                                                                  .then(
                                                                     ((RequiredArgumentBuilder)Commands.argument(
                                                                              "ganadores", IntegerArgumentType.integer(1, 59)
                                                                           )
                                                                           .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                              Gulag.startLongRace(IntegerArgumentType.getInteger(c, "ganadores"), 2);
                                                                              return "Carrera larga iniciada: cinco segundos para la largada.";
                                                                           })))
                                                                        .then(
                                                                           Commands.argument("vueltas", IntegerArgumentType.integer(1, 5))
                                                                              .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                                 Gulag.startLongRace(
                                                                                    IntegerArgumentType.getInteger(c, "ganadores"),
                                                                                    IntegerArgumentType.getInteger(c, "vueltas")
                                                                                 );
                                                                                 return "Carrera larga iniciada: cinco segundos para la largada.";
                                                                              }))
                                                                        )
                                                                  )
                                                            )
                                                      )
                                                ))
                                             .then(
                                                ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                  "pisos"
                                                               )
                                                               .requires(GulagCommands::admin))
                                                            .executes(
                                                               c -> run(
                                                                  (CommandSourceStack)c.getSource(),
                                                                  () -> "/gulag pisos nuevo (muertos) o /gulag pisos evento (todos) · /gulag abrir · /gulag pisos iniciar <segundos> <ganadores>"
                                                               )
                                                            ))
                                                         .then(Commands.literal("nuevo").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                            Gulag.newFloors(false);
                                                            return "Piso en caída preparado. Muertos inscriptos automáticamente; podés agregar otras personas.";
                                                         }))))
                                                      .then(Commands.literal("evento").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                         Gulag.newFloors(true);
                                                         return "Evento Piso en caída preparado para todos los conectados. Premios manuales, sin resurrecciones.";
                                                      }))))
                                                   .then(
                                                      Commands.literal("iniciar")
                                                         .then(
                                                            Commands.argument("segundos", IntegerArgumentType.integer(30, 1800))
                                                               .then(
                                                                  Commands.argument("ganadores", IntegerArgumentType.integer(1, 168))
                                                                     .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                                        Gulag.startFloors(
                                                                           IntegerArgumentType.getInteger(c, "segundos"),
                                                                           IntegerArgumentType.getInteger(c, "ganadores")
                                                                        );
                                                                        return "Todos trasladados: empieza la cuenta regresiva de cinco segundos.";
                                                                     }))
                                                               )
                                                         )
                                                   )
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                  "participantes"
                                                               )
                                                               .requires(GulagCommands::admin))
                                                            .executes(
                                                               c -> run(
                                                                  (CommandSourceStack)c.getSource(),
                                                                  () -> String.join(", ", Gulag.data().entrants.values().stream().map(e -> e.name).toList())
                                                               )
                                                            ))
                                                         .then(
                                                            Commands.literal("sincronizar")
                                                               .executes(
                                                                  c -> run(
                                                                     (CommandSourceStack)c.getSource(),
                                                                     () -> "Participantes agregados: " + Gulag.synchronizeParticipants()
                                                                  )
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.literal("todos")
                                                            .executes(
                                                               c -> run(
                                                                  (CommandSourceStack)c.getSource(),
                                                                  () -> "Conectados agregados, respetando exclusiones: " + Gulag.enrollOnline()
                                                               )
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("agregar")
                                                         .then(
                                                            Commands.argument("nick", StringArgumentType.word())
                                                               .suggests((c, b) -> {
                                                                  Gulag.knownNames().forEach(b::suggest);
                                                                  return b.buildFuture();
                                                               })
                                                               .executes(
                                                                  c -> run(
                                                                     (CommandSourceStack)c.getSource(),
                                                                     () -> "Agregados: "
                                                                        + Gulag.enrollName(StringArgumentType.getString(c, "nick"), true)
                                                                        + ". Se aceptan vivos o muertos, conectados o desconectados."
                                                                  )
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   Commands.literal("quitar")
                                                      .then(
                                                         Commands.argument("nick", StringArgumentType.word())
                                                            .suggests((c, b) -> {
                                                               Gulag.data().entrants.values().forEach(e -> b.suggest(e.name));
                                                               return b.buildFuture();
                                                            })
                                                            .executes(
                                                               c -> run(
                                                                  (CommandSourceStack)c.getSource(),
                                                                  () -> "Quitados: " + Gulag.enrollName(StringArgumentType.getString(c, "nick"), false)
                                                               )
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("abrir").requires(GulagCommands::admin))
                                             .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                                Gulag.open();
                                                return Gulag.status();
                                             }))
                                       ))
                                    .then(
                                       ((LiteralArgumentBuilder)Commands.literal("nuevo").requires(GulagCommands::admin))
                                          .executes(
                                             c -> run(
                                                (CommandSourceStack)c.getSource(),
                                                () -> {
                                                   Gulag.newEdition();
                                                   return "Atrapa la cola preparado: "
                                                      + Gulag.data().entrants.size()
                                                      + " muertos inscriptos automáticamente. Podés agregar cualquier otra cuenta.";
                                                }
                                             )
                                          )
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("evento").requires(GulagCommands::admin))
                                       .executes(
                                          c -> run(
                                             (CommandSourceStack)c.getSource(),
                                             () -> {
                                                Gulag.newEdition(true);
                                                return "Evento de atrapa la cola preparado: "
                                                   + Gulag.data().entrants.size()
                                                   + " conectados inscriptos. Los ganadores se anuncian y el administrador entrega los premios; este modo no otorga resurrecciones.";
                                             }
                                          )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("iniciar").requires(GulagCommands::admin))
                                    .then(
                                       Commands.argument("colas", IntegerArgumentType.integer(1, 999))
                                          .then(
                                             Commands.argument("segundos", IntegerArgumentType.integer(10, 7200))
                                                .then(
                                                   Commands.argument("ganadores", IntegerArgumentType.integer(1, 1000))
                                                      .executes(
                                                         c -> run(
                                                            (CommandSourceStack)c.getSource(),
                                                            () -> {
                                                               Gulag.startTails(
                                                                  IntegerArgumentType.getInteger(c, "colas"),
                                                                  IntegerArgumentType.getInteger(c, "segundos"),
                                                                  IntegerArgumentType.getInteger(c, "ganadores")
                                                               );
                                                               return "Partida iniciada; las apuestas están cerradas.";
                                                            }
                                                         )
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("apostar")
                                 .then(
                                    Commands.argument("participante", StringArgumentType.word())
                                       .suggests((c, b) -> {
                                          Gulag.data().entrants.values().forEach(e -> b.suggest(e.name));
                                          return b.buildFuture();
                                       })
                                       .then(
                                          Commands.argument("azules", LongArgumentType.longArg(1L, 1000000000L))
                                             .executes(
                                                c -> run(
                                                   (CommandSourceStack)c.getSource(),
                                                   () -> {
                                                      GulagBets.bet(
                                                         ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                                         StringArgumentType.getString(c, "participante"),
                                                         LongArgumentType.getLong(c, "azules")
                                                      );
                                                      return "Apuesta registrada y descontada del cajero.";
                                                   }
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(Commands.literal("apuestas").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           p.sendSystemMessage(GulagBets.info(p));
                           return "1 verde = 100 azules · 1 roja = 10.000 azules. Las naranjas no se usan.";
                        }))))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("arenas").requires(GulagCommands::admin))
                           .executes(c -> run((CommandSourceStack)c.getSource(), () -> String.join(", ", Gulag.arenaNames())))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ronda")
                              .requires(
                                 s -> admin(s)
                                    && !Gulag.data().tailTag
                                    && !Gulag.data().collapse
                                    && !Gulag.data().foundry
                                    && !Gulag.data().potato
                                    && !Gulag.data().race
                                    && !Gulag.data().longRace
                                    && !Gulag.data().deathmatch
                                    && !Gulag.data().pillars
                                    && !Gulag.data().buildBattle
                              ))
                           .then(Commands.literal("detener").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                              Gulag.endRound(false);
                              return "Ronda detenida, sin bonus; se conservan los puntos.";
                           }))))
                        .then(
                           Commands.argument("arena", StringArgumentType.word())
                              .suggests((c, b) -> {
                                 Gulag.arenaNames().forEach(b::suggest);
                                 return b.buildFuture();
                              })
                              .then(
                                 ((RequiredArgumentBuilder)Commands.argument("cazadores", IntegerArgumentType.integer(1, 1000))
                                       .executes(
                                          c -> start(
                                             (CommandSourceStack)c.getSource(),
                                             StringArgumentType.getString(c, "arena"),
                                             IntegerArgumentType.getInteger(c, "cazadores"),
                                             30,
                                             240
                                          )
                                       ))
                                    .then(
                                       Commands.argument("ocultarse", IntegerArgumentType.integer(5, 300))
                                          .then(
                                             Commands.argument("caceria", IntegerArgumentType.integer(10, 3600))
                                                .executes(
                                                   c -> start(
                                                      (CommandSourceStack)c.getSource(),
                                                      StringArgumentType.getString(c, "arena"),
                                                      IntegerArgumentType.getInteger(c, "cazadores"),
                                                      IntegerArgumentType.getInteger(c, "ocultarse"),
                                                      IntegerArgumentType.getInteger(c, "caceria")
                                                   )
                                                )
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("finalizar").requires(GulagCommands::admin))
                     .then(
                        Commands.argument("ganadores", IntegerArgumentType.integer(1, 1000))
                           .executes(
                              c -> run(
                                 (CommandSourceStack)c.getSource(), () -> "Ganadores: " + Gulag.finish(IntegerArgumentType.getInteger(c, "ganadores")).size()
                              )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("cancelar").requires(GulagCommands::admin))
                  .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                     Gulag.cancel();
                     return Gulag.data().publicEvent ? "Evento cancelado." : "Gulag cancelado sin resurrecciones.";
                  }))
            )
      );
      registerPillars(d);
      registerBuildBattle(d);
      registerDeathmatch(d);
   }

   private static void registerDeathmatch(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("gulag")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "deathmatch"
                                 )
                                 .requires(GulagCommands::admin))
                              .executes(
                                 c -> run(
                                    (CommandSourceStack)c.getSource(),
                                    () -> "/gulag deathmatch nuevo|evento · /gulag deathmatch mapa tierra|gleba|thalassa · /gulag abrir · /gulag deathmatch iniciar <ganadores> [segundos: 30–1800] [bajas: 0–100]"
                                 )
                              ))
                           .then(
                              Commands.literal("nuevo")
                                 .executes(
                                    c -> run(
                                       (CommandSourceStack)c.getSource(),
                                       () -> {
                                          Gulag.newDeathmatch(false);
                                          return "Duelo Orbital (deathmatch 0G) preparado para muertos, en el espacio "
                                             + Gulag.deathmatchMapLabel()
                                             + ". Podés cambiar el mapa con /gulag deathmatch mapa.";
                                       }
                                    )
                                 )
                           ))
                        .then(
                           Commands.literal("evento")
                              .executes(
                                 c -> run(
                                    (CommandSourceStack)c.getSource(),
                                    () -> {
                                       Gulag.newDeathmatch(true);
                                       return "Duelo Orbital (deathmatch 0G) preparado para todos, en el espacio "
                                          + Gulag.deathmatchMapLabel()
                                          + ". Premios manuales. Podés cambiar el mapa con /gulag deathmatch mapa.";
                                    }
                                 )
                              )
                        ))
                     .then(Commands.literal("mapa").then(Commands.argument("mapa", StringArgumentType.word()).suggests((c, b) -> {
                        Gulag.LONG_RACE_MAPS.keySet().forEach(b::suggest);
                        return b.buildFuture();
                     }).executes(c -> run((CommandSourceStack)c.getSource(), () -> Gulag.deathmatchMap(StringArgumentType.getString(c, "mapa")))))))
                  .then(
                     Commands.literal("iniciar")
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("ganadores", IntegerArgumentType.integer(1, 59))
                                 .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                    Gulag.startDeathmatch(IntegerArgumentType.getInteger(c, "ganadores"), 300, 0);
                                    return "Duelo Orbital iniciado: cinco segundos para el fuego libre.";
                                 })))
                              .then(
                                 ((RequiredArgumentBuilder)Commands.argument("segundos", IntegerArgumentType.integer(30, 1800))
                                       .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                          Gulag.startDeathmatch(
                                             IntegerArgumentType.getInteger(c, "ganadores"), IntegerArgumentType.getInteger(c, "segundos"), 0
                                          );
                                          return "Duelo Orbital iniciado: cinco segundos para el fuego libre.";
                                       })))
                                    .then(
                                       Commands.argument("objetivo", IntegerArgumentType.integer(0, 100))
                                          .executes(
                                             c -> run(
                                                (CommandSourceStack)c.getSource(),
                                                () -> {
                                                   Gulag.startDeathmatch(
                                                      IntegerArgumentType.getInteger(c, "ganadores"),
                                                      IntegerArgumentType.getInteger(c, "segundos"),
                                                      IntegerArgumentType.getInteger(c, "objetivo")
                                                   );
                                                   return "Duelo Orbital iniciado: cinco segundos para el fuego libre.";
                                                }
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static void registerBuildBattle(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("gulag")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "buildbattle"
                                    )
                                    .executes(
                                       c -> run(
                                          (CommandSourceStack)c.getSource(),
                                          () -> "/gulag buildbattle nuevo|evento · /gulag abrir · /gulag buildbattle iniciar <rondas> <ganadores> <minutos> <tema> · /gulag buildbattle ronda <nuevo tema> · /gulag buildbattle votar <1–5>"
                                       )
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("nuevo").requires(GulagCommands::admin))
                                       .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                          Gulag.newBuildBattle(false);
                                          return "Build Battle preparado para muertos; podés agregar participantes y /gulag abrir.";
                                       }))
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("evento").requires(GulagCommands::admin))
                                    .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                       Gulag.newBuildBattle(true);
                                       return "Build Battle preparado para todos; hasta 64 constructores. Los espectadores también votan.";
                                    }))
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("votacion").requires(GulagCommands::admin))
                                 .then(
                                    Commands.argument("segundos", IntegerArgumentType.integer(5, 60))
                                       .executes(
                                          c -> run((CommandSourceStack)c.getSource(), () -> Gulag.buildVoteTime(IntegerArgumentType.getInteger(c, "segundos")))
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("iniciar").requires(GulagCommands::admin))
                              .then(
                                 Commands.argument("rondas", IntegerArgumentType.integer(1, 20))
                                    .then(
                                       Commands.argument("ganadores", IntegerArgumentType.integer(1, 63))
                                          .then(
                                             Commands.argument("minutos", IntegerArgumentType.integer(1, 30))
                                                .then(
                                                   Commands.argument("tema", StringArgumentType.greedyString())
                                                      .executes(
                                                         c -> run(
                                                            (CommandSourceStack)c.getSource(),
                                                            () -> {
                                                               Gulag.startBuildBattle(
                                                                  IntegerArgumentType.getInteger(c, "rondas"),
                                                                  IntegerArgumentType.getInteger(c, "ganadores"),
                                                                  IntegerArgumentType.getInteger(c, "minutos") * 60,
                                                                  StringArgumentType.getString(c, "tema")
                                                               );
                                                               return "Build Battle iniciado. El reloj empieza cuando estén listas las parcelas.";
                                                            }
                                                         )
                                                      )
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("ronda").requires(GulagCommands::admin))
                           .then(Commands.argument("tema", StringArgumentType.greedyString()).executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                              Gulag.beginBuildBattle(StringArgumentType.getString(c, "tema"));
                              return "Nuevo tema elegido. Preparando la siguiente ronda.";
                           })))
                     ))
                  .then(
                     Commands.literal("votar")
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("puntos", IntegerArgumentType.integer(1, 5))
                                 .executes(
                                    c -> run(
                                       (CommandSourceStack)c.getSource(),
                                       () -> Gulag.voteBuildBattle(
                                          ((CommandSourceStack)c.getSource()).getPlayerOrException(), IntegerArgumentType.getInteger(c, "puntos")
                                       )
                                    )
                                 ))
                              .then(
                                 Commands.argument("ronda", IntegerArgumentType.integer(1, 20))
                                    .then(
                                       Commands.argument("parcela", IntegerArgumentType.integer(0, 63))
                                          .executes(
                                             c -> run(
                                                (CommandSourceStack)c.getSource(),
                                                () -> Gulag.voteBuildBattle(
                                                   ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                                   IntegerArgumentType.getInteger(c, "puntos"),
                                                   IntegerArgumentType.getInteger(c, "ronda"),
                                                   IntegerArgumentType.getInteger(c, "parcela")
                                                )
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static void registerPillars(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("gulag")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "pilares"
                                    )
                                    .requires(GulagCommands::admin))
                                 .executes(
                                    c -> run(
                                       (CommandSourceStack)c.getSource(),
                                       () -> "/gulag pilares nuevo|evento · /gulag pilares mapa vacio|suelo|islas|rotacion · /gulag abrir · /gulag pilares iniciar <rondas> <ganadores> [segundos] · /gulag pilares puntos <kill> <victoria>"
                                    )
                                 ))
                              .then(Commands.literal("nuevo").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                 Gulag.newPillars(false);
                                 return "Pilares preparado para muertos; elegí mapa y abrí el gulag.";
                              }))))
                           .then(Commands.literal("evento").executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                              Gulag.newPillars(true);
                              return "Pilares preparado para todos; máximo 60 jugando por partida.";
                           }))))
                        .then(Commands.literal("mapa").then(Commands.argument("mapa", StringArgumentType.word()).suggests((c, b) -> {
                           List.of("vacio", "suelo", "islas", "rotacion").forEach(b::suggest);
                           return b.buildFuture();
                        }).executes(c -> run((CommandSourceStack)c.getSource(), () -> Gulag.pillarMap(StringArgumentType.getString(c, "mapa")))))))
                     .then(
                        Commands.literal("puntos")
                           .then(
                              Commands.argument("kill", IntegerArgumentType.integer(0, 1000))
                                 .then(
                                    Commands.argument("victoria", IntegerArgumentType.integer(0, 1000))
                                       .executes(
                                          c -> run(
                                             (CommandSourceStack)c.getSource(),
                                             () -> Gulag.pillarPoints(IntegerArgumentType.getInteger(c, "kill"), IntegerArgumentType.getInteger(c, "victoria"))
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("iniciar")
                        .then(
                           Commands.argument("rondas", IntegerArgumentType.integer(1, 20))
                              .then(
                                 ((RequiredArgumentBuilder)Commands.argument("ganadores", IntegerArgumentType.integer(1, 59))
                                       .executes(c -> run((CommandSourceStack)c.getSource(), () -> {
                                          Gulag.startPillars(IntegerArgumentType.getInteger(c, "rondas"), IntegerArgumentType.getInteger(c, "ganadores"), 300);
                                          return "Pilares iniciado; cinco segundos de preparación.";
                                       })))
                                    .then(
                                       Commands.argument("segundos", IntegerArgumentType.integer(30, 1800))
                                          .executes(
                                             c -> run(
                                                (CommandSourceStack)c.getSource(),
                                                () -> {
                                                   Gulag.startPillars(
                                                      IntegerArgumentType.getInteger(c, "rondas"),
                                                      IntegerArgumentType.getInteger(c, "ganadores"),
                                                      IntegerArgumentType.getInteger(c, "segundos")
                                                   );
                                                   return "Pilares iniciado; cinco segundos de preparación.";
                                                }
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static int start(CommandSourceStack s, String name, int hunters, int hide, int hunt) {
      return run(s, () -> {
         Gulag.startRound(name, hunters, hide, hunt);
         return "Ronda iniciada.";
      });
   }

   private interface Action {
      String run() throws Exception;
   }
}
