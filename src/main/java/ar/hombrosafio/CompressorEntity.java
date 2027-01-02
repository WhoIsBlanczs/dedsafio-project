package ar.hombrosafio;

import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.jurasico.JurassicContent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.RecipeManager.CachedCheck;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class CompressorEntity extends BlockEntity {
   final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
   UUID owner;
   private String salt = "";
   private String hash = "";
   boolean locked;
   long revision;
   long lockedUntil;
   int failures;
   int work;
   int processed;
   int amberUsed;
   CompressorRecipe active;
   private CompressorRecipe lastRecipe;
   private final CachedCheck<SingleRecipeInput, CompressorRecipe> recipeCheck = RecipeManager.createCheck(CompressorRecipe.TYPE);

   public CompressorEntity(BlockPos pos, BlockState state) {
      super(Compressor.TYPE, pos, state);
   }

   CompressorRecipe candidate() {
      if (this.active != null) {
         return this.active;
      } else {
         return this.level instanceof ServerLevel server && !((ItemStack)this.items.get(0)).isEmpty()
            ? (CompressorRecipe)this.recipeCheck
               .getRecipeFor(new SingleRecipeInput((ItemStack)this.items.get(0)), server)
               .map(RecipeHolder::value)
               .orElse(null)
            : null;
      }
   }

   CompressorRecipe displayRecipe() {
      if (this.active != null) {
         return this.active;
      } else {
         return this.lastRecipe != null
               && !((ItemStack)this.items.get(2)).isEmpty()
               && ItemStack.isSameItemSameComponents((ItemStack)this.items.get(2), this.result(this.lastRecipe))
            ? this.lastRecipe
            : this.candidate();
      }
   }

   boolean accepts(ItemStack stack) {
      return this.active != null
         ? this.active.input().test(stack)
         : this.level instanceof ServerLevel server && this.recipeCheck.getRecipeFor(new SingleRecipeInput(stack), server).isPresent();
   }

   int crystals() {
      return ((ItemStack)this.items.get(0)).getCount();
   }

   ItemStack result(CompressorRecipe recipe) {
      return recipe == null ? ItemStack.EMPTY : recipe.assemble(new SingleRecipeInput((ItemStack)this.items.get(0)), this.level.registryAccess());
   }

   boolean outputRoom(CompressorRecipe recipe) {
      ItemStack result = this.result(recipe);
      ItemStack out = (ItemStack)this.items.get(2);
      return !result.isEmpty()
         && result.getCount() <= result.getMaxStackSize()
         && (out.isEmpty() || ItemStack.isSameItemSameComponents(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize());
   }

   boolean outputRoom() {
      return this.outputRoom(this.candidate());
   }

   boolean hasInput() {
      return this.active != null && this.active.input().test((ItemStack)this.items.get(0));
   }

   int amberNeeded() {
      return this.active == null ? 0 : (int)(((long)(this.work + 1) * this.active.amber + this.active.duration - 1L) / this.active.duration);
   }

   boolean hasFuel() {
      return this.active != null && (this.amberNeeded() <= this.amberUsed || ((ItemStack)this.items.get(1)).is(JurassicContent.item("amber")));
   }

   int status() {
      return this.active == null
         ? (this.candidate() != null && !this.outputRoom(this.candidate()) ? 4 : 0)
         : (!this.outputRoom() ? 4 : (!this.hasInput() ? 2 : (!this.hasFuel() ? 3 : 1)));
   }

   void protect(String pin) {
      this.salt = PinChestEntity.newSalt();
      this.hash = PinChestEntity.hash(this.salt, pin);
      this.locked = true;
      this.revision++;
      this.failures = 0;
      this.setChanged();
      this.syncLock();
   }

   void unprotect() {
      this.locked = false;
      this.salt = "";
      this.hash = "";
      this.revision++;
      this.failures = 0;
      this.lockedUntil = 0L;
      this.setChanged();
      this.syncLock();
   }

   boolean matches(String pin) {
      return !this.hash.isEmpty()
         && MessageDigest.isEqual(this.hash.getBytes(StandardCharsets.US_ASCII), PinChestEntity.hash(this.salt, pin).getBytes(StandardCharsets.US_ASCII));
   }

   private void syncLock() {
      this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
   }

   boolean owner(ServerPlayer player) {
      return player.getUUID().equals(this.owner);
   }

   static void tick(Level level, BlockPos pos, BlockState state, CompressorEntity e) {
      if (!level.isClientSide() && Compressor.intact(level, pos)) {
         boolean running = false;
         if (e.active == null) {
            CompressorRecipe recipe = e.candidate();
            if (recipe != null && e.outputRoom(recipe)) {
               e.active = recipe;
               e.work = 0;
               e.processed = 0;
               e.amberUsed = 0;
               e.setChanged();
            }
         }

         if (e.active != null && e.status() == 1) {
            CompressorRecipe recipe = e.active;
            int fuelNeeded = e.amberNeeded();
            if (fuelNeeded > e.amberUsed) {
               ((ItemStack)e.items.get(1)).shrink(1);
               e.amberUsed = fuelNeeded;
            }

            running = true;
            e.work++;
            int target = (int)((long)e.work * recipe.count / recipe.duration);
            if (target > e.processed) {
               ((ItemStack)e.items.get(0)).shrink(1);
               e.processed++;
               level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.35F, 1.1F);
            }

            if (e.work >= recipe.duration) {
               ItemStack result = e.result(recipe);
               if (((ItemStack)e.items.get(2)).isEmpty()) {
                  e.items.set(2, result);
               } else {
                  ((ItemStack)e.items.get(2)).grow(result.getCount());
               }

               e.lastRecipe = recipe;
               e.active = null;
               e.work = 0;
               e.processed = 0;
               e.amberUsed = 0;
            }

            e.setChanged();
         }

         if ((Boolean)state.getValue(CompressorBlock.RUNNING) != running) {
            Compressor.setRunning(level, pos, running);
         }
      }
   }

   protected void saveAdditional(net.minecraft.nbt.CompoundTag out$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueOutput out = new ValueOutput(out$, r$);
      super.saveAdditional(out$, r$);
      ar.hombrosafio.compat.P.saveAllItems(out, this.items);
      if (this.owner != null) {
         out.putString("Owner", this.owner.toString());
      }

      out.putBoolean("Locked", this.locked);
      out.putString("Salt", this.salt);
      out.putString("PinHash", this.hash);
      out.putLong("Revision", this.revision);
      out.putInt("Failures", this.failures);
      out.putLong("LockedUntil", this.lockedUntil);
      out.putInt("Work", this.work);
      out.putInt("Processed", this.processed);
      out.putInt("AmberUsed", this.amberUsed);
      if (this.active != null) {
         out.store("BatchRecipe", CompressorRecipe.CODEC.codec(), this.active);
      }

      if (this.lastRecipe != null) {
         out.store("LastRecipe", CompressorRecipe.CODEC.codec(), this.lastRecipe);
      }
   }

   protected void loadAdditional(net.minecraft.nbt.CompoundTag in$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueInput in = new ValueInput(in$, r$);
      super.loadAdditional(in$, r$);
      this.items.clear();
      ar.hombrosafio.compat.P.loadAllItems(in, this.items);

      try {
         this.owner = UUID.fromString(in.getStringOr("Owner", ""));
      } catch (IllegalArgumentException ignored) {
         this.owner = null;
      }

      this.locked = in.getBooleanOr("Locked", false);
      this.salt = in.getStringOr("Salt", "");
      this.hash = in.getStringOr("PinHash", "");
      this.revision = in.getLongOr("Revision", 0L);
      this.failures = in.getIntOr("Failures", 0);
      this.lockedUntil = in.getLongOr("LockedUntil", 0L);
      this.active = (CompressorRecipe)in.read("BatchRecipe", CompressorRecipe.CODEC.codec()).orElse(null);
      this.lastRecipe = (CompressorRecipe)in.read("LastRecipe", CompressorRecipe.CODEC.codec()).orElse(null);
      this.work = this.active == null ? 0 : Math.clamp(in.getIntOr("Work", 0), 0, this.active.duration - 1);
      this.processed = this.active == null ? 0 : Math.clamp(in.getIntOr("Processed", 0), 0, this.active.count - 1);
      this.amberUsed = this.active == null ? 0 : Math.clamp(in.getIntOr("AmberUsed", 0), 0, this.active.amber);
   }

   public CompoundTag getUpdateTag(Provider registries) {
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("Locked", this.locked);
      return tag;
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
