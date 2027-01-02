package ar.hombrosafio;

import ar.hombrosafio.ModerationTools.PinEditorStorage;
import ar.hombrosafio.auth.AuthManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.material.PushReaction;

public final class ProtectedChests {
   public static PinChestBlock BLOCK;
   public static Item KIT;
   public static BlockEntityType<PinChestEntity> ENTITY_TYPE;
   public static MenuType<PinChestMenu> SINGLE_MENU;
   public static MenuType<PinChestMenu> DOUBLE_MENU;
   private static final Map<UUID, ProtectedChests.Pending> PENDING = new HashMap();
   private static final ThreadLocal<Boolean> EDIT = ThreadLocal.withInitial(() -> false);

   private ProtectedChests() {
   }

   public static boolean internalEdit() {
      return (Boolean)EDIT.get();
   }

   public static void register() {
      if (BLOCK == null) {
         ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("hombrosafio", "protected_chest"));
         BLOCK = (PinChestBlock)Registry.register(
            BuiltInRegistries.BLOCK,
            blockKey,
            new PinChestBlock(
               Properties.of()
                  .setId(blockKey)
                  .strength(-1.0F, 3600000.0F)
                  .sound(SoundType.METAL)
                  .noOcclusion()
                  .noLootTable()
                  .pushReaction(PushReaction.IMMOVEABLE)
            )
         );
         ENTITY_TYPE = (BlockEntityType<PinChestEntity>)Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath("hombrosafio", "protected_chest"),
            new BlockEntityType(PinChestEntity::new, Set.of(BLOCK))
         );
         ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombrosafio", "chest_protection_kit"));
         KIT = (Item)Registry.register(
            BuiltInRegistries.ITEM, itemKey, new ChestProtectionItem(new net.minecraft.world.item.Item.Properties().setId(itemKey).stacksTo(16))
         );
         SINGLE_MENU = (MenuType<PinChestMenu>)Registry.register(
            BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath("hombrosafio", "pin_chest_single"),
            new MenuType((id, inv) -> new PinChestMenu(id, inv, 3), FeatureFlagSet.of())
         );
         DOUBLE_MENU = (MenuType<PinChestMenu>)Registry.register(
            BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath("hombrosafio", "pin_chest_double"),
            new MenuType((id, inv) -> new PinChestMenu(id, inv, 6), FeatureFlagSet.of())
         );
         CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyOutput)output -> output.accept(KIT));
         PayloadTypeRegistry.clientboundPlay().register(PinChestPayload.TYPE, PinChestPayload.CODEC);
         PayloadTypeRegistry.serverboundPlay().register(PinChestSubmitPayload.TYPE, PinChestSubmitPayload.CODEC);
         ServerPlayNetworking.registerGlobalReceiver(PinChestSubmitPayload.TYPE, (payload, context) -> context.server().execute(() -> {
            if (AuthManager.getInstance().isAuthenticated(context.player())) {
               submit(context.player(), payload);
            }
         }));
         ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> PENDING.remove(handler.player.getUUID()));
         ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> PENDING.clear());
         PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, entity) -> !state.is(BLOCK));
         UseBlockCallback.EVENT.register((UseBlockCallback)(player, level, hand, hit) -> {
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (player.getItemInHand(hand).is(KIT) && (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST))) {
               if (player instanceof ServerPlayer serverPlayer) {
                  requestSetup(serverPlayer, hit.getBlockPos(), hand);
               }

               return InteractionResult.SUCCESS;
            } else {
               return InteractionResult.PASS;
            }
         });
      }
   }

   static boolean eligible(ServerPlayer player, ServerLevel level, BlockPos pos) {
      return player.level() == level
         && player.isAlive()
         && !player.isSpectator()
         && AuthManager.getInstance().isAuthenticated(player.getUUID())
         && level.hasChunkAt(pos)
         && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 36.0;
   }

   public static void requestSetup(ServerPlayer player, BlockPos pos, InteractionHand hand) {
      if (player.level() instanceof ServerLevel level && eligible(player, level, pos) && player.getItemInHand(hand).is(KIT)) {
         BlockState state = level.getBlockState(pos);
         if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)) {
            if (level.getBlockEntity(pos) instanceof ChestBlockEntity original && original.canOpen(player)) {
               BlockPos other = null;
               BlockEntity otherOriginal = null;
               if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                  other = ChestBlock.getConnectedBlockPos(pos, state);
                  if (!level.hasChunkAt(other)
                     || !level.getBlockState(other).is(state.getBlock())
                     || !(level.getBlockEntity(other) instanceof ChestBlockEntity chest)
                     || !chest.canOpen(player)) {
                     return;
                  }

                  otherOriginal = chest;
               }

               player.closeContainer();
               ProtectedChests.Pending pending = new ProtectedChests.Pending(
                  UUID.randomUUID(), level, pos.immutable(), original, other, otherOriginal, hand, true, level.getGameTime() + 1200L
               );
               PENDING.put(player.getUUID(), pending);
               prompt(player, pending, "");
            }
         }
      }
   }

   public static void requestOpen(ServerPlayer player, BlockPos pos) {
      if (player.level() instanceof ServerLevel level && eligible(player, level, pos) && level.getBlockEntity(pos) instanceof PinChestEntity chest) {
         List<PinChestEntity> pair = pair(level, chest);
         if (pair.isEmpty()) {
            player.sendOverlayMessage(Component.literal("El cofre protegido está incompleto o no está cargado."));
         } else {
            player.closeContainer();
            PENDING.remove(player.getUUID());
            if (CofresOp.abre(pair.stream().allMatch(e -> player.getUUID().equals(e.owner())), player)) {
               openInventory(player, level, chest, pair);
            } else {
               ProtectedChests.Pending pending = new ProtectedChests.Pending(
                  UUID.randomUUID(),
                  level,
                  pos.immutable(),
                  chest,
                  chest.partner(),
                  chest.partner() == null ? null : level.getBlockEntity(chest.partner()),
                  InteractionHand.MAIN_HAND,
                  false,
                  level.getGameTime() + 1200L
               );
               PENDING.put(player.getUUID(), pending);
               prompt(player, pending, "");
            }
         }
      }
   }

   private static void prompt(ServerPlayer player, ProtectedChests.Pending pending, String message) {
      if (ServerPlayNetworking.canSend(player, PinChestPayload.TYPE)) {
         ServerPlayNetworking.send(
            player, new PinChestPayload(pending.nonce, pending.setup, message, !pending.setup && pending.original instanceof PinChestEntity e && e.legacyPin())
         );
      }
   }

   static UUID pendingSession(ServerPlayer player) {
      ProtectedChests.Pending pending = (ProtectedChests.Pending)PENDING.get(player.getUUID());
      return pending == null ? null : pending.nonce;
   }

   public static void submit(ServerPlayer player, PinChestSubmitPayload payload) {
      if (!Compressor.submit(player, payload)) {
         ProtectedChests.Pending pending = (ProtectedChests.Pending)PENDING.get(player.getUUID());
         if (pending != null && pending.nonce.equals(payload.session())) {
            if (payload.cancel()) {
               PENDING.remove(player.getUUID());
            } else if (eligible(player, pending.level, pending.pos)
               && pending.level.getGameTime() <= pending.expires
               && pending.level.getBlockEntity(pending.pos) == pending.original
               && (pending.other == null || pending.level.hasChunkAt(pending.other) && pending.level.getBlockEntity(pending.other) == pending.otherOriginal)) {
               boolean legacy = !pending.setup && pending.original instanceof PinChestEntity old && old.legacyPin();
               if (!payload.pin().matches(legacy ? "[0-9]{4,8}" : "[0-9]{4}")) {
                  prompt(player, pending, "Usá exactamente 4 dígitos.");
               } else if (!pending.setup) {
                  PinChestEntity chest = (PinChestEntity)pending.original;
                  List<PinChestEntity> entities = pair(pending.level, chest);
                  if (!entities.isEmpty()) {
                     long now = pending.level.getGameTime();
                     long wait = entities.stream().mapToLong(e -> e.waitTicks(now)).max().orElse(0L);
                     if (wait > 0L) {
                        prompt(player, pending, "Demasiados intentos. Esperá " + (wait + 19L) / 20L + " s.");
                     } else if (entities.stream().anyMatch(e -> !e.matches(payload.pin()))) {
                        entities.forEach(e -> e.recordFailure(now));
                        prompt(player, pending, "PIN incorrecto.");
                     } else {
                        if (payload.pin().length() == 4) {
                           entities.forEach(PinChestEntity::markFourDigits);
                        }

                        entities.forEach(PinChestEntity::resetFailures);
                        PENDING.remove(player.getUUID());
                        openInventory(player, pending.level, chest, entities);
                     }
                  }
               } else if (!setupIntact(pending)) {
                  PENDING.remove(player.getUUID());
                  prompt(player, pending, "El cofre cambió. Cancelá y volvé a protegerlo.");
               } else if (!player.getItemInHand(pending.hand).is(KIT)) {
                  prompt(player, pending, "Necesitás conservar el kit en la mano.");
               } else {
                  if (convert(player, pending, payload.pin())) {
                     PENDING.remove(player.getUUID());
                     player.level().playSound(null, pending.pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.1F);
                     if (ServerPlayNetworking.canSend(player, PinChestPayload.TYPE)) {
                        ServerPlayNetworking.send(player, new PinChestPayload(pending.nonce, true, "__complete__"));
                     }
                  } else {
                     prompt(player, pending, "No se pudo proteger. El cofre y el kit se conservaron.");
                  }
               }
            } else {
               PENDING.remove(player.getUUID());
               player.sendOverlayMessage(Component.literal("La solicitud venció o el cofre cambió. Volvé a acercarte."));
            }
         }
      }
   }

   private static void openInventory(ServerPlayer player, ServerLevel level, PinChestEntity chest, List<PinChestEntity> entities) {
      ProtectedChests.AuthorizedInventory storage = new ProtectedChests.AuthorizedInventory(player, level, entities);
      String name = chest.storedName().isBlank() ? "Cofre protegido" : chest.storedName();
      player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new PinChestMenu(id, inventory, storage), Component.literal(name)));
   }

   static List<PinChestEntity> pair(ServerLevel level, PinChestEntity chest) {
      if (chest.vault() == null || chest.owner() == null) {
         return List.of();
      } else if (chest.partner() == null) {
         return List.of(chest);
      } else if (level.hasChunkAt(chest.partner())
         && level.getBlockEntity(chest.partner()) instanceof PinChestEntity other
         && chest.vault().equals(other.vault())
         && chest.owner().equals(other.owner())
         && chest.getBlockPos().equals(other.partner())) {
         return chest.getBlockState().getValue(PinChestBlock.TYPE) == ChestType.RIGHT ? List.of(chest, other) : List.of(other, chest);
      } else {
         return List.of();
      }
   }

   private static boolean setupIntact(ProtectedChests.Pending pending) {
      BlockState state = pending.level.getBlockState(pending.pos);
      if (!state.is(Blocks.CHEST) && !state.is(Blocks.TRAPPED_CHEST)) {
         return false;
      } else if (state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
         return pending.other == null;
      } else if (pending.other != null && ChestBlock.getConnectedBlockPos(pending.pos, state).equals(pending.other)) {
         BlockState other = pending.level.getBlockState(pending.other);
         return other.is(state.getBlock())
            && other.getValue(ChestBlock.TYPE) != ChestType.SINGLE
            && other.getValue(ChestBlock.TYPE) != state.getValue(ChestBlock.TYPE)
            && other.getValue(ChestBlock.FACING) == state.getValue(ChestBlock.FACING)
            && ChestBlock.getConnectedBlockPos(pending.other, other).equals(pending.pos);
      } else {
         return false;
      }
   }

   private static ProtectedChests.ChestBackup capture(ServerLevel level, BlockPos pos, ServerPlayer player) {
      if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest && chest.canOpen(player)) {
         ArrayList<ItemStack> contents = new ArrayList();

         for (int i = 0; i < 27; i++) {
            contents.add(chest.getItem(i).copy());
         }

         return new ProtectedChests.ChestBackup(
            pos,
            level.getBlockState(pos),
            chest,
            contents,
            chest.getCustomName() == null ? "" : chest.getCustomName().getString(),
            chest.saveWithFullMetadata(level.registryAccess())
         );
      } else {
         throw new IllegalStateException("Chest changed");
      }
   }

   private static boolean convert(ServerPlayer player, ProtectedChests.Pending pending, String pin) {
      ArrayList<ProtectedChests.ChestBackup> backups = new ArrayList();

      try {
         backups.add(capture(pending.level, pending.pos, player));
         if (pending.other != null) {
            backups.add(capture(pending.level, pending.other, player));
         }
      } catch (RuntimeException e) {
         return false;
      }

      List<BlockPos> positions = backups.stream().map(ProtectedChests.ChestBackup::pos).toList();

      for (ServerPlayer viewer : pending.level.getServer().getPlayerList().getPlayers()) {
         if (viewer.level() == pending.level
            && viewer.containerMenu instanceof ChestMenu
            && positions.stream().anyMatch(p -> viewer.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) < 64.0)) {
            viewer.closeContainer();
         }
      }

      UUID vault = UUID.randomUUID();
      String salt = PinChestEntity.newSalt();
      String hash = PinChestEntity.hash(salt, pin);
      EDIT.set(true);

      try {
         for (ProtectedChests.ChestBackup backup : backups) {
            backup.entity.clearContent();
         }

         for (ProtectedChests.ChestBackup backup : backups) {
            BlockState state = (BlockState)((BlockState)((BlockState)BLOCK.defaultBlockState()
                     .setValue(PinChestBlock.FACING, (Direction)backup.state.getValue(ChestBlock.FACING)))
                  .setValue(PinChestBlock.TYPE, (ChestType)backup.state.getValue(ChestBlock.TYPE)))
               .setValue(BlockStateProperties.WATERLOGGED, (Boolean)backup.state.getValue(ChestBlock.WATERLOGGED));
            int flags = 306;
            if (!pending.level.setBlock(backup.pos, state, flags) || !(pending.level.getBlockEntity(backup.pos) instanceof PinChestEntity entity)) {
               throw new IllegalStateException("Conversion rejected");
            }

            entity.trapped(backup.state.is(Blocks.TRAPPED_CHEST));
            entity.initialize(
               player.getUUID(),
               vault,
               backups.size() == 2 ? (BlockPos)positions.get(positions.indexOf(backup.pos) == 0 ? 1 : 0) : null,
               salt,
               hash,
               backup.name,
               backup.items
            );
         }

         if (!player.isCreative()) {
            player.getItemInHand(pending.hand).shrink(1);
         }

         for (ProtectedChests.ChestBackup backup : backups) {
            pending.level.updateNeighborsAt(backup.pos, BLOCK);
         }

         return true;
      } catch (RuntimeException e) {
         for (ProtectedChests.ChestBackup backup : backups) {
            pending.level.setBlock(backup.pos, backup.state, 259);
            BlockEntity restored = BlockEntity.loadStatic(backup.pos, backup.state, backup.saved, pending.level.registryAccess());
            if (restored != null) {
               pending.level.setBlockEntity(restored);
               restored.setChanged();
            }
         }

         System.err.println("[Micosafio] Protected chest conversion rolled back: " + e.getClass().getSimpleName());
         return false;
      } finally {
         EDIT.remove();
      }
   }

   static boolean isViewing(ServerPlayer player, PinChestEntity entity) {
      return player.containerMenu instanceof PinChestMenu menu
         && menu.getContainer() instanceof ProtectedChests.AuthorizedInventory storage
         && storage.entities.contains(entity)
         && storage.stillValid(player);
   }

   static boolean canUnprotect(ServerPlayer player, Container container) {
      return container instanceof ProtectedChests.AuthorizedInventory storage
         && storage.viewer == player
         && storage.stillValid(player)
         && storage.entities.stream().allMatch(e -> player.getUUID().equals(e.owner()));
   }

   static boolean unprotect(ServerPlayer player, Container container) {
      if (canUnprotect(player, container) && player.containerMenu instanceof PinChestMenu menu && menu.getContainer() == container) {
         ProtectedChests.AuthorizedInventory storage = (ProtectedChests.AuthorizedInventory)container;
         ServerLevel level = storage.level;
         List<PinChestEntity> entities = storage.entities;
         PinChestEntity first = (PinChestEntity)entities.getFirst();
         if (!pair(level, first).equals(entities)) {
            return false;
         }

         List<CompoundTag> saved = entities.stream().map(e -> e.saveWithFullMetadata(level.registryAccess())).toList();
         List<BlockState> states = entities.stream().map(BlockEntity::getBlockState).toList();
         List<ArrayList<ItemStack>> contents = entities.stream().map(e -> {
            ArrayList<ItemStack> items = new ArrayList();

            for (int ix = 0; ix < 27; ix++) {
               items.add(e.storedItem(ix).copy());
            }

            return items;
         }).toList();

         for (ServerPlayer viewer : level.getServer().getPlayerList().getPlayers()) {
            if (viewer.containerMenu instanceof PinChestMenu m
               && m.getContainer() instanceof ProtectedChests.AuthorizedInventory s
               && s.entities.stream().anyMatch(entities::contains)) {
               viewer.closeContainer();
            }
         }

         PENDING.entrySet()
            .removeIf(
               entry -> ((ProtectedChests.Pending)entry.getValue()).level == level
                  && entities.stream().anyMatch(e -> e.getBlockPos().equals(((ProtectedChests.Pending)entry.getValue()).pos))
            );
         EDIT.set(true);

         try {
            for (int i = 0; i < entities.size(); i++) {
               PinChestEntity entity = (PinChestEntity)entities.get(i);
               BlockState state = (BlockState)states.get(i);
               BlockState normal = (BlockState)((BlockState)((BlockState)(entity.trapped() ? Blocks.TRAPPED_CHEST : Blocks.CHEST)
                        .defaultBlockState()
                        .setValue(ChestBlock.FACING, (Direction)state.getValue(PinChestBlock.FACING)))
                     .setValue(ChestBlock.TYPE, (ChestType)state.getValue(PinChestBlock.TYPE)))
                  .setValue(ChestBlock.WATERLOGGED, (Boolean)state.getValue(ChestBlock.WATERLOGGED));
               int flags = 306;
               if (!(level.setBlock(entity.getBlockPos(), normal, flags) && level.getBlockEntity(entity.getBlockPos()) instanceof ChestBlockEntity chest)) {
                  throw new IllegalStateException("Restore rejected");
               }

               if (!entity.storedName().isBlank()) {
                  ItemStack named = new ItemStack(entity.trapped() ? Items.TRAPPED_CHEST : Items.CHEST);
                  named.set(DataComponents.CUSTOM_NAME, Component.literal(entity.storedName()));
                  chest.applyComponentsFromItemStack(named);
               }

               for (int slot = 0; slot < 27; slot++) {
                  chest.setItem(slot, (ItemStack)((ArrayList)contents.get(i)).get(slot));
               }

               chest.setChanged();
            }

            for (PinChestEntity entity : entities) {
               level.updateNeighborsAt(entity.getBlockPos(), level.getBlockState(entity.getBlockPos()).getBlock());
            }

            return true;
         } catch (RuntimeException error) {
            for (int i = 0; i < entities.size(); i++) {
               BlockPos pos = ((PinChestEntity)entities.get(i)).getBlockPos();
               level.setBlock(pos, (BlockState)states.get(i), 259);
               BlockEntity restored = BlockEntity.loadStatic(pos, (BlockState)states.get(i), (CompoundTag)saved.get(i), level.registryAccess());
               if (restored != null) {
                  level.setBlockEntity(restored);
                  restored.setChanged();
               }
            }

            player.sendOverlayMessage(Component.literal("No se pudo retirar la protección. Los objetos se conservaron."));
            return false;
         } finally {
            EDIT.remove();
         }
      } else {
         return false;
      }
   }

   public static Container ledgerInventory(ServerLevel level, final BlockPos pos) {
      return level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof PinChestEntity pin ? new PinEditorStorage(level, List.of(pin)) {
         public boolean stillValid(Player player) {
            return this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) == pin;
         }
      } : null;
   }

   private static final class AuthorizedInventory implements Container, LedgerChestInventory {
      private final ServerPlayer viewer;
      private final ServerLevel level;
      private final List<PinChestEntity> entities;
      private boolean active = true;
      private boolean opened;

      public BlockPos ledgerLocation(int slot) {
         return ((PinChestEntity)this.entities.get(slot / 27)).getBlockPos();
      }

      AuthorizedInventory(ServerPlayer viewer, ServerLevel level, List<PinChestEntity> entities) {
         this.viewer = viewer;
         this.level = level;
         this.entities = entities;
      }

      public int getContainerSize() {
         return this.entities.size() * 27;
      }

      public boolean isEmpty() {
         for (int i = 0; i < this.getContainerSize(); i++) {
            if (!this.getItem(i).isEmpty()) {
               return false;
            }
         }

         return true;
      }

      public ItemStack getItem(int slot) {
         return this.stillValid(this.viewer) ? ((PinChestEntity)this.entities.get(slot / 27)).storedItem(slot % 27) : ItemStack.EMPTY;
      }

      public ItemStack removeItem(int slot, int count) {
         return this.stillValid(this.viewer) ? ((PinChestEntity)this.entities.get(slot / 27)).removeItem(slot % 27, count) : ItemStack.EMPTY;
      }

      public ItemStack removeItemNoUpdate(int slot) {
         return this.stillValid(this.viewer) ? ((PinChestEntity)this.entities.get(slot / 27)).takeItem(slot % 27) : ItemStack.EMPTY;
      }

      public void setItem(int slot, ItemStack stack) {
         if (this.stillValid(this.viewer)) {
            ((PinChestEntity)this.entities.get(slot / 27)).putItem(slot % 27, stack);
         }
      }

      public void setChanged() {
         this.entities.forEach(BlockEntity::setChanged);
      }

      public boolean stillValid(Player player) {
         if (this.active && player == this.viewer) {
            for (PinChestEntity entity : this.entities) {
               if (!ProtectedChests.eligible(this.viewer, this.level, entity.getBlockPos()) || this.level.getBlockEntity(entity.getBlockPos()) != entity) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      }

      public void clearContent() {
         if (this.stillValid(this.viewer)) {
            for (int i = 0; i < this.getContainerSize(); i++) {
               this.setItem(i, ItemStack.EMPTY);
            }
         }
      }

      public void startOpen(ContainerUser player) {
         if (player == this.viewer && !this.opened && this.stillValid(this.viewer)) {
            this.opened = true;
            this.entities.forEach(e -> e.startViewing(this.viewer));
         }
      }

      public void stopOpen(ContainerUser player) {
         if (player == this.viewer) {
            this.active = false;
            if (this.opened) {
               this.opened = false;
               this.entities.forEach(e -> e.stopViewing(this.viewer));
            }

            this.setChanged();
         }
      }
   }

   private record ChestBackup(BlockPos pos, BlockState state, ChestBlockEntity entity, List<ItemStack> items, String name, CompoundTag saved) {
   }

   private record Pending(
      UUID nonce,
      ServerLevel level,
      BlockPos pos,
      BlockEntity original,
      BlockPos other,
      BlockEntity otherOriginal,
      InteractionHand hand,
      boolean setup,
      long expires
   ) {
   }
}
