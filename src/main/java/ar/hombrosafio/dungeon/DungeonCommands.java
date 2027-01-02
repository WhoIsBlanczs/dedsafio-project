package ar.hombrosafio.dungeon;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.dungeon.DungeonData.Instance;
import ar.hombrosafio.dungeon.DungeonData.Stage;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Random;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class DungeonCommands {
   private static int run(CommandSourceStack source, DungeonCommands.Action action) {
      try {
         String text = action.run();
         source.sendSuccess(() -> Component.literal(text), false);
         return 1;
      } catch (Exception e) {
         source.sendFailure(Component.literal(e.getMessage() == null ? "No se pudo completar la operación" : e.getMessage()));
         return 0;
      }
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "dungeon"
                                 )
                                 .requires(Dungeons::admin))
                              .executes(
                                 c -> run(
                                    (CommandSourceStack)c.getSource(),
                                    () -> "/dungeon generar cripta [semilla] [x y z] · /dungeon estado · /dungeon ir <id> · /dungeon cancelar · /dungeon retirar <id>"
                                 )
                              ))
                           .then(
                              Commands.literal("generar")
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("cripta")
                                          .executes(c -> generate((CommandSourceStack)c.getSource(), new Random().nextLong(), null)))
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("semilla", LongArgumentType.longArg())
                                                .executes(c -> generate((CommandSourceStack)c.getSource(), LongArgumentType.getLong(c, "semilla"), null)))
                                             .then(
                                                Commands.argument("pos", BlockPosArgument.blockPos())
                                                   .executes(
                                                      c -> generate(
                                                         (CommandSourceStack)c.getSource(),
                                                         LongArgumentType.getLong(c, "semilla"),
                                                         BlockPosArgument.getBlockPos(c, "pos")
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(Commands.literal("estado").executes(c -> run((CommandSourceStack)c.getSource(), Dungeons::status))))
                     .then(Commands.literal("lista").executes(c -> run((CommandSourceStack)c.getSource(), Dungeons::status))))
                  .then(
                     Commands.literal("cancelar")
                        .executes(
                           c -> run(
                              (CommandSourceStack)c.getSource(),
                              () -> {
                                 String id = (String)Dungeons.data()
                                    .instances
                                    .values()
                                    .stream()
                                    .filter(Instance::generating)
                                    .map(i -> i.id)
                                    .findFirst()
                                    .orElseThrow(() -> new IllegalArgumentException("No hay una dungeon en construcción."));
                                 return Dungeons.retire((CommandSourceStack)c.getSource(), id);
                              }
                           )
                        )
                  ))
               .then(
                  Commands.literal("retirar")
                     .then(
                        Commands.argument("id", StringArgumentType.word())
                           .suggests((c, b) -> {
                              Dungeons.data().instances.keySet().forEach(b::suggest);
                              return b.buildFuture();
                           })
                           .executes(
                              c -> run(
                                 (CommandSourceStack)c.getSource(),
                                 () -> Dungeons.retire((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "id"))
                              )
                           )
                     )
               ))
            .then(Commands.literal("ir").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> {
               Dungeons.data().instances.keySet().forEach(b::suggest);
               return b.buildFuture();
            }).executes(c -> run((CommandSourceStack)c.getSource(), () -> {
               Instance i = Dungeons.instance(StringArgumentType.getString(c, "id"));
               if (i.stage != Stage.READY) {
                  throw new IllegalArgumentException("Esperá a que la cripta esté lista.");
               }

               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
               ServerLevel level = i.level(((CommandSourceStack)c.getSource()).getServer());
               if (level == null) {
                  throw new IllegalArgumentException("Dimensión no disponible");
               }

               P.teleportTo(p, level, i.x + 80.5, i.y + 1, i.z + 2.5, Set.of(), 0.0F, 0.0F, true);
               return "Entrada de la cripta " + i.id;
            }))))
      );
   }

   private static int generate(CommandSourceStack source, long seed, BlockPos requested) {
      return run(source, () -> {
         BlockPos pos = requested;
         if (pos == null) {
            ServerPlayer p = source.getPlayerOrException();
            pos = p.blockPosition().offset(-80, -1, 12);
         }

         return Dungeons.generate(source, pos, seed);
      });
   }

   private DungeonCommands() {
   }

   private interface Action {
      String run() throws Exception;
   }
}
