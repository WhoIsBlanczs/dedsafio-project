package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.MountainPortal.Arrival;
import ar.hombrosafio.MountainPortal.Configuration;
import ar.hombrosafio.MountainPortal.Endpoint;
import ar.hombrosafio.Sanctuary.Data;
import ar.hombrosafio.auth.AuthManager;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class MountainPortalCommands {
   static LiteralArgumentBuilder<CommandSourceStack> branch() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "portal"
                           )
                           .requires(ModeratorAccess::admin))
                        .executes(c -> info((CommandSourceStack)c.getSource())))
                     .then(Commands.literal("cima").executes(c -> place((CommandSourceStack)c.getSource(), true))))
                  .then(Commands.literal("interior").executes(c -> place((CommandSourceStack)c.getSource(), false))))
               .then(Commands.literal("salida").then(endpointArgument().executes(c -> arrival((CommandSourceStack)c.getSource(), name(c))))))
            .then(Commands.literal("quitar").then(endpointArgument().executes(c -> remove((CommandSourceStack)c.getSource(), name(c))))))
         .then(Commands.literal("info").executes(c -> info((CommandSourceStack)c.getSource())));
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> endpointArgument() {
      return Commands.argument("extremo", StringArgumentType.word()).suggests((c, b) -> {
         b.suggest("cima");
         b.suggest("interior");
         return b.buildFuture();
      });
   }

   private static String name(CommandContext<CommandSourceStack> c) {
      return StringArgumentType.getString(c, "extremo");
   }

   private static boolean validName(String name) {
      return name.equals("cima") || name.equals("interior");
   }

   private static Data data() {
      return Hombrosafio.instance().sanctuaryData();
   }

   private static boolean canEdit(ServerPlayer player) {
      return player.level().dimension().equals(Level.OVERWORLD)
         && AuthManager.getInstance().isAuthenticated(player)
         && data().ready
         && !Hombrosafio.instance().getSanctuary().busy();
   }

   private static int unavailable(CommandSourceStack source) {
      return fail(source, "Necesitás un santuario terminado, estar en el Overworld e iniciar sesión. Esperá si hay una obra en curso.");
   }

   private static int place(CommandSourceStack source, boolean cima) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      if (!canEdit(player)) {
         return unavailable(source);
      }

      ServerLevel level = ((net.minecraft.server.level.ServerLevel)player.level());
      BlockPos pos = player.blockPosition();
      Direction facing = player.getDirection();
      BlockPos drop = pos.relative(facing, 2);
      Endpoint endpoint = new Endpoint(
         pos.getX(), pos.getY(), pos.getZ(), facing.getName(), new Arrival(drop.getX() + 0.5, drop.getY(), drop.getZ() + 0.5, facing.toYRot(), 0.0F)
      );
      Configuration config = MountainPortal.editableConfiguration(data());
      Endpoint old = cima ? config.cima : config.interior;
      Endpoint other = cima ? config.interior : config.cima;

      for (int x = 0; x < 3; x++) {
         int y = 0;

         while (y < 3) {
            BlockPos tile = endpoint.tile(x, y);
            if (tile.getY() >= P.getMinY(level) && tile.getY() < P.getMaxY(level) && level.getWorldBorder().isWithinBounds(tile)) {
               if (other != null) {
                  for (int ox = 0; ox < 3; ox++) {
                     for (int oy = 0; oy < 3; oy++) {
                        if (tile.equals(other.tile(ox, oy))) {
                           return fail(source, "Los dos portales no pueden ocupar los mismos bloques.");
                        }
                     }
                  }
               }

               BlockState state = level.getBlockState(tile);
               boolean owned = false;
               if (old != null) {
                  for (int ox = 0; ox < 3; ox++) {
                     for (int oy = 0; oy < 3; oy++) {
                        if (tile.equals(old.tile(ox, oy)) && MountainPortal.matches(level, old, ox, oy)) {
                           owned = true;
                        }
                     }
                  }
               }

               if (owned || state.canBeReplaced() && level.getFluidState(tile).isEmpty() && level.getBlockEntity(tile) == null) {
                  y++;
                  continue;
               }

               return fail(source, "Despejá un panel de 3 × 3. Hay un bloque en " + coordinates(tile) + "; no se reemplazó nada.");
            }

            return fail(source, "El portal necesita tres bloques de altura dentro de los límites del mundo.");
         }
      }

      MountainPortal.removePanel(level, old);
      MountainPortal.placePanel(level, endpoint);
      if (cima) {
         config.cima = endpoint;
      } else {
         config.interior = endpoint;
      }

      data().portals = config;
      Hombrosafio.instance().persist();
      String status = config.cima != null && config.interior != null ? "Los dos extremos quedaron enlazados." : "Ahora colocá el otro extremo para enlazarlos.";
      return reply(
         source,
         "Portal de "
            + (cima ? "la cima" : "interior")
            + " colocado en "
            + coordinates(pos)
            + ". "
            + status
            + " La salida queda dos bloques hacia donde mirabas; podés ajustarla con /micosafio admin portal salida "
            + (cima ? "cima" : "interior")
            + "."
      );
   }

   private static int arrival(CommandSourceStack source, String name) throws CommandSyntaxException {
      if (!validName(name)) {
         return fail(source, "Elegí cima o interior.");
      }

      ServerPlayer player = source.getPlayerOrException();
      if (!canEdit(player)) {
         return unavailable(source);
      }

      Configuration config = MountainPortal.editableConfiguration(data());
      Endpoint endpoint = name.equals("cima") ? config.cima : config.interior;
      if (endpoint == null) {
         return fail(source, "Primero colocá ese portal con /micosafio admin portal " + name + ".");
      }

      if (!MountainPortal.safe((ServerLevel)player.level(), player.blockPosition())) {
         return fail(source, "Elegí un punto con suelo firme y dos bloques libres, sin agua ni lava.");
      }

      for (Endpoint other : new Endpoint[]{config.cima, config.interior}) {
         if (other != null && MountainPortal.touching(player, other)) {
            return fail(source, "Elegí una salida fuera del panel del portal.");
         }
      }

      BlockPos pos = player.blockPosition();
      Endpoint updated = endpoint.withArrival(new Arrival(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot()));
      if (name.equals("cima")) {
         config.cima = updated;
      } else {
         config.interior = updated;
      }

      data().portals = config;
      Hombrosafio.instance().persist();
      return reply(
         source, "Salida de " + name + " guardada en " + coordinates(pos) + ", con la orientación de tu mirada. Se usa al llegar desde el otro portal."
      );
   }

   private static int remove(CommandSourceStack source, String name) throws CommandSyntaxException {
      if (!validName(name)) {
         return fail(source, "Elegí cima o interior.");
      }

      ServerPlayer player = source.getPlayerOrException();
      if (!canEdit(player)) {
         return unavailable(source);
      }

      Configuration config = MountainPortal.editableConfiguration(data());
      Endpoint endpoint = name.equals("cima") ? config.cima : config.interior;
      if (endpoint == null) {
         return fail(source, "Ese extremo no está configurado.");
      }

      MountainPortal.removePanel((ServerLevel)player.level(), endpoint);
      if (name.equals("cima")) {
         config.cima = null;
      } else {
         config.interior = null;
      }

      data().portals = config;
      Hombrosafio.instance().persist();
      return reply(source, "Portal de " + name + " retirado. El otro extremo no teletransporta hasta que vuelvas a enlazarlo.");
   }

   private static int info(CommandSourceStack source) {
      Data d = data();
      StringBuilder text = new StringBuilder("Portales verdes del santuario:");

      for (boolean cima : new boolean[]{true, false}) {
         Endpoint endpoint = MountainPortal.endpoint(d, cima);
         text.append("\n").append(cima ? "Cima: " : "Interior: ");
         if (endpoint == null) {
            text.append("sin colocar");
         } else {
            text.append(coordinates(endpoint.pos())).append(" · ").append(endpoint.direction().getName());
            if (endpoint.arrival() != null) {
               text.append(" · llegada ").append(coordinates(endpoint.arrival().blockPos()));
            }
         }
      }

      text.append("\nPonete en el centro inferior del panel y usá /micosafio admin portal cima o interior. Dejá un espacio libre de 3 × 3.");
      return reply(source, text.toString());
   }

   private static String coordinates(BlockPos pos) {
      return pos.getX() + " " + pos.getY() + " " + pos.getZ();
   }

   private static int reply(CommandSourceStack source, String text) {
      source.sendSuccess(() -> Component.literal(text), false);
      return 1;
   }

   private static int fail(CommandSourceStack source, String text) {
      source.sendFailure(Component.literal(text));
      return 0;
   }

   private MountainPortalCommands() {
   }
}
