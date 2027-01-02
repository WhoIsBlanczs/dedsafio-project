package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.HombrosafioCommandAccess;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.jurasico.JurassicZiggurat.Site;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class JurassicCommands {
   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> d.register(
               (LiteralArgumentBuilder)HombrosafioCommandAccess.root()
                  .then(
                     ((LiteralArgumentBuilder)HombrosafioCommandAccess.admin().requires(ModeratorAccess::admin))
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                         "jurasico"
                                                      )
                                                      .then(
                                                         Commands.literal("crear_entrada")
                                                            .executes(
                                                               c -> {
                                                                  ServerPlayer player = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                                  ServerLevel l = ((CommandSourceStack)c.getSource()).getServer().overworld();
                                                                  if (!player.level().dimension().equals(Level.OVERWORLD)) {
                                                                     return fail((CommandSourceStack)c.getSource(), "Este comando se usa en el Overworld.");
                                                                  }

                                                                  int x = player.blockPosition().getX();
                                                                  int z = player.blockPosition().getZ();

                                                                  for (int a = -2; a <= 2; a++) {
                                                                     for (int b = -2; b <= 2; b++) {
                                                                        l.getChunk((x >> 4) + a, (z >> 4) + b);
                                                                     }
                                                                  }

                                                                  int top = JurassicEntrance.surfaceY(l, x, z);
                                                                  int bottom = JurassicEntrance.bottomY(l);
                                                                  P.teleportTo(player, l, x + 22.5, top + 3, z + 0.5, Set.of(), 90.0F, 0.0F, true);
                                                                  JurassicEntrance.carve(l, new BlockPos(x, bottom, z), top);
                                                                  ((CommandSourceStack)c.getSource())
                                                                     .sendSuccess(
                                                                        () -> Component.literal(
                                                                           "Entrada creada en "
                                                                              + x
                                                                              + " "
                                                                              + top
                                                                              + " "
                                                                              + z
                                                                              + ". Bajá por las sogas hasta la niebla."
                                                                        ),
                                                                        true
                                                                     );
                                                                  return 1;
                                                               }
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("arena")
                                                         .executes(
                                                            c -> {
                                                               ServerLevel l = QueenArena.level(((CommandSourceStack)c.getSource()).getServer());
                                                               if (l == null) {
                                                                  return fail((CommandSourceStack)c.getSource(), "La dimensión no está disponible.");
                                                               }

                                                               BlockPos p = QueenArena.center(l);
                                                               ((CommandSourceStack)c.getSource())
                                                                  .sendSuccess(
                                                                     () -> Component.literal(
                                                                        "Arena: "
                                                                           + p.getX()
                                                                           + " "
                                                                           + p.getY()
                                                                           + " "
                                                                           + p.getZ()
                                                                           + " en "
                                                                           + l.dimension().location()
                                                                     ),
                                                                     false
                                                                  );
                                                               return 1;
                                                            }
                                                         )
                                                   ))
                                                .then(
                                                   Commands.literal("zigurat")
                                                      .executes(
                                                         c -> {
                                                            ServerLevel l = QueenArena.level(((CommandSourceStack)c.getSource()).getServer());
                                                            if (l == null) {
                                                               return fail((CommandSourceStack)c.getSource(), "La dimensión no está disponible.");
                                                            }

                                                            BlockPos from = ((CommandSourceStack)c.getSource()).getPlayer() != null
                                                                  && ((CommandSourceStack)c.getSource()).getPlayer().level() == l
                                                               ? ((CommandSourceStack)c.getSource()).getPlayer().blockPosition()
                                                               : BlockPos.ZERO;
                                                            Optional<Site> site = JurassicZiggurat.nearest(l.getSeed(), from.getX(), from.getZ(), 6);
                                                            if (site.isEmpty()) {
                                                               return fail((CommandSourceStack)c.getSource(), "No hay ningún zigurat cerca.");
                                                            }

                                                            Site s = (Site)site.get();
                                                            ((CommandSourceStack)c.getSource())
                                                               .sendSuccess(
                                                                  () -> Component.literal(
                                                                     "Zigurat de las Raíces más cercano: "
                                                                        + s.x()
                                                                        + " "
                                                                        + (s.y() + 1)
                                                                        + " "
                                                                        + s.z()
                                                                        + " en "
                                                                        + l.dimension().location()
                                                                  ),
                                                                  false
                                                               );
                                                            return 1;
                                                         }
                                                      )
                                                ))
                                             .then(Commands.literal("ir_arena").executes(c -> arenaCommand((CommandSourceStack)c.getSource(), false, true))))
                                          .then(Commands.literal("construir_arena").executes(c -> arenaCommand((CommandSourceStack)c.getSource(), true, false))))
                                       .then(Commands.literal("estado_arena").executes(c -> {
                                          ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(QueenArena.status()), false);
                                          return 1;
                                       })))
                                    .then(Commands.literal("cancelar_construccion").executes(c -> {
                                       try {
                                          QueenArena.cancel();
                                          return 1;
                                       } catch (IllegalArgumentException problem) {
                                          return fail((CommandSourceStack)c.getSource(), problem.getMessage());
                                       }
                                    })))
                                 .then(
                                    Commands.literal("invocar")
                                       .executes(
                                          c -> {
                                             ServerLevel l = QueenArena.level(((CommandSourceStack)c.getSource()).getServer());
                                             if (l == null) {
                                                return 0;
                                             }

                                             BlockPos p = QueenArena.center(l);
                                             if (JurassicBossManager.hasActive()) {
                                                return fail(
                                                   (CommandSourceStack)c.getSource(), "Ya hay una Reina activa. Usá cancelar antes de iniciar otro evento."
                                                );
                                             }

                                             if (!QueenArena.ready()) {
                                                arenaCommand((CommandSourceStack)c.getSource(), false, false);
                                                return fail((CommandSourceStack)c.getSource(), "Esperá a que termine la cueva antes de invocar a la Reina.");
                                             }

                                             if (!l.getEntitiesOfClass(CarnivorousQueen.class, new AABB(p).inflate(100.0)).isEmpty()) {
                                                return fail((CommandSourceStack)c.getSource(), "Ya hay una Reina activa en la arena.");
                                             }

                                             CarnivorousQueen boss = (CarnivorousQueen)ar.hombrosafio.compat.P.create(JurassicEntities.QUEEN, l, EntitySpawnReason.COMMAND);
                                             if (boss == null) {
                                                return 0;
                                             }

                                             boss.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                                             int count = (int)l.players()
                                                .stream()
                                                .filter(v -> !v.isSpectator() && !v.isCreative() && v.position().distanceToSqr(boss.position()) < 8100.0)
                                                .count();
                                             boss.prepare(count);
                                             l.addFreshEntity(boss);
                                             ((CommandSourceStack)c.getSource())
                                                .sendSuccess(
                                                   () -> Component.literal("Reina Carnívora invocada con " + QueenSettings.hearts() + " corazones fijos."),
                                                   true
                                                );
                                             return 1;
                                          }
                                       )
                                 ))
                              .then(
                                 Commands.literal("cancelar")
                                    .executes(
                                       c -> {
                                          ServerLevel l = QueenArena.level(((CommandSourceStack)c.getSource()).getServer());
                                          if (l == null) {
                                             return 0;
                                          }

                                          JurassicBossManager.cancelAll(l);
                                          ((CommandSourceStack)c.getSource())
                                             .sendSuccess(
                                                () -> Component.literal(
                                                   "Encuentro cancelado. Los esbirros y efectos también se eliminan si sus chunks vuelven a cargarse."
                                                ),
                                                true
                                             );
                                          return 1;
                                       }
                                    )
                              )
                        )
                  )
            )
         );
   }

   private static int arenaCommand(CommandSourceStack source, boolean rebuild, boolean visit) {
      try {
         ServerLevel level = QueenArena.level(source.getServer());
         if (level == null) {
            return fail(source, "La dimensión no está disponible.");
         }

         String message = visit
            ? QueenArena.visit(source.getPlayerOrException(), level)
            : QueenArena.prepare(level, rebuild, source.getEntity() instanceof ServerPlayer p ? p.getUUID() : null);
         source.sendSuccess(() -> Component.literal(message), false);
         return 1;
      } catch (Exception e) {
         return fail(source, e.getMessage() == null ? "No se pudo preparar la arena." : e.getMessage());
      }
   }

   private static int fail(CommandSourceStack s, String message) {
      s.sendFailure(Component.literal(message));
      return 0;
   }
}
