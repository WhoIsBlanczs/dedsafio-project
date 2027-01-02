package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public final class PrimitiveBagMenu extends AbstractContainerMenu {
   public static final int CAPACITY = 27;
   private final Inventory inventory;
   private final int bagSlot;
   private final ItemStack backing;
   private final PrimitiveBagMenu.Storage storage;
   public final int capacity;
   private boolean active = true;

   public int rows() {
      return this.capacity / 9;
   }

   public PrimitiveBagMenu(int id, Inventory inventory, Integer opening) {
      this(id, inventory, opening & 127, null, (opening & 128) != 0 ? 54 : 27);
   }

   PrimitiveBagMenu(int id, Inventory inventory, int bagSlot, ItemStack backing) {
      this(id, inventory, bagSlot, backing, backing != null && backing.getItem() instanceof PrimitiveBagItem item ? item.capacity : 27);
   }

   private PrimitiveBagMenu(int id, Inventory inventory, int bagSlot, ItemStack backing, int capacity) {
      super(PrimitiveBags.MENU_TYPE, id);
      if (!Inventory.isHotbarSlot(bagSlot) && bagSlot != 40) {
         throw new IllegalArgumentException("Invalid bag slot");
      }

      this.inventory = inventory;
      this.bagSlot = bagSlot;
      this.backing = backing;
      this.capacity = capacity;
      this.storage = new PrimitiveBagMenu.Storage();
      if (backing != null) {
         ((ItemContainerContents)backing.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)).copyInto(this.storage.getItems());
      }

      for (int row = 0; row < this.rows(); row++) {
         for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(this.storage, column + row * 9, 8 + column * 18, 18 + row * 18) {
               public boolean mayPlace(ItemStack stack) {
                  return PrimitiveBags.canStore(stack);
               }
            });
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int column = 0; column < 9; column++) {
            this.addInventorySlot(column + row * 9 + 9, 8 + column * 18, 31 + this.rows() * 18 + row * 18);
         }
      }

      for (int column = 0; column < 9; column++) {
         this.addInventorySlot(column, 8 + column * 18, 89 + this.rows() * 18);
      }
   }

   private void addInventorySlot(int index, int x, int y) {
      this.addSlot(new Slot(this.inventory, index, x, y) {
         public boolean mayPickup(Player player) {
            return this.index != PrimitiveBagMenu.this.bagSlot && super.mayPickup(player);
         }

         public boolean mayPlace(ItemStack stack) {
            return this.index != PrimitiveBagMenu.this.bagSlot && super.mayPlace(stack);
         }
      });
   }

   private boolean bound() {
      Player player = this.inventory.player;
      return this.active
         && player.isAlive()
         && !player.isSpectator()
         && this.inventory.getItem(this.bagSlot).getItem() instanceof PrimitiveBagItem item
         && item.capacity == this.capacity
         && this.inventory.getItem(this.bagSlot).getCount() == 1
         && (this.bagSlot == 40 || P.getSelectedSlot(this.inventory) == this.bagSlot)
         && (this.backing == null || this.inventory.getItem(this.bagSlot) == this.backing)
         && (!(player instanceof ServerPlayer) || AuthManager.getInstance().isAuthenticated(player.getUUID()));
   }

   public boolean stillValid(Player player) {
      return player == this.inventory.player && this.bound();
   }

   private boolean locked(int slot) {
      return slot >= 0
         && slot < this.slots.size()
         && ((Slot)this.slots.get(slot)).container == this.inventory
         && ((Slot)this.slots.get(slot)).getContainerSlot() == this.bagSlot;
   }

   public void clicked(int slot, int button, ClickType input, Player player) {
      if (this.stillValid(player) && !this.locked(slot) && (input != ClickType.SWAP || button != this.bagSlot)) {
         super.clicked(slot, button, input, player);
         this.storage.setChanged();
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      if (this.stillValid(player) && index >= 0 && index < this.slots.size() && !this.locked(index)) {
         Slot slot = (Slot)this.slots.get(index);
         if (slot.hasItem() && slot.mayPickup(player)) {
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (index < this.capacity) {
               if (!this.moveItemStackTo(stack, this.capacity, this.slots.size(), true)) {
                  return ItemStack.EMPTY;
               }
            } else if (!PrimitiveBags.canStore(stack) || !this.moveItemStackTo(stack, 0, this.capacity, false)) {
               return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
               slot.setByPlayer(ItemStack.EMPTY);
            } else {
               slot.setChanged();
            }

            slot.onTake(player, stack);
            this.storage.setChanged();
            return original;
         } else {
            return ItemStack.EMPTY;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
      return !this.locked(slot.index) && super.canTakeItemForPickAll(stack, slot);
   }

   public boolean canDragTo(Slot slot) {
      return !this.locked(slot.index) && super.canDragTo(slot);
   }

   public void removed(Player player) {
      if (player == this.inventory.player) {
         this.storage.setChanged();
         this.active = false;
         super.removed(player);
      }
   }

   private final class Storage extends SimpleContainer {
      Storage() {
         super(PrimitiveBagMenu.this.capacity);
      }

      public boolean stillValid(Player player) {
         return PrimitiveBagMenu.this.stillValid(player);
      }

      public boolean canPlaceItem(int slot, ItemStack stack) {
         return PrimitiveBags.canStore(stack);
      }

      public void setChanged() {
         super.setChanged();
         if (PrimitiveBagMenu.this.backing != null && PrimitiveBagMenu.this.bound()) {
            PrimitiveBagMenu.this.backing.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(this.getItems()));
            PrimitiveBagMenu.this.inventory.setChanged();
         }
      }
   }
}
