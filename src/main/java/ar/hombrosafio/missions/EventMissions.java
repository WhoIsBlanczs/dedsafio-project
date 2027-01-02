package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.LoggerFactory;

public final class EventMissions {
   public static void register() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> d.register(
               (LiteralArgumentBuilder)Commands.literal("misiones")
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("admin").requires(ModeratorAccess::admin))
                           .then(
                              Commands.literal("crear_evento")
                                 .then(
                                    Commands.argument("mision", IntegerArgumentType.integer(1, 100000))
                                       .then(
                                          Commands.argument("titulo", StringArgumentType.greedyString())
                                             .executes(
                                                c -> {
                                                   DailyMissionData data = DailyMissionData.get(((CommandSourceStack)c.getSource()).getServer());
                                                   int number = IntegerArgumentType.getInteger(c, "mision");
                                                   String title = StringArgumentType.getString(c, "titulo").trim();
                                                   if (title.isEmpty() || title.length() > 80) {
                                                      return message((CommandSourceStack)c.getSource(), "El título debe tener entre 1 y 80 caracteres.");
                                                   }

                                                   if (data.forNumber(number) != null || data.draftForNumber(number) != null) {
                                                      return message((CommandSourceStack)c.getSource(), "Ese número ya tiene una misión. Elegí otro.");
                                                   }

                                                   if (data.missions.size() + data.drafts.size() >= 4096) {
                                                      return message((CommandSourceStack)c.getSource(), "Se alcanzó el límite de misiones.");
                                                   }

                                                   data.putDraft(
                                                      new Mission(
                                                         UUID.randomUUID().toString(), DailyMissions.missionKey(number), number, title, List.of(), false, true
                                                      )
                                                   );
                                                   return message(
                                                      (CommandSourceStack)c.getSource(),
                                                      "Misión de evento creada: #"
                                                         + number
                                                         + " · "
                                                         + title
                                                         + ". Configurá sus premios en el pedestal y publicala con /misiones admin publicar "
                                                         + number
                                                         + "."
                                                   );
                                                }
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("otorgar")
                              .then(
                                 Commands.argument("mision", IntegerArgumentType.integer(1, 100000))
                                    .then(
                                       Commands.argument("jugadores", EntityArgument.players())
                                          .executes(
                                             c -> {
                                                DailyMissionData data = DailyMissionData.get(((CommandSourceStack)c.getSource()).getServer());
                                                Mission m = data.forNumber(IntegerArgumentType.getInteger(c, "mision"));
                                                if (m != null && m.manual() && m.active()) {
                                                   if (!data.hasRewards(m.id())) {
                                                      return message((CommandSourceStack)c.getSource(), "Primero configurá los premios de la misión.");
                                                   }

                                                   int count = 0;

                                                   for (ServerPlayer p : EntityArgument.getPlayers(c, "jugadores")) {
                                                      if (grant((CommandSourceStack)c.getSource(), p, m)) {
                                                         count++;
                                                      }
                                                   }

                                                   return message(
                                                      (CommandSourceStack)c.getSource(),
                                                      "Misión de evento otorgada a " + count + " jugador(es). No se duplican fichas ni premios ya obtenidos."
                                                   );
                                                } else {
                                                   return message((CommandSourceStack)c.getSource(), "Elegí una misión de evento publicada y activa.");
                                                }
                                             }
                                          )
                                    )
                              )
                        )
                  )
            )
         );
   }

   public static boolean grant(CommandSourceStack source, ServerPlayer p, Mission mission) {
      if (ModeratorAccess.admin(source) && AuthManager.getInstance().isAuthenticated(p) && mission.manual() && mission.active()) {
         DailyMissionData data = DailyMissionData.get(source.getServer());
         Mission saved = (Mission)data.missions.get(mission.date());
         if (saved != null && saved.id().equals(mission.id()) && saved.manual() && saved.active() && data.hasRewards(mission.id())) {
            String key = DailyMissionData.key(mission.date(), p.getUUID().toString());
            if (data.claims.containsKey(key)) {
               return false;
            }

            Claim claim = new Claim(mission.date(), p.getUUID().toString(), mission.id(), UUID.randomUUID().toString(), false, false);
            data.putClaim(key, claim);
            if (p.isAlive() && !p.isSpectator()) {
               DailyMissions.issue(p, data, mission, claim);
            }

            p.sendSystemMessage(
               Component.literal("§bMisión de evento otorgada: §f" + mission.title() + "§7. Entregá tu ficha en el pedestal para reclamar el premio.")
            );
            LoggerFactory.getLogger("EventMissions")
               .info("{} otorgó misión {} a {}", new Object[]{source.getTextName(), mission.day(), p.getGameProfile())});
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static int message(CommandSourceStack s, String text) {
      s.sendSuccess(() -> Component.literal(text), false);
      return 1;
   }
}P.name(
