package ar.hombrosafio.trade;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class TradeMenu extends AbstractContainerMenu {
   public static final int MY_OFFER_START = 0;
   public static final int MY_OFFER_COUNT = 6;
   public static final int OTHER_OFFER_START = 6;
   public static final int OTHER_OFFER_COUNT = 6;
   public static final int INV_START = 12;
   public static final int INV_COUNT = 27;
   public static final int HOTBAR_START = 39;
   public static final int HOTBAR_COUNT = 9;
   public final TradeSession session;
   public final boolean isPlayer1;
   public final Container myOffer;
   public final Container otherOffer;

   public TradeMenu(int containerId, Inventory playerInventory) {
      this(containerId, playerInventory, null, true);
   }

   public TradeMenu(int containerId, final Inventory playerInventory, final TradeSession session, boolean isPlayer1) {
      super(TradeManager.TRADE_MENU, containerId);
      this.session = session;
      this.isPlayer1 = isPlayer1;
      if (session != null) {
         this.myOffer = isPlayer1 ? session.offer1 : session.offer2;
         this.otherOffer = isPlayer1 ? session.offer2 : session.offer1;
      } else {
         this.myOffer = new SimpleContainer(6);
         this.otherOffer = new SimpleContainer(6);
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 2; col++) {
            int index = col + row * 2;
            this.addSlot(new Slot(this.myOffer, index, 20 + col * 18, 22 + row * 18) {
               public boolean mayPlace(ItemStack stack) {
                  return session == null || !session.isConfirmed(playerInventory.player);
               }

               public boolean mayPickup(Player player) {
                  return session == null || !session.isConfirmed(player);
               }
            });
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 2; col++) {
            int index = col + row * 2;
            this.addSlot(new Slot(this.otherOffer, index, 146 + col * 18, 22 + row * 18) {
               public boolean mayPlace(ItemStack stack) {
                  return false;
               }

               public boolean mayPickup(Player player) {
                  return false;
               }
            });
         }
      }

      int invStartX = 29;
      int invStartY = 166;

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col + row * 9 + 9, invStartX + col * 18, invStartY + row * 18));
         }
      }

      int hotbarY = invStartY + 58;

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(playerInventory, col, invStartX + col * 18, hotbarY));
      }
   }

   public boolean stillValid(Player player) {
      return this.session == null ? true : this.session.isValid();
   }

   public void clicked(int slotId, int button, ContainerInput type, Player player) {
      if (slotId >= 6 && slotId < 12) {
         this.sendAllDataToRemote();
      } else if (this.session == null || !this.session.isConfirmed(player) || (slotId < 0 || slotId >= 6) && slotId != -999) {
         super.clicked(slotId, button, type, player);
      } else {
         this.sendAllDataToRemote();
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      if (this.session != null && this.session.isConfirmed(player)) {
         return ItemStack.EMPTY;
      }

      if (index >= 6 && index < 12) {
         return ItemStack.EMPTY;
      }

      Slot slot = (Slot)this.slots.get(index);
      if (slot != null && slot.hasItem()) {
         ItemStack stack = slot.getItem();
         ItemStack copy = stack.copy();
         if (index >= 0 && index < 6) {
            if (!this.moveItemStackTo(stack, 12, 48, true)) {
               return ItemStack.EMPTY;
            }
         } else if (index >= 12 && index < 48 && !this.moveItemStackTo(stack, 0, 6, false)) {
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

   public void removed(Player player) {
      super.removed(player);
      if (this.session != null && !this.session.isFinished() && !this.session.isCancelled()) {
         this.session.cancel(Component.literal("§c[Trade] Intercambio cancelado (ventana cerrada)."));
      }
   }
}
