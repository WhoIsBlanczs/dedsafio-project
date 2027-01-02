package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.BankRankings;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.SafeFunds;
import ar.hombrosafio.SafeManager;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import java.util.LinkedHashSet;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SecondaryMissions {
   public static final long MAX_CHIPS = 1000000L;
   private static final Logger LOG = LoggerFactory.getLogger("SecondaryMissions");

   private SecondaryMissions() {
   }

   public static String receipt(Mission mission, String player) {
      return mission.id() + "/" + player;
   }

   public static String problem(long chips) {
      if (chips < 1L) {
         return "Las secundarias pagan al menos 1 azul.";
      } else {
         return chips > 1000000L ? "Una secundaria paga como mucho " + AuctionMoney.format(1000000L) + "." : null;
      }
   }

   public static long parse(String text) {
      String value = text == null ? "" : text.strip().toLowerCase(Locale.ROOT).replace(",", " ").replace(" y ", " ").replaceAll("\\s+", " ");
      if (value.isEmpty()) {
         throw new IllegalArgumentException("Escribí cuántas fichas paga, por ejemplo: 2 verdes 50 azules.");
      } else {
         long chips = AuctionMoney.parsePrice(value);
         String problem = problem(chips);
         if (problem != null) {
            throw new IllegalArgumentException(problem);
         } else {
            return chips;
         }
      }
   }

   static boolean pay(ServerPlayer player, DailyMissionData data, Mission mission, Claim claim) {
      if (mission.secondary() && claim.player().equals(player.getUUID().toString()) && claim.mission().equals(mission.id())) {
         Hombrosafio mod = Hombrosafio.instance();
         PlayerState account = mod == null ? null : mod.getPlayerState(player);
         if (account == null) {
            return false;
         }

         if (account.missionChipReceipts == null) {
            account.missionChipReceipts = new LinkedHashSet();
         }

         String receipt = receipt(mission, claim.player());
         long paid = 0L;
         if (!account.missionChipReceipts.contains(receipt)) {
            if (mission.chips() <= 0L) {
               return false;
            }

            SafeFunds before = SafeFunds.ofRaw(account.safeRed, account.safeGreen, account.safeBlue);

            SafeFunds after;
            try {
               after = before.credit(1L, mission.chips());
            } catch (IllegalArgumentException | ArithmeticException e) {
               P.name(LOG.warn("No se pudo acreditar la misión {} a {}: {}", new Object[]{mission.day(), player.getGameProfile()), e.getMessage()});
               return false;
            }

            account.safeRed = after.red();
            account.safeGreen = after.green();
            account.safeBlue = after.blue();
            account.missionChipReceipts.add(receipt);

            try {
               mod.persist();
            } catch (RuntimeException e) {
               account.safeRed = before.red();
               account.safeGreen = before.green();
               account.safeBlue = before.blue();
               account.missionChipReceipts.remove(receipt);
               P.name(LOG.error("No se pudo guardar el pago de la misión {} a {}; queda pendiente", new Object[]{mission.day(), player.getGameProfile()), e});
               return false;
            }

            paid = mission.chips();
            P.name(LOG.info(
               "Misión secundaria {} pagó {} a {} ({} → {})",
               new Object[]{mission.day(), AuctionMoney.format(paid), player.getGameProfile()), before, after}
            );
         }

         data.putClaim(DailyMissionData.key(claim.date(), claim.player()), claim.withSubmitted());
         SafeManager.sync(player);
         BankRankings.sync(player.level().getServer());
         if (paid > 0L) {
            player.sendSystemMessage(
               Component.literal(
                  "§6✔ Misión secundaria completada: §f" + mission.title() + "\n§7Se acreditaron §6" + AuctionMoney.format(paid) + "§7 en tu banco."
               )
            );
            P.sendOverlayMessage(player, Component.literal("§6+" + AuctionMoney.format(paid) + " al banco · §f" + mission.title()));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.65F, 1.5F);
            player.level().playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.9F, 1.1F);
         }

         return true;
      } else {
         return false;
      }
   }
}
