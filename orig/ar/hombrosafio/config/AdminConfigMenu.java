package ar.hombrosafio.config;

import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.config.AdminMenu.Snapshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

public final class AdminConfigMenu extends AbstractContainerMenu {
   private final Player owner;
   private Snapshot snapshot;
   private boolean active = true;

   public AdminConfigMenu(int id, Inventory inventory, Snapshot snapshot) {
      super(AdminMenu.MENU, id);
      this.owner = inventory.player;
      this.snapshot = snapshot;
   }

   public Snapshot snapshot() {
      return this.snapshot;
   }

   public void receive(Snapshot next) {
      this.snapshot = next;
   }

   public boolean stillValid(Player player) {
      return this.active && player == this.owner && !(this.owner instanceof ServerPlayer p && !ModeratorAccess.isAdmin(p));
   }

   public ItemStack quickMoveStack(Player player, int index) {
      return ItemStack.EMPTY;
   }

   public void clicked(int slot, int button, ContainerInput input, Player player) {
   }

   public boolean clickMenuButton(Player player, int button) {
      return false;
   }

   public void removed(Player player) {
      if (player == this.owner) {
         this.active = false;
      }

      super.removed(player);
   }
}
