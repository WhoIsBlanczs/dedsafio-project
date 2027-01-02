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

public final class DistillationMenu extends AbstractContainerMenu {
   public final DistillationEntity entity;
   private final Player viewer;
   private final Container storage;
   private final ContainerData data;

   public DistillationMenu(int id, Inventory inv) {
      this(id, inv, null);
   }

   public DistillationMenu(int id, Inventory inv, final DistillationEntity e) {
      super(Distillation.MENU, id);
      this.entity = e;
      this.viewer = inv.player;
      this.storage = e == null ? new SimpleContainer(4) : new SimpleContainer(4) {
         public ItemStack getItem(int i) {
            return (ItemStack)e.items.get(i);
         }

         public ItemStack removeItem(int i, int n) {
            if (!this.stillValid(DistillationMenu.this.viewer)) {
               return ItemStack.EMPTY;
            }

            ItemStack stack = ContainerHelper.removeItem(e.items, i, n);
            this.setChanged();
            return stack;
         }

         public ItemStack removeItemNoUpdate(int i) {
            return this.stillValid(DistillationMenu.this.viewer) ? ContainerHelper.takeItem(e.items, i) : ItemStack.EMPTY;
         }

         public void setItem(int i, ItemStack s) {
            if (this.stillValid(DistillationMenu.this.viewer)) {
               e.items.set(i, s.copyWithCount(Math.min(s.getCount(), s.getMaxStackSize())));
               this.setChanged();
            }
         }

         public void setChanged() {
            e.setChanged();
         }

         public boolean stillValid(Player p) {
            return DistillationMenu.this.stillValid(p);
         }

         public boolean isEmpty() {
            return e.items.stream().allMatch(ItemStack::isEmpty);
         }

         public void clearContent() {
            if (this.stillValid(DistillationMenu.this.viewer)) {
               e.items.clear();
               this.setChanged();
            }
         }
      };
      this.data = (ContainerData)(e == null ? new SimpleContainerData(4) : new ContainerData() {
         public int get(int i) {
            return switch (i) {
               case 0 -> e.gasoline;
               case 1 -> e.work;
               case 2 -> e.batch ? 1 : 0;
               default -> e.status();
            };
         }

         public void set(int i, int v) {
         }

         public int getCount() {
            return 4;
         }
      });
      this.addDataSlots(this.data);
      this.addSlot(new Slot(this.storage, 0, 26, 52) {
         public boolean mayPlace(ItemStack s) {
            return s.is(JurassicContent.item("amber"));
         }
      });
      this.addSlot(new Slot(this.storage, 1, 78, 78) {
         public boolean mayPlace(ItemStack s) {
            return s.is(OilMachine.CRUDE);
         }
      });
      this.addSlot(new Slot(this.storage, 2, 138, 114) {
         public boolean mayPlace(ItemStack s) {
            return false;
         }
      });
      this.addSlot(new Slot(this.storage, 3, 78, 114) {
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

   public int gasoline() {
      return this.data.get(0);
   }

   public int work() {
      return this.data.get(1);
   }

   public boolean batch() {
      return this.data.get(2) == 1;
   }

   public int status() {
      return this.data.get(3);
   }

   public boolean stillValid(Player p) {
      return p == this.viewer && (this.entity == null || p instanceof ServerPlayer sp && Distillation.eligible(sp, this.entity));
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
         if (i < 4) {
            if (!this.moveItemStackTo(stack, 4, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is(JurassicContent.item("amber"))) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
               return ItemStack.EMPTY;
            }
         } else {
            if (!stack.is(OilMachine.CRUDE)) {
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
