package ar.hombrosafio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class SlotMachineEntity extends BlockEntity {
   private final int[] symbols = new int[]{0, 3, 6};
   private long started = -1L;
   private AABB cullBox;
   long lightSampleTick = Long.MIN_VALUE;
   int cachedRoomLight;

   public SlotMachineEntity(BlockPos pos, BlockState state) {
      super(Casino.ENTITY_TYPE, pos, state);
   }

   AABB cullBox() {
      if (this.cullBox == null) {
         this.cullBox = new AABB(this.worldPosition).inflate(1.2, 2.1, 1.2);
      }

      return this.cullBox;
   }

   int symbol(int reel) {
      return this.symbols[reel];
   }

   float animationTicks(float partial) {
      return this.started >= 0L && this.level != null ? Math.min(100.0F, Math.max(0.0F, (float)(this.level.getGameTime() - this.started) + partial)) : 100.0F;
   }

   void start(int[] result) {
      this.setSymbols(result);
      this.started = this.level.getGameTime();
      this.publish();
   }

   void settle() {
      this.started = -1L;
      this.publish();
   }

   void restoreSymbols(int[] result) {
      this.setSymbols(result);
      this.started = -1L;
      this.publish();
   }

   private void setSymbols(int[] result) {
      for (int i = 0; i < 3; i++) {
         this.symbols[i] = Casino.normalizeSymbol(result[i]);
      }
   }

   private void publish() {
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   protected void saveAdditional(net.minecraft.nbt.CompoundTag out$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueOutput out = new ValueOutput(out$, r$);
      super.saveAdditional(out$, r$);

      for (int i = 0; i < 3; i++) {
         out.putInt("Symbol" + i, this.symbols[i]);
      }
   }

   protected void loadAdditional(net.minecraft.nbt.CompoundTag in$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueInput in = new ValueInput(in$, r$);
      super.loadAdditional(in$, r$);

      for (int i = 0; i < 3; i++) {
         this.symbols[i] = Casino.normalizeSymbol(in.getIntOr("Symbol" + i, i * 3));
      }

      this.started = in.getLongOr("SpinStarted", -1L);
   }

   public CompoundTag getUpdateTag(Provider registries) {
      CompoundTag tag = new CompoundTag();

      for (int i = 0; i < 3; i++) {
         tag.putInt("Symbol" + i, this.symbols[i]);
      }

      tag.putLong("SpinStarted", this.started);
      return tag;
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
