package ar.hombrosafio;

import ar.hombrosafio.RedDisasters.Bomb;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class DisasterBombMenu extends AbstractContainerMenu {
   final Bomb bomb;
   private final ContainerData data;
   private int selected = -1;

   public DisasterBombMenu(int id, Inventory inventory) {
      this(id, inventory, null);
   }

   DisasterBombMenu(int id, Inventory inventory, final Bomb bomb) {
      super(RedDisasters.MENU, id);
      this.bomb = bomb;
      this.data = (ContainerData)(bomb == null ? new SimpleContainerData(8) : new ContainerData() {
         public int get(int index) {
            return switch (index) {
               case 0 -> Math.max(0, bomb.remaining);
               case 1 -> bomb.number;
               case 2 -> bomb.completed;
               case 3 -> DisasterBombMenu.this.selected + 1;
               default -> bomb.right[index - 4];
            };
         }

         public void set(int index, int value) {
         }

         public int getCount() {
            return 8;
         }
      });
      this.addDataSlots(this.data);
   }

   int remaining() {
      return this.data.get(0);
   }

   int number() {
      return this.data.get(1);
   }

   int completed() {
      return this.data.get(2);
   }

   int selected() {
      return this.data.get(3) - 1;
   }

   int color(int rightIndex) {
      return this.data.get(4 + rightIndex);
   }

   public ItemStack quickMoveStack(Player player, int slot) {
      return ItemStack.EMPTY;
   }

   public boolean stillValid(Player player) {
      return this.bomb == null || player instanceof ServerPlayer p && RedDisasters.validBomb(p, this.bomb) && p.getUUID().equals(this.bomb.viewer);
   }

   public boolean clickMenuButton(Player player, int action) {
      if (!(player instanceof ServerPlayer p && player.containerMenu == this && this.bomb != null && this.stillValid(player) && action >= 0 && action <= 7)) {
         return false;
      } else if (action < 4) {
         if ((this.bomb.completed & 1 << action) != 0) {
            return false;
         }

         this.selected = action;
         this.broadcastChanges();
         return true;
      } else {
         if (this.selected < 0 || (this.bomb.completed & 1 << this.bomb.right[action - 4]) != 0) {
            return false;
         }

         if (this.bomb.right[action - 4] != this.selected) {
            RedDisasters.detonate(p.level().getServer(), this.bomb, p);
            return true;
         }

         this.bomb.completed = this.bomb.completed | 1 << this.selected;
         this.selected = -1;
         if (this.bomb.completed == 15) {
            RedDisasters.defuse(p.level().getServer(), this.bomb, p);
         } else {
            RedDisasters.persist();
            this.broadcastChanges();
         }

         return true;
      }
   }

   public void removed(Player player) {
      super.removed(player);
      if (this.bomb != null && player.getUUID().equals(this.bomb.viewer)) {
         this.bomb.viewer = null;
      }
   }
}
