package ar.hombrosafio;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

public final class PinChestMenu extends ChestMenu {
   private final DataSlot owner = DataSlot.standalone();

   public PinChestMenu(int id, Inventory inventory, int rows) {
      this(id, inventory, new SimpleContainer(rows * 9));
   }

   public PinChestMenu(int id, Inventory inventory, Container storage) {
      super(
         storage.getContainerSize() == 54 ? ProtectedChests.DOUBLE_MENU : ProtectedChests.SINGLE_MENU, id, inventory, storage, storage.getContainerSize() / 9
      );
      this.addDataSlot(this.owner);
      if (inventory.player instanceof ServerPlayer player) {
         this.owner.set(ProtectedChests.canUnprotect(player, storage) ? 1 : 0);
      }
   }

   public boolean canUnprotect() {
      return this.owner.get() == 1;
   }

   public boolean clickMenuButton(Player player, int button) {
      return button == 0 && player instanceof ServerPlayer server && this.stillValid(player) && ProtectedChests.unprotect(server, this.getContainer());
   }

   public void clicked(int slot, int button, ContainerInput input, Player player) {
      if (this.stillValid(player)) {
         super.clicked(slot, button, input, player);
      }
   }

   public ItemStack quickMoveStack(Player player, int slot) {
      return this.stillValid(player) ? super.quickMoveStack(player, slot) : ItemStack.EMPTY;
   }
}
