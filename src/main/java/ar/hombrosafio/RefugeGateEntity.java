package ar.hombrosafio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class RefugeGateEntity extends BlockEntity {
   public static final int ANIMATION_TICKS = 60;
   private boolean closed;
   private float yaw;
   private float from;
   private long started = -1000L;

   public float yaw() {
      return this.yaw;
   }

   public boolean closed() {
      return this.closed;
   }

   public void yaw(float value) {
      if (this.yaw != value) {
         this.yaw = value;
         this.setChanged();
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public RefugeGateEntity(BlockPos pos, BlockState state) {
      super(RefugeBlocks.GATE_TYPE, pos, state);
   }

   public float closure(float partial) {
      long now = this.level == null ? this.started + 60L : this.level.getGameTime();
      float t = Math.clamp(((float)(now - this.started) + partial) / 60.0F, 0.0F, 1.0F);
      t = t * t * (3.0F - 2.0F * t);
      return this.from + ((this.closed ? 1.0F : 0.0F) - this.from) * t;
   }

   public void setClosed(boolean value, boolean animate) {
      this.from = animate ? this.closure(0.0F) : (value ? 1 : 0);
      this.closed = value;
      this.started = this.level.getGameTime();
      this.setChanged();
      this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
   }

   protected void saveAdditional(net.minecraft.nbt.CompoundTag out$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueOutput out = new ValueOutput(out$, r$);
      super.saveAdditional(out$, r$);
      out.putFloat("Yaw", this.yaw);
      out.putBoolean("Closed", this.closed);
      out.putFloat("From", this.from);
      out.putLong("Started", this.started);
   }

   protected void loadAdditional(net.minecraft.nbt.CompoundTag in$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueInput in = new ValueInput(in$, r$);
      super.loadAdditional(in$, r$);
      this.yaw = in.getFloatOr("Yaw", 0.0F);
      this.closed = in.getBooleanOr("Closed", false);
      this.from = in.getFloatOr("From", this.closed ? 1.0F : 0.0F);
      this.started = in.getLongOr("Started", -1000L);
   }

   public CompoundTag getUpdateTag(Provider registries) {
      CompoundTag tag = new CompoundTag();
      tag.putFloat("Yaw", this.yaw);
      tag.putBoolean("Closed", this.closed);
      tag.putFloat("From", this.from);
      tag.putLong("Started", this.started);
      return tag;
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
