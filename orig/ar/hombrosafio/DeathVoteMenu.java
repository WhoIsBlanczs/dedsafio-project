package ar.hombrosafio;

import ar.hombrosafio.RedDeathVote.Round;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class DeathVoteMenu extends AbstractContainerMenu {
   static final int CONFIRM = 1000000;
   final Round round;
   private final ContainerData data;
   private int selected = -1;

   public DeathVoteMenu(int id, Inventory inv) {
      this(id, inv, null);
   }

   DeathVoteMenu(int id, final Inventory inv, final Round round) {
      super(RedDeathVote.MENU, id);
      this.round = round;
      this.data = (ContainerData)(round == null ? new SimpleContainerData(7) : new ContainerData() {
         public int get(int index) {
            return switch (index) {
               case 0 -> RedDeathVote.seconds();
               case 1 -> DeathVoteMenu.this.selected + 1;
               case 2 -> round.votes.containsKey(inv.player.getUUID()) ? 1 : 0;
               case 3 -> round.votes.size();
               case 4 -> round.deaths;
               case 5 -> round.token;
               case 6 -> {
                  if (inv.player instanceof ServerPlayer serverPlayer && RedDeathVote.canVote(serverPlayer, round)) {
                     yield 1;
                  }

                  yield 0;
               }
               default -> 0;
            };
         }

         public void set(int i, int value) {
         }

         public int getCount() {
            return 7;
         }
      });
      this.addDataSlots(this.data);
   }

   int value(int index) {
      return this.data.get(index);
   }

   public ItemStack quickMoveStack(Player p, int slot) {
      return ItemStack.EMPTY;
   }

   public boolean stillValid(Player p) {
      return this.round == null || RedDeathVote.active() && RedDeathVote.round == this.round;
   }

   public boolean clickMenuButton(Player p, int action) {
      if (!(p instanceof ServerPlayer player && p.containerMenu == this && this.round != null && this.stillValid(p))) {
         return false;
      } else {
         if (action == 1000000) {
            boolean result = RedDeathVote.cast(player, this.round, this.selected);
            this.broadcastChanges();
            return result;
         }

         if (!RedDeathVote.validChoice(player, this.round, action)) {
            return false;
         }

         this.selected = action;
         this.broadcastChanges();
         return true;
      }
   }
}
