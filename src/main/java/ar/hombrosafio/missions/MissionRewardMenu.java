package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.RewardContents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class MissionRewardMenu extends AbstractContainerMenu {
   private static final int CAPACITY = 27;
   public static final int GRID_X = 15;
   public static final int GRID_Y = 45;
   public static final int INVENTORY_Y = 125;
   private final boolean client;
   private final ServerPlayer owner;
   private final ServerLevel level;
   private final DailyMissionData data;
   private final String storageKey;
   private final BlockPos pos;
   private final boolean editor;
   private final MissionRewardMenu.Storage storage;
   private boolean active = true;

   public MissionRewardMenu(int id, Inventory inventory, DailyMissionData data, String storageKey, BlockPos pos, boolean editor) {
      super(DailyMissions.REWARD_MENU, id);
      this.client = false;
      this.owner = (ServerPlayer)inventory.player;
      this.level = ((net.minecraft.server.level.ServerLevel)this.owner.level());
      this.data = data;
      this.storageKey = storageKey;
      this.pos = pos == null ? null : pos.immutable();
      this.editor = editor;
      this.storage = new MissionRewardMenu.Storage();
      RewardContents contents = (RewardContents)(editor ? data.rewardTemplates : data.rewards).get(storageKey);
      if (contents != null) {
         for (int i = 0; i < 27; i++) {
            this.storage.getItems().set(i, ((ItemStack)contents.items().get(i)).copy());
         }
      }

      this.addSlots(inventory);
   }

   public MissionRewardMenu(int id, Inventory inventory, Boolean editor) {
      super(DailyMissions.REWARD_MENU, id);
      this.client = true;
      this.owner = null;
      this.level = null;
      this.data = null;
      this.storageKey = "";
      this.pos = null;
      this.editor = editor;
      this.storage = new MissionRewardMenu.Storage();
      this.addSlots(inventory);
   }

   public boolean editor() {
      return this.editor;
   }

   private void addSlots(Inventory inventory) {
      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(this.storage, col + row * 9, 15 + col * 18, 45 + row * 18) {
               public boolean mayPlace(ItemStack stack) {
                  return MissionRewardMenu.this.editor && MissionRewardMenu.this.stillValid(MissionRewardMenu.this.owner);
               }

               public boolean mayPickup(Player player) {
                  return MissionRewardMenu.this.stillValid(player);
               }

               public ItemStack safeClone(Player player) {
                  return MissionRewardMenu.this.editor && MissionRewardMenu.this.stillValid(player) ? (player.hasInfiniteMaterials() && this.hasItem() ? this.getItem().copyWithCount(this.getItem().getMaxStackSize()) : ItemStack.EMPTY) : ItemStack.EMPTY;
               }
            });
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 15 + col * 18, 125 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(inventory, col, 15 + col * 18, 183));
      }
   }

   public boolean stillValid(Player player) {
      if (this.client) {
         return this.active;
      }

      if (this.active && player == this.owner && this.owner.level() == this.level) {
         if (this.pos == null ? this.editor && this.owner.isAlive() : MissionRewards.atPedestal(this.owner, this.pos)) {
            if (this.editor) {
               return MissionRewards.canEdit(this.owner)
                  && this.owner.getUUID().equals(this.data.editors.get(this.storageKey))
                  && this.data.hasMission(this.storageKey);
            }

            Claim claim = (Claim)this.data.claims.get(this.storageKey);
            return claim != null
               && claim.submitted()
               && claim.player().equals(this.owner.getUUID().toString())
               && this.data.rewards.containsKey(this.storageKey);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void clicked(int slot, int button, ClickType input, Player player) {
      if (this.stillValid(player) && (slot >= 0 || slot == -999) && slot < this.slots.size() && (this.editor || input != ClickType.CLONE)) {
         if (slot >= 0 || input == ClickType.PICKUP || input == ClickType.QUICK_CRAFT) {
            super.clicked(slot, button, input, player);
            this.storage.setChanged();
         }
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      if (this.stillValid(player) && index >= 0 && index < this.slots.size() && (this.editor || index < 27)) {
         Slot slot = (Slot)this.slots.get(index);
         if (slot.hasItem() && slot.mayPickup(player)) {
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (index < 27) {
               if (!this.moveItemStackTo(stack, 27, this.slots.size(), true)) {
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

   public boolean canDragTo(Slot slot) {
      return (this.editor || slot.container != this.storage) && super.canDragTo(slot);
   }

   public void removed(Player player) {
      if (this.client) {
         this.active = false;
         super.removed(player);
      } else if (player == this.owner && this.active) {
         if (this.editor) {
            if (MissionRewards.canEdit(this.owner)
               && this.owner.getUUID().equals(this.data.editors.get(this.storageKey))
               && this.data.hasMission(this.storageKey)) {
               this.data.putTemplate(this.storageKey, this.storage.getItems());
               P.sendOverlayMessage(this.owner, Component.literal("§aPremios guardados. Las recompensas ya asignadas a jugadores conservan su contenido."));
            } else {
               P.sendOverlayMessage(this.owner, Component.literal("§eLa edición se cerró sin guardar: la misión o tus permisos cambiaron."));
            }

            this.data.editors.remove(this.storageKey, this.owner.getUUID());
         } else {
            this.storage.setChanged();
         }

         this.active = false;
         super.removed(player);
         if (this.editor && this.pos == null && !this.owner.hasDisconnected()) {
            MissionAdmin.open(this.owner, "Premios guardados.");
         }
      }
   }

   private final class Storage extends SimpleContainer {
      Storage() {
         super(27);
      }

      public boolean stillValid(Player player) {
         return MissionRewardMenu.this.stillValid(player);
      }

      public boolean canPlaceItem(int slot, ItemStack stack) {
         return MissionRewardMenu.this.editor && MissionRewardMenu.this.stillValid(MissionRewardMenu.this.owner);
      }

      public ItemStack removeItemNoUpdate(int slot) {
         ItemStack taken = super.removeItemNoUpdate(slot);
         if (!taken.isEmpty()) {
            this.setChanged();
         }

         return taken;
      }

      public void setChanged() {
         if (!MissionRewardMenu.this.client && MissionRewardMenu.this.active && !MissionRewardMenu.this.editor) {
            Claim claim = (Claim)MissionRewardMenu.this.data.claims.get(MissionRewardMenu.this.storageKey);
            if (claim != null && claim.submitted() && claim.player().equals(MissionRewardMenu.this.owner.getUUID().toString())) {
               MissionRewardMenu.this.data.putReward(MissionRewardMenu.this.storageKey, this.getItems());
            }
         }
      }
   }
}
