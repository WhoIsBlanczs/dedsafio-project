package ar.hombrosafio.oil;

import ar.hombrosafio.jurasico.JurassicContent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class OilPumpMenu extends AbstractContainerMenu {
   public final OilPumpEntity entity;
   private final Player viewer;
   private final Container storage;
   private final ContainerData data;

   public OilPumpMenu(int id, Inventory inv) {
      this(id, inv, null);
   }

   public OilPumpMenu(int id, Inventory inv, final OilPumpEntity e) {
      super(OilMachine.MENU, id);
      this.entity = e;
      this.viewer = inv.player;
      this.storage = e == null ? new SimpleContainer(3) : new SimpleContainer(3) {
         public ItemStack getItem(int i) {
            return (ItemStack)e.items.get(i);
         }

         public ItemStack removeItem(int i, int n) {
            if (!this.stillValid(OilPumpMenu.this.viewer)) {
               return ItemStack.EMPTY;
            }

            ItemStack stack = ContainerHelper.removeItem(e.items, i, n);
            this.setChanged();
            return stack;
         }

         public ItemStack removeItemNoUpdate(int i) {
            return this.stillValid(OilPumpMenu.this.viewer) ? ContainerHelper.takeItem(e.items, i) : ItemStack.EMPTY;
         }

         public void setItem(int i, ItemStack s) {
            if (this.stillValid(OilPumpMenu.this.viewer)) {
               e.items.set(i, s.copyWithCount(Math.min(s.getCount(), s.getMaxStackSize())));
               this.setChanged();
            }
         }

         public void setChanged() {
            e.setChanged();
         }

         public boolean stillValid(Player p) {
            return OilPumpMenu.this.stillValid(p);
         }

         public boolean isEmpty() {
            return e.items.stream().allMatch(ItemStack::isEmpty);
         }

         public void clearContent() {
            if (this.stillValid(OilPumpMenu.this.viewer)) {
               e.items.clear();
               this.setChanged();
            }
         }
      };
      this.data = (ContainerData)(e == null ? new SimpleContainerData(5) : new ContainerData() {
         public int get(int i) {
            return switch (i) {
               case 0 -> e.oil;
               case 1 -> e.fuelLeft;
               case 2 -> e.cycle;
               default -> e.status();
               case 4 -> e.fillWork;
            };
         }

         public void set(int i, int v) {
         }

         public int getCount() {
            return 5;
         }
      });
      this.addDataSlots(this.data);
      this.addSlot(new Slot(this.storage, 0, 44, 67) {
         public boolean mayPlace(ItemStack s) {
            return s.is(JurassicContent.item("amber"));
         }
      });
      this.addSlot(new Slot(this.storage, 1, 128, 43) {
         public boolean mayPlace(ItemStack s) {
            return s.is(Items.BUCKET);
         }
      });
      this.addSlot(new Slot(this.storage, 2, 128, 106) {
         public boolean mayPlace(ItemStack s) {
            return false;
         }
      });

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 151 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(inv, col, 8 + col * 18, 209));
      }
   }

   public int fillWork() {
      return this.data.get(4);
   }

   public int oil() {
      return this.data.get(0);
   }

   public int fuelLeft() {
      return this.data.get(1);
   }

   public int cycle() {
      return Math.max(1, this.data.get(2));
   }

   public int status() {
      return this.data.get(3);
   }

   public boolean stillValid(Player p) {
      return p == this.viewer && (this.entity == null || p instanceof ServerPlayer sp && OilMachine.eligible(sp, this.entity));
   }

   public void clicked(int slot, int button, ContainerInput type, Player p) {
      if (this.stillValid(p)) {
         super.clicked(slot, button, type, p);
      }
   }

   public ItemStack quickMoveStack(Player p, int i) {
      if (this.stillValid(p) && i >= 0 && i < this.slots.size()) {
         Slot slot = (Slot)this.slots.get(i);
         if (!slot.hasItem()) {
            return ItemStack.EMPTY;
         }

         ItemStack stack = slot.getItem();
         ItemStack copy = stack.copy();
         if (i < 3) {
            if (!this.moveItemStackTo(stack, 3, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is(JurassicContent.item("amber"))) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
               return ItemStack.EMPTY;
            }
         } else {
            if (!stack.is(Items.BUCKET)) {
               return ItemStack.EMPTY;
            }

            if (!this.moveItemStackTo(stack, 1, 2, false)) {
               return ItemStack.EMPTY;
            }
         }

         if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }

         slot.onTake(p, stack);
         return copy;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public void broadcastChanges() {
      if (this.entity != null && !this.stillValid(this.viewer)) {
         ((ServerPlayer)this.viewer).closeContainer();
      } else {
         super.broadcastChanges();
      }
   }
}
