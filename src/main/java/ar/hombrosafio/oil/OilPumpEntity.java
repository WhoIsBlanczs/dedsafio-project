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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class OilPumpEntity extends BlockEntity {
   public static final int CAPACITY = 8000;
   public final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
   public static final int FILL_TICKS = 60;
   public int oil;
   public int fuelLeft;
   public int fillWork;
   public int cycle = 600;

   public OilPumpEntity(BlockPos p, BlockState s) {
      super(OilMachine.TYPE, p, s);
   }

   public int status() {
      if (!(this.level instanceof ServerLevel l && OilMachine.intact(l, this.worldPosition, (Direction)this.getBlockState().getValue(OilPumpBlock.FACING)))) {
         return 5;
      } else if (!OilFields.usable(l, this.worldPosition)) {
         return 2;
      } else if (this.oil >= 8000) {
         return 4;
      } else {
         return this.fuelLeft == 0 && !((ItemStack)this.items.get(0)).is(JurassicContent.item("amber")) ? 3 : 1;
      }
   }

   public static void tick(Level l, BlockPos p, BlockState s, OilPumpEntity e) {
      if (l instanceof ServerLevel level && OilMachine.intact(l, p, (Direction)s.getValue(OilPumpBlock.FACING))) {
         boolean changed = false;
         boolean running = false;
         ItemStack output = (ItemStack)e.items.get(2);
         if (e.oil >= 1000
            && ((ItemStack)e.items.get(1)).is(Items.BUCKET)
            && (output.isEmpty() || output.is(OilMachine.CRUDE) && output.getCount() < output.getMaxStackSize())) {
            e.fillWork++;
            changed = true;
            if (e.fillWork >= 60) {
               ((ItemStack)e.items.get(1)).shrink(1);
               if (output.isEmpty()) {
                  e.items.set(2, new ItemStack(OilMachine.CRUDE));
               } else {
                  output.grow(1);
               }

               e.oil -= 1000;
               e.fillWork = 0;
               level.playSound(null, p, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.5F, 0.7F);
            }
         } else if (e.fillWork != 0) {
            e.fillWork = 0;
            changed = true;
         }

         if (OilFields.usable(level, p) && e.oil < 8000) {
            if (e.fuelLeft == 0 && ((ItemStack)e.items.get(0)).is(JurassicContent.item("amber"))) {
               ((ItemStack)e.items.get(0)).shrink(1);
               e.cycle = OilFields.cycleTicks();
               e.fuelLeft = e.cycle;
               changed = true;
            }

            if (e.fuelLeft > 0) {
               int done = e.cycle - e.fuelLeft;
               int delta = (done + 1) * 1000 / e.cycle - done * 1000 / e.cycle;
               if (e.oil + delta <= 8000) {
                  e.oil += delta;
                  e.fuelLeft--;
                  changed = true;
                  running = true;
               }
            }
         }

         if (changed) {
            e.setChanged();
         }

         if ((Boolean)s.getValue(OilPumpBlock.RUNNING) != running) {
            boolean active = running;
            OilMachine.edit(() -> l.setBlock(p, (BlockState)s.setValue(OilPumpBlock.RUNNING, active), 3));
         }
      }
   }

   protected void saveAdditional(net.minecraft.nbt.CompoundTag out$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueOutput out = new ValueOutput(out$, r$);
      super.saveAdditional(out$, r$);
      ContainerHelper.saveAllItems(out, this.items);
      out.putInt("Oil", this.oil);
      out.putInt("FuelLeft", this.fuelLeft);
      out.putInt("Cycle", this.cycle);
      out.putInt("FillWork", this.fillWork);
   }

   protected void loadAdditional(net.minecraft.nbt.CompoundTag in$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueInput in = new ValueInput(in$, r$);
      super.loadAdditional(in$, r$);
      this.items.clear();
      ContainerHelper.loadAllItems(in, this.items);
      this.oil = Math.clamp(in.getIntOr("Oil", 0), 0, 8000);
      this.cycle = Math.clamp(in.getIntOr("Cycle", 600), 20, 12000);
      this.fuelLeft = Math.clamp(in.getIntOr("FuelLeft", 0), 0, this.cycle);
      this.fillWork = Math.clamp(in.getIntOr("FillWork", 0), 0, 59);
   }

   public CompoundTag getUpdateTag(Provider registries) {
      return new CompoundTag();
   }
}
