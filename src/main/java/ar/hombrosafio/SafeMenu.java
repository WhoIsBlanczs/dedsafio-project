package ar.hombrosafio;

import ar.hombrosafio.SafeManager.Session;
import ar.hombrosafio.gulag.ApuestasGulag;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class SafeMenu extends AbstractContainerMenu {
   public static final int SAFE_SLOT_COUNT = 9;
   private final boolean teamSafe;
   private final Container safeContainer;
   final Session session;
   private SafeViewPayload view;
   private SafeViewPayload sentView;

   public SafeMenu(int id, Inventory inventory) {
      this(SafeManager.SAFE_MENU_TYPE, id, inventory, true, new SimpleContainer(9), null);
   }

   public static SafeMenu personal(int id, Inventory inventory) {
      return new SafeMenu(SafeManager.PERSONAL_MENU_TYPE, id, inventory, false, new SimpleContainer(0), null);
   }

   SafeMenu(MenuType<SafeMenu> type, int id, Inventory inventory, boolean team, Container container, Session session) {
      super(type, id);
      this.teamSafe = team;
      this.safeContainer = container;
      this.session = session;
      checkContainerSize(container, team ? 9 : 0);
      container.startOpen(inventory.player);

      for (int i = 0; i < this.safeSlotCount(); i++) {
         this.addSlot(new Slot(container, i, 54 + i * 18, 114) {
            public boolean mayPlace(ItemStack stack) {
               return SafeMenu.this.canEdit();
            }

            public boolean mayPickup(Player player) {
               return SafeMenu.this.canEdit() && SafeMenu.this.stillValid(player);
            }
         });
      }

      int y = this.inventoryY();

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 54 + col * 18, y + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(inventory, col, 54 + col * 18, y + 58));
      }
   }

   public boolean isTeamSafe() {
      return this.teamSafe;
   }

   public int safeSlotCount() {
      return this.teamSafe ? 9 : 0;
   }

   public int inventoryY() {
      return this.teamSafe ? 138 : 114;
   }

   public boolean canEdit() {
      return this.session != null ? this.session.canWrite() : this.view != null && this.view.writable();
   }

   public SafeViewPayload view() {
      return this.view != null ? this.view : new SafeViewPayload(this.containerId, 0L, 0L, 0L, false);
   }

   public void receive(SafeViewPayload payload) {
      if (payload.containerId() == this.containerId) {
         this.view = payload;
      }
   }

   public boolean stillValid(Player player) {
      return this.session == null || this.session.canView(player);
   }

   public void clicked(int slot, int button, ContainerInput type, Player player) {
      if (this.canEdit() && this.stillValid(player)) {
         super.clicked(slot, button, type, player);
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      if (this.canEdit() && this.stillValid(player) && index >= 0 && index < this.slots.size()) {
         Slot slot = (Slot)this.slots.get(index);
         if (!slot.hasItem()) {
            return ItemStack.EMPTY;
         }

         ItemStack stack = slot.getItem();
         ItemStack copy = stack.copy();
         if (this.teamSafe) {
            if (index < 9) {
               if (!this.moveItemStackTo(stack, 9, this.slots.size(), true)) {
                  return ItemStack.EMPTY;
               }
            } else if (!this.moveItemStackTo(stack, 0, 9, false)) {
               return ItemStack.EMPTY;
            }
         } else if (index < 27) {
            if (!this.moveItemStackTo(stack, 27, 36, false)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.moveItemStackTo(stack, 0, 27, false)) {
            return ItemStack.EMPTY;
         }

         if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }

         return copy;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public void broadcastChanges() {
      if (this.session != null && !this.session.canView(this.session.player)) {
         this.session.player.closeContainer();
      } else {
         super.broadcastChanges();
         if (this.session != null && this.session.canView(this.session.player)) {
            SafeFunds funds = this.session.account.funds();
            SafeViewPayload next = new SafeViewPayload(this.containerId, funds.red(), funds.green(), funds.blue(), this.canEdit());
            if (!next.equals(this.sentView)) {
               ServerPlayNetworking.send(this.session.player, next);
               this.sentView = next;
            }
         }
      }
   }

   public void removed(Player player) {
      super.removed(player);
      this.safeContainer.stopOpen(player);
      ApuestasGulag.alCerrar(player);
   }
}
