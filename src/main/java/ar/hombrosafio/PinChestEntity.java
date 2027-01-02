package ar.hombrosafio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class PinChestEntity extends BlockEntity {
   private static final SecureRandom RANDOM = new SecureRandom();
   private final NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
   private UUID owner;
   private UUID vault;
   private BlockPos partner;
   private String salt = "";
   private String hash = "";
   private String name = "";
   private int failures;
   private int pinLength = 4;
   private boolean trapped;
   private final Set<UUID> viewers = new HashSet();
   private final ChestLidController lid = new ChestLidController();
   private boolean clientOpen;
   private long lockedUntil;

   boolean legacyPin() {
      return this.pinLength != 4;
   }

   void markFourDigits() {
      this.pinLength = 4;
      this.setChanged();
   }

   boolean trapped() {
      return this.trapped;
   }

   void trapped(boolean value) {
      this.trapped = value;
      this.setChanged();
   }

   public float openness(float partial) {
      return this.lid.getOpenness(partial);
   }

   int viewerCount() {
      return this.viewers.size();
   }

   void startViewing(ServerPlayer player) {
      if (this.viewers.add(player.getUUID())) {
         this.publishViewers(this.viewers.size() - 1);
      }
   }

   void stopViewing(ServerPlayer player) {
      int before = this.viewers.size();
      if (this.viewers.remove(player.getUUID())) {
         this.publishViewers(before);
      }
   }

   private void publishViewers(int before) {
      if (this.level != null && !this.level.isClientSide()) {
         this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, this.viewers.size());
         if (before == 0 != (this.viewers.size() == 0) && this.getBlockState().getValue(PinChestBlock.TYPE) != ChestType.LEFT) {
            this.level
               .playSound(
                  null,
                  this.worldPosition,
                  this.viewers.isEmpty() ? SoundEvents.CHEST_CLOSE : SoundEvents.CHEST_OPEN,
                  SoundSource.BLOCKS,
                  0.5F,
                  0.9F + this.level.getRandom().nextFloat() * 0.1F
               );
         }
      }
   }

   public static void tick(Level level, BlockPos pos, BlockState state, PinChestEntity chest) {
      if (level.isClientSide()) {
         chest.lid.shouldBeOpen(chest.clientOpen);
         chest.lid.tickLid();
      } else if (level.getGameTime() % 20L == 0L) {
         int before = chest.viewers.size();
         chest.viewers.removeIf(id -> {
            ServerPlayer p = ((ServerLevel)level).getServer().getPlayerList().getPlayer(id);
            return p == null || !ProtectedChests.isViewing(p, chest);
         });
         if (before != chest.viewers.size()) {
            chest.publishViewers(before);
         }
      }
   }

   public boolean triggerEvent(int id, int value) {
      if (id == 1) {
         this.clientOpen = value > 0;
         this.lid.shouldBeOpen(this.clientOpen);
         return true;
      } else {
         return super.triggerEvent(id, value);
      }
   }

   public PinChestEntity(BlockPos pos, BlockState state) {
      super(ProtectedChests.ENTITY_TYPE, pos, state);
   }

   void initialize(UUID owner, UUID vault, BlockPos partner, String salt, String hash, String name, List<ItemStack> contents) {
      this.owner = owner;
      this.vault = vault;
      this.partner = partner;
      this.salt = salt;
      this.hash = hash;
      this.name = name;

      for (int i = 0; i < 27; i++) {
         this.items.set(i, ((ItemStack)contents.get(i)).copy());
      }

      this.setChanged();
   }

   static String newSalt() {
      byte[] bytes = new byte[24];
      RANDOM.nextBytes(bytes);
      return HexFormat.of().formatHex(bytes);
   }

   static String hash(String salt, String pin) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((salt + ":" + pin).getBytes(StandardCharsets.UTF_8)));
      } catch (NoSuchAlgorithmException e) {
         throw new IllegalStateException(e);
      }
   }

   boolean matches(String pin) {
      return !this.hash.isEmpty()
         && MessageDigest.isEqual(this.hash.getBytes(StandardCharsets.US_ASCII), hash(this.salt, pin).getBytes(StandardCharsets.US_ASCII));
   }

   UUID vault() {
      return this.vault;
   }

   UUID owner() {
      return this.owner;
   }

   BlockPos partner() {
      return this.partner;
   }

   String storedName() {
      return this.name;
   }

   ItemStack storedItem(int slot) {
      return (ItemStack)this.items.get(slot);
   }

   ItemStack removeItem(int slot, int count) {
      ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
      this.setChanged();
      return result;
   }

   ItemStack takeItem(int slot) {
      ItemStack result = ContainerHelper.takeItem(this.items, slot);
      this.setChanged();
      return result;
   }

   void putItem(int slot, ItemStack stack) {
      this.items.set(slot, stack);
      this.setChanged();
   }

   long waitTicks(long now) {
      return Math.max(0L, this.lockedUntil - now);
   }

   void recordFailure(long now) {
      if (++this.failures >= 5) {
         this.failures = 0;
         this.lockedUntil = now + 1200L;
      }

      this.setChanged();
   }

   void resetFailures() {
      this.failures = 0;
      this.lockedUntil = 0L;
      this.setChanged();
   }

   protected void saveAdditional(net.minecraft.nbt.CompoundTag out$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueOutput out = new ValueOutput(out$, r$);
      super.saveAdditional(out$, r$);
      ContainerHelper.saveAllItems(out, this.items);
      if (this.owner != null) {
         out.putString("Owner", this.owner.toString());
      }

      if (this.vault != null) {
         out.putString("Vault", this.vault.toString());
      }

      if (this.partner != null) {
         out.putLong("Partner", this.partner.asLong());
      }

      out.putString("Salt", this.salt);
      out.putString("PinHash", this.hash);
      out.putString("ChestName", this.name);
      out.putInt("PinLength", this.pinLength);
      out.putBoolean("Trapped", this.trapped);
      out.putInt("Failures", this.failures);
      out.putLong("LockedUntil", this.lockedUntil);
   }

   protected void loadAdditional(net.minecraft.nbt.CompoundTag in$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueInput in = new ValueInput(in$, r$);
      super.loadAdditional(in$, r$);
      this.items.clear();
      ContainerHelper.loadAllItems(in, this.items);
      this.owner = uuid(in.getStringOr("Owner", ""));
      this.vault = uuid(in.getStringOr("Vault", ""));
      this.partner = (BlockPos)in.getLong("Partner").map(BlockPos::of).orElse(null);
      this.salt = in.getStringOr("Salt", "");
      this.hash = in.getStringOr("PinHash", "");
      this.name = in.getStringOr("ChestName", "");
      this.pinLength = in.getIntOr("PinLength", 0);
      this.trapped = in.getBooleanOr("Trapped", false);
      this.clientOpen = in.getBooleanOr("Open", false);
      this.failures = in.getIntOr("Failures", 0);
      this.lockedUntil = in.getLongOr("LockedUntil", 0L);
   }

   private static UUID uuid(String value) {
      try {
         return UUID.fromString(value);
      } catch (IllegalArgumentException e) {
         return null;
      }
   }

   public CompoundTag getUpdateTag(Provider registries) {
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("Open", !this.viewers.isEmpty());
      return tag;
   }
}
