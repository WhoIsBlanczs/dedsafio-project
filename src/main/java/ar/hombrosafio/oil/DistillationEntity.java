package ar.hombrosafio.oil;

import ar.hombrosafio.jurasico.JurassicContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class DistillationEntity extends BlockEntity {
   public static final int BATCH_TICKS = 100;
   public static final int YIELD = 1000;
   public static final int CANISTER_CAPACITY = 5000;
   public static final int CAPACITY = 20000;
   public static final int MIN_TAR = 4;
   public static final int MAX_TAR = 9;
   public final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
   public int gasoline;
   public int work;
   public int tarYield;
   public boolean batch;

   public DistillationEntity(BlockPos p, BlockState s) {
      super(Distillation.TYPE, p, s);
   }

   private boolean room(int slot, Item item, int count) {
      ItemStack s = (ItemStack)this.items.get(slot);
      return s.isEmpty() ? count <= item.getDefaultInstance().getMaxStackSize() : s.is(item) && s.getCount() <= s.getMaxStackSize() - count;
   }

   public boolean outputRoom() {
      return this.gasoline <= 19000 && this.room(2, Distillation.TAR, this.batch ? this.tarYield : 9) && this.room(3, Items.BUCKET, 1);
   }

   public int status() {
      if (!this.outputRoom()) {
         return 3;
      } else if (this.batch) {
         return 1;
      } else if (!((ItemStack)this.items.get(1)).is(OilMachine.CRUDE)) {
         return 2;
      } else {
         return !((ItemStack)this.items.get(0)).is(JurassicContent.item("amber")) ? 4 : 1;
      }
   }

   public static void tick(Level l, BlockPos p, BlockState s, DistillationEntity e) {
      if (l instanceof ServerLevel level && Distillation.intact(l, p, (Direction)s.getValue(DistillationBlock.FACING))) {
         boolean changed = false;
         boolean running = false;
         if (e.outputRoom()) {
            if (!e.batch && ((ItemStack)e.items.get(0)).is(JurassicContent.item("amber")) && ((ItemStack)e.items.get(1)).is(OilMachine.CRUDE)) {
               e.tarYield = level.getRandom().nextInt(4, 10);
               ((ItemStack)e.items.get(0)).shrink(1);
               ((ItemStack)e.items.get(1)).shrink(1);
               e.batch = true;
               e.work = 0;
               changed = true;
            }

            if (e.batch) {
               running = true;
               e.work++;
               changed = true;
               if (e.work >= 100) {
                  e.gasoline += 1000;
                  e.add(2, Distillation.TAR, e.tarYield);
                  e.add(3, Items.BUCKET, 1);
                  e.batch = false;
                  e.work = 0;
                  e.tarYield = 0;
               }

               if (level.getGameTime() % 80L == 0L) {
                  level.playSound(null, p, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.35F, 0.9F + level.getRandom().nextFloat() * 0.2F);
               }
            }
         }

         if (changed) {
            e.setChanged();
         }

         if ((Boolean)s.getValue(DistillationBlock.RUNNING) != running) {
            boolean active = running;
            OilMachine.edit(() -> l.setBlock(p, (BlockState)s.setValue(DistillationBlock.RUNNING, active), 3));
         }
      }
   }

   private void add(int slot, Item item, int count) {
      if (((ItemStack)this.items.get(slot)).isEmpty()) {
         this.items.set(slot, new ItemStack(item, count));
      } else {
         ((ItemStack)this.items.get(slot)).grow(count);
      }
   }

   protected void saveAdditional(net.minecraft.nbt.CompoundTag out$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueOutput out = new ValueOutput(out$, r$);
      super.saveAdditional(out$, r$);
      ContainerHelper.saveAllItems(out, this.items);
      out.putInt("Gasoline", this.gasoline);
      out.putInt("Work", this.work);
      out.putBoolean("Batch", this.batch);
      out.putInt("TarYield", this.tarYield);
   }

   protected void loadAdditional(net.minecraft.nbt.CompoundTag in$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueInput in = new ValueInput(in$, r$);
      super.loadAdditional(in$, r$);
      this.items.clear();
      ContainerHelper.loadAllItems(in, this.items);
      this.gasoline = Math.clamp(in.getIntOr("Gasoline", 0), 0, 20000);
      this.batch = in.getBooleanOr("Batch", false);
      this.work = this.batch ? Math.clamp(in.getIntOr("Work", 0), 0, 99) : 0;
      this.tarYield = this.batch ? Math.clamp(in.getIntOr("TarYield", 4), 4, 9) : 0;
   }

   public CompoundTag getUpdateTag(Provider registries) {
      return new CompoundTag();
   }
}
