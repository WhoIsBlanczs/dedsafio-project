package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.TooltipDisplay;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import ar.hombrosafio.missions.DailyMissionData.RewardContents;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;

public final class TokenBlanczs extends Item {
   static final int DORADO = 16762161;
   private static final String VALE = "blanczs/";
   private static final String DAR = "blanczsdar/";

   TokenBlanczs(Properties var1) {
      super(var1);
   }

   private static boolean puede(ServerPlayer var0) {
      return var0.isAlive() && !var0.isSpectator() && !Gulag.temporaryInventory(var0) && AuthManager.getInstance().isAuthenticated(var0);
   }

   private static int cuenta(DailyMissionData var0, String var1) {
      return (Integer)var0.tokenRounds.getOrDefault(var1, 0);
   }

   private static void suma(DailyMissionData var0, String var1, int var2) {
      int var3 = Math.min(1000, cuenta(var0, var1) + var2);
      if (var3 > 0) {
         var0.tokenRounds.put(var1, var3);
      } else {
         var0.tokenRounds.remove(var1);
      }

      var0.setDirty();
   }

   static int[] usar(ServerPlayer var0) {
      DailyMissionData var1 = DailyMissionData.get(var0.level().getServer());
      if (var0.containerMenu instanceof MissionRewardMenu || var0.containerMenu instanceof MissionSelectionMenu) {
         var0.closeContainer();
      }

      String var2 = var0.getUUID().toString();
      int var3 = 0;
      int var4 = 0;

      for (Mission var6 : List.copyOf(var1.missions.values())) {
         String var7 = DailyMissionData.key(var6.date(), var2);
         Claim var8 = (Claim)var1.claims.get(var7);
         if (var8 != null && var8.mission().equals(var6.id())) {
            if (var6.secondary()) {
               if (var8.submitted()) {
                  if (otraPaga(var0, var1, var6, var8)) {
                     var3++;
                  }
               } else {
                  DailyMissions.issue(var0, var1, var6, var8);
               }
            } else {
               suma(var1, "blanczs/" + var7, 1);
               suma(var1, "blanczsdar/" + var7, 1);
               var3++;
            }
         } else if (var6.active()) {
            boolean var9 = var6.secondary();
            Claim var10 = new Claim(var6.date(), var2, var6.id(), UUID.randomUUID().toString(), !var9, !var9);
            var1.putClaim(var7, var10);
            if (var9) {
               DailyMissions.issue(var0, var1, var6, var10);
            } else {
               var1.assignReward(var10);
            }

            var4++;
         }
      }

      entregar(var0, var1);
      return new int[]{var3, var4};
   }

   private static boolean otraPaga(ServerPlayer var0, DailyMissionData var1, Mission var2, Claim var3) {
      if (var2.chips() <= 0L) {
         return false;
      }

      Hombrosafio var4 = Hombrosafio.instance();
      PlayerState var5 = var4 == null ? null : var4.getPlayerState(var0);
      if (var5 == null) {
         return false;
      }

      String var6 = SecondaryMissions.receipt(var2, var3.player());
      boolean var7 = var5.missionChipReceipts != null && var5.missionChipReceipts.remove(var6);
      if (SecondaryMissions.pay(var0, var1, var2, var3)) {
         return true;
      }

      if (var7) {
         var5.missionChipReceipts.add(var6);
      }

      return false;
   }

   static boolean hayAlgo(ServerPlayer var0) {
      DailyMissionData var1 = DailyMissionData.get(var0.level().getServer());
      String var2 = var0.getUUID().toString();

      for (Mission var4 : var1.missions.values()) {
         Claim var5 = (Claim)var1.claims.get(DailyMissionData.key(var4.date(), var2));
         if (var5 != null && var5.mission().equals(var4.id()) ? !var4.secondary() || var4.chips() > 0L : var4.active()) {
            return true;
         }
      }

      return false;
   }

   static void entregar(ServerPlayer var0, DailyMissionData var1) {
      if (puede(var0)) {
         String var2 = "/" + var0.getUUID();
         boolean var3 = false;

         for (String var5 : List.copyOf(var1.tokenRounds.keySet())) {
            if (var5.startsWith("blanczsdar/") && var5.endsWith(var2)) {
               String var6 = var5.substring("blanczsdar/".length());
               Claim var7 = (Claim)var1.claims.get(var6);
               Mission var8 = var7 == null ? null : (Mission)var1.missions.get(var7.date());
               if (var8 != null && var8.id().equals(var7.mission())) {
                  while (cuenta(var1, var5) > 0 && var0.getInventory().getFreeSlot() >= 0 && var0.getInventory().add(DailyMissions.token(var0, var8, var7))) {
                     suma(var1, var5, -1);
                     var3 = true;
                  }
               } else {
                  var1.tokenRounds.remove(var5);
                  var1.tokenRounds.remove("blanczs/" + var6);
                  var1.setDirty();
               }
            }
         }

         if (var3) {
            var0.containerMenu.broadcastChanges();
         }
      }
   }

   static void tic(MinecraftServer var0) {
      if (var0.getTickCount() % 20 == 0) {
         DailyMissionData var1 = DailyMissionData.get(var0);
         boolean var2 = false;

         for (String var4 : var1.tokenRounds.keySet()) {
            if (var4.startsWith("blanczsdar/")) {
               var2 = true;
               break;
            }
         }

         if (var2) {
            for (ServerPlayer var6 : List.copyOf(var0.getPlayerList().getPlayers())) {
               entregar(var6, var1);
            }
         }
      }
   }

   public static Claim reabrir(ServerPlayer var0, DailyMissionData var1, Claim var2, BlockPos var3) {
      if (!var2.submitted()) {
         return var2;
      }

      String var4 = DailyMissionData.key(var2.date(), var2.player());
      Mission var5 = (Mission)var1.missions.get(var2.date());
      if (cuenta(var1, "blanczs/" + var4) > 0 && var5 != null && var5.id().equals(var2.mission()) && var1.hasRewards(var5.id())) {
         Claim var6 = new Claim(var2.date(), var2.player(), var2.mission(), var2.ticket(), true, false);
         if (DailyMissions.busyRemainingTicks(var0.level().dimension(), var3) > 0) {
            return var6;
         }

         suma(var1, "blanczs/" + var4, -1);
         if (var1.assignReward(var2)) {
            List var7 = ((RewardContents)var1.rewardTemplates.get(var5.id())).items();
            if (var1.tokenRounds.containsKey(var4) || !TokenHombro.merge(var1, var4, var7)) {
               suma(var1, var4, 1);
            }
         }

         return var6;
      } else {
         return var2;
      }
   }

   public Component getName(ItemStack var1) {
      return Component.literal("Token Blanczs").withStyle(var0 -> var0.withColor(16762161).withBold(true));
   }public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      return ar.hombrosafio.compat.P.usar(this.use26(var1, var2, var3), var2, var3);
   }

   public InteractionResult use26(Level var1, Player var2, InteractionHand var3) {
      if (var2.isSpectator()) {
         return InteractionResult.PASS;
      }

      if (var2 instanceof ServerPlayer var4) {
         if (!puede(var4)) {
            return InteractionResult.FAIL;
         } else if (!hayAlgo(var4)) {
            P.sendOverlayMessage(var4, Component.literal("§eNo hay misiones para repetir ni completar. Guardá tu Token Blanczs."));
            return InteractionResult.FAIL;
         } else {
            var2.getItemInHand(var3).shrink(1);
            int[] var5 = usar(var4);
            var4.containerMenu.broadcastChanges();
            var4.level()
               .getServer()
               .getPlayerList()
               .broadcastSystemMessage(
                  Component.literal(
                     "§6§l✹ Token Blanczs usado por §e§l"
                        + var4.getName().getString()
                        + "\n§e"
                        + var5[0]
                        + (var5[0] == 1 ? " misión repetida" : " misiones repetidas")
                        + " §7· §a"
                        + var5[1]
                        + (var5[1] == 1 ? " misión completada" : " misiones completadas")
                  ),
                  false
               );
            var4.sendSystemMessage(
               Component.literal(
                  (var5[0] > 0 ? "§7Entregá las fichas repetidas en el pedestal. Si no te caben, te llegan al hacer espacio." : "")
                     + (var5[0] > 0 && var5[1] > 0 ? "\n" : "")
                     + (var5[1] > 0 ? "§7Las que te faltaban ya están entregadas: retirá los premios en el pedestal." : "")
               )
            );
            var4.level().playSound(null, var4.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.2F);
            return InteractionResult.SUCCESS;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   public void appendHoverText(ItemStack var1, TooltipContext var2, java.util.List<Component> var4$, TooltipFlag var5) {
      Consumer<Component> var4 = var4$::add;
      var4.accept(Component.literal("§7Te da otra vez la ficha de tus misiones hechas"));
      var4.accept(Component.literal("§7y completa al instante las que te falten."));
      var4.accept(Component.literal("§6Un solo uso"));
   }
}
