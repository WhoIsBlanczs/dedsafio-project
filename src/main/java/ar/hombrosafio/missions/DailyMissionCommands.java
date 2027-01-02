package ar.hombrosafio.missions;

import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.handbook.HandbookNetwork;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import ar.hombrosafio.missions.DailyMissionData.Requirement;
import ar.hombrosafio.missions.MissionAdmin.Result;
import ar.hombrosafio.missions.MissionGoals.Kind;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

public final class DailyMissionCommands {
   static void register() {
      ((net.minecraft.server.level.ServerLevel)CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, environment) -> {
               LiteralArgumentBuilder<CommandSourceStack> create = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("crear")
                  .then(
                     Commands.argument("mision", IntegerArgumentType.integer(1, 100000))
                        .then(
                           Commands.argument("titulo", StringArgumentType.greedyString())
                              .executes(
                                 c -> {
                                    int number = IntegerArgumentType.getInteger(c, "mision");
                                    Result r = MissionAdmin.create(
                                       ((CommandSourceStack)c.getSource()).getServer(), number, StringArgumentType.getString(c, "titulo"), false
                                    );
                                    return say(
                                       (CommandSourceStack)c.getSource(),
                                       r.ok()
                                          ? r.message()
                                             + " Añadí objetivos con /misiones admin pedir "
                                             + number
                                             + " <tipo> …, o abrí el menú con /misiones admin."
                                          : r.message()
                                    );
                                 }
                              )
                        )
                  );
               LiteralArgumentBuilder<CommandSourceStack> admin = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                 "admin"
                                                                              )
                                                                              .requires(DailyMissionCommands::canManage))
                                                                           .executes(
                                                                              c -> {
                                                                                 ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayer();
                                                                                 return player != null && MissionAdmin.open(player, "")
                                                                                    ? 1
                                                                                    : say(
                                                                                       (CommandSourceStack)c.getSource(),
                                                                                       "Comandos: crear, crear_secundaria, fichas, pedir, quitar, renombrar, duplicar, eliminar, publicar, activar, desactivar, listar, borrador, entregas, reponer. Con el mod actualizado, /misiones admin abre el menú."
                                                                                    );
                                                                              }
                                                                           ))
                                                                        .then(create))
                                                                     .then(
                                                                        Commands.literal("crear_secundaria")
                                                                           .then(
                                                                              Commands.argument("mision", IntegerArgumentType.integer(1, 100000))
                                                                                 .then(
                                                                                    Commands.argument("titulo", StringArgumentType.greedyString())
                                                                                       .executes(
                                                                                          c -> {
                                                                                             int number = IntegerArgumentType.getInteger(c, "mision");
                                                                                             Result r = MissionAdmin.create(
                                                                                                ((CommandSourceStack)c.getSource()).getServer(),
                                                                                                number,
                                                                                                StringArgumentType.getString(c, "titulo"),
                                                                                                false,
                                                                                                true
                                                                                             );
                                                                                             return r.ok()
                                                                                                ? say(
                                                                                                   (CommandSourceStack)c.getSource(),
                                                                                                   r.message()
                                                                                                      + " Usá /misiones admin fichas "
                                                                                                      + number
                                                                                                      + " <cantidad> (por ejemplo: 2 verdes 50 azules)."
                                                                                                )
                                                                                                : result((CommandSourceStack)c.getSource(), r);
                                                                                          }
                                                                                       )
                                                                                 )
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     Commands.literal("fichas")
                                                                        .then(
                                                                           number()
                                                                              .then(
                                                                                 Commands.argument("cantidad", StringArgumentType.greedyString())
                                                                                    .executes(
                                                                                       c -> {
                                                                                          long chips;
                                                                                          try {
                                                                                             chips = SecondaryMissions.parse(
                                                                                                StringArgumentType.getString(c, "cantidad")
                                                                                             );
                                                                                          } catch (IllegalArgumentException e) {
                                                                                             return result(
                                                                                                (CommandSourceStack)c.getSource(),
                                                                                                new Result(false, e.getMessage())
                                                                                             );
                                                                                          }

                                                                                          return result(
                                                                                             (CommandSourceStack)c.getSource(),
                                                                                             MissionAdmin.setChips(
                                                                                                ((CommandSourceStack)c.getSource()).getServer(),
                                                                                                mission(c),
                                                                                                chips
                                                                                             )
                                                                                          );
                                                                                       }
                                                                                    )
                                                                              )
                                                                        )
                                                                  ))
                                                               .then(Commands.literal("preparar").redirect(create.build())))
                                                            .then(pedir(registry)))
                                                         .then(quitar(registry)))
                                                      .then(
                                                         Commands.literal("renombrar")
                                                            .then(
                                                               number()
                                                                  .then(
                                                                     Commands.argument("titulo", StringArgumentType.greedyString())
                                                                        .executes(
                                                                           c -> result(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              MissionAdmin.rename(
                                                                                 ((CommandSourceStack)c.getSource()).getServer(),
                                                                                 mission(c),
                                                                                 StringArgumentType.getString(c, "titulo")
                                                                              )
                                                                           )
                                                                        )
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("duplicar")
                                                         .then(
                                                            number()
                                                               .executes(
                                                                  c -> result(
                                                                     (CommandSourceStack)c.getSource(),
                                                                     MissionAdmin.duplicate(((CommandSourceStack)c.getSource()).getServer(), mission(c))
                                                                  )
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   Commands.literal("eliminar")
                                                      .then(
                                                         number()
                                                            .executes(
                                                               c -> result(
                                                                  (CommandSourceStack)c.getSource(),
                                                                  MissionAdmin.delete(((CommandSourceStack)c.getSource()).getServer(), mission(c))
                                                               )
                                                            )
                                                      )
                                                ))
                                             .then(
                                                Commands.literal("listar")
                                                   .executes(
                                                      c -> {
                                                         DailyMissionData data = DailyMissionData.get(((CommandSourceStack)c.getSource()).getServer());
                                                         List<Mission> all = Stream.concat(data.drafts.values().stream(), data.missions.values().stream())
                                                            .sorted(Comparator.comparingInt(Mission::day))
                                                            .toList();
                                                         return all.isEmpty()
                                                            ? say((CommandSourceStack)c.getSource(), "Todavía no hay misiones.")
                                                            : say(
                                                               (CommandSourceStack)c.getSource(),
                                                               (String)all.stream()
                                                                  .map(
                                                                     m -> "#"
                                                                        + m.day()
                                                                        + " · "
                                                                        + m.title()
                                                                        + " · "
                                                                        + (MissionAdmin.isDraft(data, m) ? "Borrador" : (m.active() ? "Activa" : "Inactiva"))
                                                                        + " · "
                                                                        + (m.manual() ? "evento" : m.items().size() + " objetivo(s)")
                                                                        + (
                                                                           m.secondary()
                                                                              ? " · secundaria, paga "
                                                                                 + (m.chips() > 0L ? AuctionMoney.format(m.chips()) : "sin fichas")
                                                                              : " · principal"
                                                                        )
                                                                  )
                                                                  .collect(Collectors.joining("\n"))
                                                            );
                                                      }
                                                   )
                                             ))
                                          .then(
                                             Commands.literal("borrador")
                                                .then(
                                                   number()
                                                      .executes(
                                                         c -> {
                                                            Mission m = MissionAdmin.find(
                                                               DailyMissionData.get(((CommandSourceStack)c.getSource()).getServer()), mission(c)
                                                            );
                                                            if (m == null) {
                                                               return say((CommandSourceStack)c.getSource(), "No existe esa misión.");
                                                            }

                                                            MutableComponent text = Component.literal(
                                                               "#"
                                                                  + m.day()
                                                                  + " · "
                                                                  + m.title()
                                                                  + (
                                                                     m.secondary()
                                                                        ? " · secundaria, paga "
                                                                           + (m.chips() > 0L ? AuctionMoney.format(m.chips()) : "sin fichas todavía")
                                                                        : ""
                                                                  )
                                                            );

                                                            for (int i = 0; i < m.items().size(); i++) {
                                                               Requirement g = (Requirement)m.items().get(i);
                                                               text.append(Component.literal("\n" + (i + 1) + ". "))
                                                                  .append(MissionGoals.label(g))
                                                                  .append(Component.literal(" × " + g.count()));
                                                            }

                                                            if (m.items().isEmpty()) {
                                                               text.append(
                                                                  Component.literal(
                                                                     m.manual()
                                                                        ? "\nMisión de evento: se otorga con /misiones admin otorgar."
                                                                        : "\nSin objetivos todavía."
                                                                  )
                                                               );
                                                            }

                                                            ((CommandSourceStack)c.getSource()).sendSuccess(() -> text, false);
                                                            return 1;
                                                         }
                                                      )
                                                )
                                          ))
                                       .then(
                                          Commands.literal("publicar")
                                             .then(
                                                number()
                                                   .executes(
                                                      c -> result(
                                                         (CommandSourceStack)c.getSource(),
                                                         MissionAdmin.publish(((CommandSourceStack)c.getSource()).getServer(), mission(c))
                                                      )
                                                   )
                                             )
                                       ))
                                    .then(
                                       Commands.literal("activar")
                                          .then(
                                             number()
                                                .executes(
                                                   c -> result(
                                                      (CommandSourceStack)c.getSource(),
                                                      MissionAdmin.setActive(((CommandSourceStack)c.getSource()).getServer(), mission(c), true)
                                                   )
                                                )
                                          )
                                    ))
                                 .then(
                                    Commands.literal("desactivar")
                                       .then(
                                          number()
                                             .executes(
                                                c -> result(
                                                   (CommandSourceStack)c.getSource(),
                                                   MissionAdmin.setActive(((CommandSourceStack)c.getSource()).getServer(), mission(c), false)
                                                )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("pausar")
                                    .then(
                                       number()
                                          .executes(
                                             c -> result(
                                                (CommandSourceStack)c.getSource(),
                                                MissionAdmin.setActive(((CommandSourceStack)c.getSource()).getServer(), mission(c), false)
                                             )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("reanudar")
                                 .then(
                                    number()
                                       .executes(
                                          c -> result(
                                             (CommandSourceStack)c.getSource(),
                                             MissionAdmin.setActive(((CommandSourceStack)c.getSource()).getServer(), mission(c), true)
                                          )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("entregas")
                              .then(
                                 number()
                                    .executes(
                                       c -> {
                                          DailyMissionData data = DailyMissionData.get(((CommandSourceStack)c.getSource()).getServer());
                                          Mission m = data.forNumber(mission(c));
                                          if (m == null) {
                                             return say((CommandSourceStack)c.getSource(), "No existe esa misión publicada.");
                                          }

                                          long earned = data.claims.values().stream().filter(v -> v.mission().equals(m.id())).count();
                                          long submitted = data.claims.values().stream().filter(v -> v.mission().equals(m.id()) && v.submitted()).count();
                                          return m.secondary()
                                             ? say(
                                                (CommandSourceStack)c.getSource(),
                                                m.title() + ": " + earned + " la completaron; " + submitted + " cobraron sus fichas."
                                             )
                                             : say(
                                                (CommandSourceStack)c.getSource(),
                                                m.title() + ": " + earned + " consiguieron los objetivos; " + submitted + " entregaron la ficha."
                                             );
                                       }
                                    )
                              )
                        ))
                     .then(Commands.literal("reponer").then(number().then(Commands.argument("jugador", EntityArgument.player()).executes(c -> {
                        ServerPlayer player = EntityArgument.getPlayer(c, "jugador");
                        DailyMissionData data = DailyMissionData.get(((CommandSourceStack)c.getSource()).getServer());
                        if (Gulag.temporaryInventory(player)) {
                           return say((CommandSourceStack)c.getSource(), "Reponé la ficha cuando el jugador haya regresado del evento.");
                        }

                        Mission m = data.forNumber(mission(c));
                        if (m == null) {
                           return say((CommandSourceStack)c.getSource(), "No existe esa misión publicada.");
                        }

                        if (m.secondary()) {
                           return say(
                              (CommandSourceStack)c.getSource(), "Las secundarias no tienen ficha: sus fichas del casino se acreditan solas en el banco."
                           );
                        }

                        Claim claim = (Claim)data.claims.get(DailyMissionData.key(m.date(), player.getUUID().toString()));
                        if (claim == null || !claim.mission().equals(m.id()) || !claim.issued() || claim.submitted()) {
                           return say((CommandSourceStack)c.getSource(), "Ese jugador no tiene una ficha pendiente de esta misión.");
                        }

                        if (player.getInventory().getFreeSlot() < 0) {
                           return say((CommandSourceStack)c.getSource(), "El jugador necesita un espacio libre en su inventario.");
                        }

                        player.getInventory().add(DailyMissions.token(player, m, claim));
                        player.containerMenu.broadcastChanges();
                        return say((CommandSourceStack)c.getSource(), "Ficha repuesta de " + m.title() + ". Sigue admitiendo una sola entrega por jugador.");
                     })))))
                  .then(
                     Commands.literal("probar_animacion")
                        .executes(
                           c -> {
                              ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              ServerLevel level = player.level());
                              BlockPos center = player.blockPosition();
                              BlockPos best = null;
                              double bestDist = Double.MAX_VALUE;

                              for (int dx = -12; dx <= 12; dx++) {
                                 for (int dy = -6; dy <= 6; dy++) {
                                    for (int dz = -12; dz <= 12; dz++) {
                                       BlockPos candidate = center.offset(dx, dy, dz);
                                       if (MissionPedestalBlock.isBase(level.getBlockState(candidate))) {
                                          double d = candidate.distSqr(center);
                                          if (d < bestDist) {
                                             bestDist = d;
                                             best = candidate;
                                          }
                                       }
                                    }
                                 }
                              }

                              BlockPos targetPos = best != null ? best : center;
                              DailyMissions.broadcastAnimation(level, targetPos);
                              return say(
                                 (CommandSourceStack)c.getSource(),
                                 best != null
                                    ? "Reproduciendo animación del pedestal en (" + targetPos.getX() + ", " + targetPos.getY() + ", " + targetPos.getZ() + ")."
                                    : "Sin pedestal cerca (12 bloques); reproduciendo animación de prueba en tu posición."
                              );
                           }
                        )
                  );
               LiteralCommandNode<CommandSourceStack> root = dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("misiones").executes(c -> {
                     ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     if (!HandbookNetwork.open(player)) {
                        DailyMissions.status(player);
                     }

                     return 1;
                  })).then(admin)
               );
               dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mision").executes(root.getCommand())).redirect(root));
               dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mision_diaria").executes(root.getCommand())).redirect(root)
               );
            }
         );
   }

   private static ArgumentBuilder<CommandSourceStack, ?> pedir(CommandBuildContext registry) {
      RequiredArgumentBuilder<CommandSourceStack, Integer> n = number();
      n.then(Commands.argument("item", ItemArgument.item(registry)).then(amount(Kind.ITEM, c -> itemId(c))));
      n.then(Commands.literal("objeto").then(Commands.argument("item", ItemArgument.item(registry)).then(amount(Kind.ITEM, c -> itemId(c)))));
      n.then(
         Commands.literal("matar")
            .then(
               Commands.argument("mob", ResourceArgument.resource(registry, Registries.ENTITY_TYPE))
                  .then(amount(Kind.KILL, c -> ResourceArgument.getResource(c, "mob", Registries.ENTITY_TYPE).key().location().toString()))
            )
      );
      n.then(Commands.literal("matar_cualquiera").then(amount(Kind.KILL, c -> "*")));
      n.then(
         Commands.literal("minar")
            .then(
               Commands.argument("bloque", ResourceArgument.resource(registry, Registries.BLOCK))
                  .then(amount(Kind.MINE, c -> ResourceArgument.getResource(c, "bloque", Registries.BLOCK).key().location().toString()))
            )
      );
      n.then(Commands.literal("craftear").then(Commands.argument("item", ItemArgument.item(registry)).then(amount(Kind.CRAFT, c -> itemId(c)))));
      n.then(Commands.literal("pescar").then(amount(Kind.FISH, c -> "")));
      n.then(Commands.literal("criar").then(amount(Kind.BREED, c -> "")));
      n.then(
         Commands.literal("visitar")
            .then(
               Commands.argument("mundo", DimensionArgument.dimension())
                  .executes(
                     c -> result(
                        (CommandSourceStack)c.getSource(),
                        MissionAdmin.addGoal(
                           ((CommandSourceStack)c.getSource()).getServer(),
                           mission(c),
                           Kind.VISIT,
                           DimensionArgument.getDimension(c, "mundo").dimension().location().toString(),
                           1
                        )
                     )
                  )
            )
      );
      return Commands.literal("pedir").then(n);
   }

   private static ArgumentBuilder<CommandSourceStack, ?> amount(Kind kind, DailyMissionCommands.Target target) {
      return Commands.argument("cantidad", IntegerArgumentType.integer(1, kind.max))
         .executes(
            c -> result(
               (CommandSourceStack)c.getSource(),
               MissionAdmin.addGoal(
                  ((CommandSourceStack)c.getSource()).getServer(), mission(c), kind, target.read(c), IntegerArgumentType.getInteger(c, "cantidad")
               )
            )
         );
   }

   private static ArgumentBuilder<CommandSourceStack, ?> quitar(CommandBuildContext registry) {
      return Commands.literal("quitar")
         .then(
            ((RequiredArgumentBuilder)number()
                  .then(
                     Commands.literal("objetivo")
                        .then(
                           Commands.argument("posicion", IntegerArgumentType.integer(1, 32))
                              .executes(
                                 c -> result(
                                    (CommandSourceStack)c.getSource(),
                                    MissionAdmin.removeGoal(
                                       ((CommandSourceStack)c.getSource()).getServer(), mission(c), IntegerArgumentType.getInteger(c, "posicion") - 1
                                    )
                                 )
                              )
                        )
                  ))
               .then(
                  Commands.argument("item", ItemArgument.item(registry))
                     .executes(
                        c -> result(
                           (CommandSourceStack)c.getSource(),
                           MissionAdmin.removeGoal(((CommandSourceStack)c.getSource()).getServer(), mission(c), Kind.ITEM, itemId(c))
                        )
                     )
               )
         );
   }

   private static String itemId(CommandContext<CommandSourceStack> c) {
      return BuiltInRegistries.ITEM.getKey((Item)ItemArgument.getItem(c, "item").item().value()).toString();
   }

   private static RequiredArgumentBuilder<CommandSourceStack, Integer> number() {
      return Commands.argument("mision", IntegerArgumentType.integer(1, 100000));
   }

   private static int mission(CommandContext<CommandSourceStack> c) {
      return IntegerArgumentType.getInteger(c, "mision");
   }

   private static boolean canManage(CommandSourceStack source) {
      return ModeratorAccess.admin(source);
   }

   private static int result(CommandSourceStack source, Result r) {
      source.sendSuccess(() -> Component.literal((r.ok() ? "" : "§c") + r.message()), false);
      return r.ok() ? 1 : 0;
   }

   private static int say(CommandSourceStack source, String message) {
      source.sendSuccess(() -> Component.literal(message), false);
      return 1;
   }

   private interface Target {
      String read(CommandContext<CommandSourceStack> var1) throws CommandSyntaxException;
   }
}
