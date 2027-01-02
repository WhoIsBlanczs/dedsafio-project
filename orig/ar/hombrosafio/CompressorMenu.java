package ar.hombrosafio;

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

public final class CompressorMenu extends AbstractContainerMenu {
   final CompressorEntity entity;
   private final Player viewer;
   private final long revision;
   private final Container storage;
   private final ContainerData data;
   private CompressorRecipe displayedRecipe;
   private final SimpleContainer preview = new SimpleContainer(1);

   public CompressorMenu(int id, Inventory inventory) {
      this(id, inventory, null);
   }

   CompressorMenu(int id, Inventory inventory, final CompressorEntity entity) {
      super(Compressor.MENU, id);
      this.entity = entity;
      this.viewer = inventory.player;
      this.revision = entity == null ? 0L : entity.revision;
      this.storage = entity == null ? new SimpleContainer(3) : new SimpleContainer(3) {
         public ItemStack getItem(int slot) {
            return (ItemStack)entity.items.get(slot);
         }

         public ItemStack removeItem(int slot, int count) {
            if (!this.stillValid(CompressorMenu.this.viewer)) {
               return ItemStack.EMPTY;
            }

            ItemStack result = ContainerHelper.removeItem(entity.items, slot, count);
            this.setChanged();
            return result;
         }

         public ItemStack removeItemNoUpdate(int slot) {
            return this.stillValid(CompressorMenu.this.viewer) ? ContainerHelper.takeItem(entity.items, slot) : ItemStack.EMPTY;
         }

         public void setItem(int slot, ItemStack stack) {
            if (this.stillValid(CompressorMenu.this.viewer)) {
               entity.items.set(slot, stack.copyWithCount(Math.min(64, stack.getCount())));
               this.setChanged();
            }
         }

         public void setChanged() {
            entity.setChanged();
         }

         public boolean stillValid(Player p) {
            return CompressorMenu.this.stillValid(p);
         }

         public boolean isEmpty() {
            return entity.items.stream().allMatch(ItemStack::isEmpty);
         }

         public void clearContent() {
            if (this.stillValid(CompressorMenu.this.viewer)) {
               entity.items.clear();
               this.setChanged();
            }
         }
      };
      this.displayedRecipe = entity == null ? null : entity.displayRecipe();
      this.data = (ContainerData)(entity == null ? new SimpleContainerData(10) : new ContainerData() {
         public int get(int i) {
            CompressorRecipe recipe = CompressorMenu.this.displayedRecipe;

            return switch (i) {
               case 0 -> entity.work;
               case 1 -> entity.processed;
               case 2 -> entity.amberUsed;
               case 3 -> entity.active != null ? 1 : 0;
               case 4 -> entity.locked ? 1 : 0;
               case 5 -> entity.owner((ServerPlayer)CompressorMenu.this.viewer) && entity.locked ? 1 : 0;
               case 6 -> recipe == null ? 0 : recipe.count;
               case 7 -> recipe == null ? 1 : recipe.duration;
               case 8 -> recipe == null ? 0 : recipe.amber;
               case 9 -> entity.status();
               default -> 0;
            };
         }

         public void set(int i, int value) {
         }

         public int getCount() {
            return 10;
         }
      });
      this.addDataSlots(this.data);

      for (int i = 0; i < 3; i++) {
         int x = i == 1 ? 44 : 128;
         int y = i == 0 ? 43 : (i == 1 ? 69 : 106);
         this.addSlot(new Slot(this.storage, i, x, y) {
            public boolean mayPlace(ItemStack stack) {
               return this.index == 0 ? entity == null || entity.accepts(stack) : this.index == 1 && stack.is(JurassicContent.item("amber"));
            }
         });
      }

      this.addSlot(new Slot(this.preview, 0, -1000, -1000) {
         public boolean mayPlace(ItemStack stack) {
            return false;
         }

         public boolean mayPickup(Player player) {
            return false;
         }
      });

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 151 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(inventory, col, 8 + col * 18, 209));
      }
   }

   int progress() {
      return this.data.get(0);
   }

   int processed() {
      return this.data.get(1);
   }

   int amberUsed() {
      return this.data.get(2);
   }

   boolean batch() {
      return this.data.get(3) == 1;
   }

   boolean locked() {
      return this.data.get(4) == 1;
   }

   boolean owner() {
      return this.data.get(5) == 1;
   }

   int required() {
      return this.data.get(6);
   }

   int duration() {
      return Math.max(1, this.data.get(7));
   }

   int amberCost() {
      return this.data.get(8);
   }

   int status() {
      return this.data.get(9);
   }

   float unitProgress(float partial) {
      if (this.batch() && this.required() > 0) {
         int start = (int)(((long)this.processed() * this.duration() + this.required() - 1L) / this.required());
         int end = (int)(((long)(this.processed() + 1) * this.duration() + this.required() - 1L) / this.required());
         return Math.clamp(
            (this.progress() - start + (this.status() == 1 ? Math.min(1.0F, Math.max(0.0F, partial)) : 0.0F)) / Math.max(1, end - start), 0.0F, 1.0F
         );
      } else {
         return 0.0F;
      }
   }

   ItemStack preview() {
      return this.preview.getItem(0);
   }

   public boolean stillValid(Player p) {
      return p == this.viewer
         && (this.entity == null || p instanceof ServerPlayer sp && this.entity.revision == this.revision && Compressor.eligible(sp, this.entity));
   }

   public void clicked(int slot, int button, ContainerInput input, Player p) {
      if (slot != 3 && this.stillValid(p)) {
         super.clicked(slot, button, input, p);
      }
   }

   public ItemStack quickMoveStack(Player p, int index) {
      if (this.stillValid(p) && index != 3 && index >= 0 && index < this.slots.size()) {
         Slot slot = (Slot)this.slots.get(index);
         if (!slot.hasItem()) {
            return ItemStack.EMPTY;
         }

         ItemStack stack = slot.getItem();
         ItemStack before = stack.copy();
         if (index < 3) {
            if (!this.moveItemStackTo(stack, 4, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else if (this.entity != null && this.entity.accepts(stack)) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
               return ItemStack.EMPTY;
            }
         } else {
            if (!stack.is(JurassicContent.item("amber"))) {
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
         return before;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public boolean clickMenuButton(Player p, int button) {
      if (button == 0 && this.entity != null && p instanceof ServerPlayer sp && this.stillValid(p) && this.entity.owner(sp) && this.entity.locked) {
         Compressor.closeViewers(this.entity);
         this.entity.unprotect();
         Compressor.open(sp, this.entity);
         return true;
      } else {
         return false;
      }
   }

   public void broadcastChanges() {
      if (this.entity != null && !this.stillValid(this.viewer)) {
         ((ServerPlayer)this.viewer).closeContainer();
      } else {
         if (this.entity != null) {
            this.displayedRecipe = this.entity.displayRecipe();
            this.preview.setItem(0, this.entity.active != null && this.entity.processed > 0 ? this.entity.result(this.entity.active) : ItemStack.EMPTY);
         }

         super.broadcastChanges();
      }
   }
}
