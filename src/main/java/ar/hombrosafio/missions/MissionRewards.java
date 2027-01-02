package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Permissions;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import ar.hombrosafio.missions.MissionSelectionMenu.Choice;
import ar.hombrosafio.missions.MissionSelectionMenu.Opening;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.phys.Vec3;

public final class MissionRewards {
   private MissionRewards() {
   }

   public static boolean canEdit(ServerPlayer player) {
      return player.isCreative() && P.permissions(player.createCommandSourceStack()).hasPermission(Permissions.COMMANDS_GAMEMASTER);
   }

   public static boolean atPedestal(ServerPlayer player, BlockPos pos) {
      return player.isAlive()
         && !player.isSpectator()
         && !Gulag.temporaryInventory(player)
         && AuthManager.getInstance().isAuthenticated(player)
         && player.position().distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0
         && player.level().getBlockState(pos).is(DailyMissions.PEDESTAL);
   }

   public static boolean openEditor(ServerPlayer player, BlockPos pos) {
      if (canEdit(player) && atPedestal(player, pos)) {
         DailyMissionData data = DailyMissionData.get(player.level().getServer());
         List<Choice> choices = Stream.concat(data.drafts.values().stream(), data.missions.values().stream())
            .filter(m -> !m.secondary())
            .sorted(Comparator.comparingInt(Mission::day))
            .map(m -> new Choice(m.id(), m.title(), data.drafts.containsKey(m.date()) ? 0 : (m.active() ? 1 : 2)))
            .toList();
         return openSelection(player, pos, new Opening(true, choices));
      } else {
         return false;
      }
   }

   static boolean openEditor(ServerPlayer player, BlockPos pos, String missionId) {
      if (canEdit(player) && (pos == null || atPedestal(player, pos))) {
         DailyMissionData data = DailyMissionData.get(player.level().getServer());
         Mission mission = data.byId(missionId);
         if (mission != null && !mission.secondary()) {
            player.closeContainer();
            if (data.editors.putIfAbsent(mission.id(), player.getUUID()) != null) {
               P.sendOverlayMessage(player, Component.literal("§eOtro admin está editando los premios de esta misión."));
               return true;
            }

            OptionalInt opened = player.openMenu(
               rewardMenu(
                  true,
                  Component.literal("Premios · " + mission.title()),
                  (id, inventory) -> new MissionRewardMenu(id, inventory, data, mission.id(), pos, true)
               )
            );
            if (opened.isEmpty()) {
               data.editors.remove(mission.id(), player.getUUID());
            } else {
               P.sendOverlayMessage(player, 
                  Component.literal("§bEditá los 27 espacios. Al cerrar se guardan; cada jugador recibirá su copia al entregar la ficha.")
               );
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean openSelection(ServerPlayer player, final BlockPos pos, final Opening opening) {
      player.closeContainer();
      return player.openMenu(new ExtendedScreenHandlerFactory<Opening>() {
         public Opening getScreenOpeningData(ServerPlayer viewer) {
            return opening;
         }

         public Component getDisplayName() {
            return Component.literal(opening.editor() ? "Configurar recompensas" : "Tus recompensas");
         }

         public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
            return new MissionSelectionMenu(id, inventory, opening, pos);
         }
      }).isPresent();
   }

   public static boolean openPersonal(ServerPlayer player, BlockPos pos) {
      if (!atPedestal(player, pos)) {
         return false;
      }

      DailyMissionData data = DailyMissionData.get(player.level().getServer());
      List<Claim> claims = data.claims.values().stream().filter(c -> c.player().equals(player.getUUID().toString()) && c.submitted()).filter(c -> {
         Mission m = (Mission)data.missions.get(c.date());
         return m == null || !m.secondary();
      }).sorted(Comparator.comparingInt((Claim claim) -> {
         Mission mission = (Mission)data.missions.get(claim.date());
         return mission == null ? 0 : mission.day();
      }).thenComparing(Claim::date)).toList();
      if (claims.isEmpty()) {
         return false;
      }

      if (claims.size() == 1) {
         return openClaim(player, (Claim)claims.getFirst(), pos);
      }

      List<Choice> choices = claims.stream().filter(c -> {
         Mission m = (Mission)data.missions.get(c.date());
         return m != null && m.id().equals(c.mission());
      }).map(c -> new Choice(c.mission(), ((Mission)data.missions.get(c.date())).title(), 1)).toList();
      return openSelection(player, pos, new Opening(false, choices));
   }

   public static boolean openClaim(ServerPlayer player, Claim receipt, BlockPos pos) {
      if (atPedestal(player, pos) && receipt.player().equals(player.getUUID().toString())) {
         player.closeContainer();
         DailyMissionData data = DailyMissionData.get(player.level().getServer());
         String key = DailyMissionData.key(receipt.date(), receipt.player());
         Claim claim = (Claim)data.claims.get(key);
         if (claim != null && claim.submitted() && claim.ticket().equals(receipt.ticket())) {
            Mission mission = (Mission)data.missions.get(claim.date());
            if (mission == null || !mission.id().equals(claim.mission())) {
               return false;
            }

            if (!data.assignReward(claim)) {
               P.sendOverlayMessage(player, Component.literal("§eLos premios todavía no están configurados. Avisale a un admin."));
               return true;
            }

            TokenHombro.loadWaiting(data, key, mission.id());
            int waiting = (Integer)data.tokenRounds.getOrDefault(key, 0);
            if (waiting > 0) {
               P.sendOverlayMessage(player, 
                  Component.literal("§6Te quedan " + waiting + (waiting == 1 ? " carga" : " cargas") + " del Token Micosafío: vaciá la caja y volvé a abrirla.")
               );
            }

            return player.openMenu(
                  rewardMenu(
                     false,
                     Component.literal("Tus premios · " + mission.title()),
                     (id, inventory) -> new MissionRewardMenu(id, inventory, data, key, pos, false)
                  )
               )
               .isPresent();
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static ExtendedScreenHandlerFactory<Boolean> rewardMenu(
      final boolean editor, final Component title, final BiFunction<Integer, Inventory, MissionRewardMenu> menu
   ) {
      return new ExtendedScreenHandlerFactory<Boolean>() {
         public Boolean getScreenOpeningData(ServerPlayer viewer) {
            return editor;
         }

         public Component getDisplayName() {
            return title;
         }

         public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
            return (AbstractContainerMenu)menu.apply(id, inventory);
         }
      };
   }
}
