package ar.hombrosafio;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class DormantMerchantBlockEntity extends BlockEntity {
   private ItemStack figure = ItemStack.EMPTY;

   public DormantMerchantBlockEntity(BlockPos pos, BlockState state) {
      super(GreenMerchants.DORMANT_BLOCK_ENTITY_TYPE, pos, state);
   }

   public void storeFigure(ItemStack stack) {
      this.figure = stack.copyWithCount(1);
      this.setChanged();
   }

   public ItemStack collectedItem() {
      return this.figure.isEmpty() ? new ItemStack(GreenMerchants.DORMANT_ITEM) : this.figure.copyWithCount(1);
   }

   protected void saveAdditional(ValueOutput output) {
      super.saveAdditional(output);
      if (!this.figure.isEmpty()) {
         output.store("MerchantFigure", ItemStack.CODEC, this.figure);
      }
   }

   protected void loadAdditional(ValueInput input) {
      super.loadAdditional(input);
      this.figure = (ItemStack)input.read("MerchantFigure", ItemStack.CODEC)
         .filter(stack -> stack.is(GreenMerchants.DORMANT_ITEM))
         .map(stack -> stack.copyWithCount(1))
         .orElse(ItemStack.EMPTY);
   }
}
