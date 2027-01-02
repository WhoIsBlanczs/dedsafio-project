package ar.hombrosafio;

import ar.hombrosafio.auth.AuthManager;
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
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

public final class Compressor {
   public static CompressorBlock BLOCK;
   public static Item ITEM;
   public static Item CRYSTAL;
   public static Item NECKLACE;
   public static Item SCALE;
   public static Item FIBER;
   public static Item CALCIUM;
   public static BlockEntityType<CompressorEntity> TYPE;
   public static MenuType<CompressorMenu> MENU;
   private static final ThreadLocal<Boolean> EDIT = ThreadLocal.withInitial(() -> false);
   private static final Map<UUID, Compressor.Pending> PENDING = new HashMap();

   static void edit(Runnable action) {
      boolean old = (Boolean)EDIT.get();
      EDIT.set(true);

      try {
         action.run();
      } finally {
         EDIT.set(old);
      }
   }

   public static boolean internalEdit() {
      return (Boolean)EDIT.get();
   }

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("hombrosafio", path);
   }

   private static Item item(String name) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new Properties().setId(key)));
   }

   public static void register() {
      Registry.register(BuiltInRegistries.RECIPE_TYPE, id("compressing"), CompressorRecipe.TYPE);
      Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("compressing"), CompressorRecipe.SERIALIZER);
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id("compressor"));
      BLOCK = (CompressorBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         key,
         new CompressorBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
               .setId(key)
               .strength(4.0F, 3600000.0F)
               .sound(SoundType.NETHERITE_BLOCK)
               .noLootTable()
               .pushReaction(PushReaction.IMMOVEABLE)
               .lightLevel(s -> s.getValue(CompressorBlock.RUNNING) ? 5 : 0)
         )
      );
      TYPE = (BlockEntityType<CompressorEntity>)Registry.register(
         BuiltInRegistries.BLOCK_ENTITY_TYPE, id("compressor"), new BlockEntityType(CompressorEntity::new, Set.of(BLOCK))
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("compressor"));
      ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(BLOCK, new Properties().setId(itemKey)));
      ((BlockItem)ITEM).registerBlocks(Item.BY_BLOCK, ITEM);
      CRYSTAL = item("compressed_crystal");
      NECKLACE = item("bone_necklace");
      SCALE = item("large_scale");
      FIBER = item("primitive_fiber");
      CALCIUM = item("calcium");
      MENU = (MenuType<CompressorMenu>)Registry.register(BuiltInRegistries.MENU, id("compressor"), new MenuType(CompressorMenu::new, FeatureFlagSet.of()));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyOutput)out -> out.accept(ITEM));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register((ModifyOutput)out -> {
         out.accept(CRYSTAL);
         out.accept(NECKLACE);
         out.accept(SCALE);
         out.accept(FIBER);
         out.accept(CALCIUM);
      });
      PlayerBlockBreakEvents.BEFORE
         .register((Before)(level, p, pos, state, entity) -> !state.is(BLOCK) || core(level, pos, state) != null && !core(level, pos, state).locked);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> PENDING.remove(handler.player.getUUID()));
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> PENDING.clear());
   }

   static CompressorEntity core(BlockGetter level, BlockPos pos, BlockState state) {
      if (BLOCK != null && state.is(BLOCK)) {
         BlockPos base = CompressorBlock.base(pos, state);
         if (level instanceof Level world && !world.hasChunkAt(base)) {
            return null;
         } else {
            return level.getBlockEntity(base) instanceof CompressorEntity e ? e : null;
         }
      } else {
         return null;
      }
   }

   static boolean intact(Level level, BlockPos base) {
      for (int i = 0; i < 8; i++) {
         BlockPos pos = CompressorBlock.part(base, i);
         if (!level.hasChunkAt(pos)) {
            return false;
         }

         BlockState state = level.getBlockState(pos);
         if (!state.is(BLOCK) || (Integer)state.getValue(CompressorBlock.PART) != i) {
            return false;
         }
      }

      return true;
   }

   static void setRunning(Level level, BlockPos base, boolean running) {
      edit(() -> {
         for (int i = 0; i < 8; i++) {
            BlockPos pos = CompressorBlock.part(base, i);
            BlockState s = level.getBlockState(pos);
            if (s.is(BLOCK)) {
               level.setBlock(pos, (BlockState)s.setValue(CompressorBlock.RUNNING, running), 3);
            }
         }
      });
   }

   static boolean eligible(ServerPlayer p, CompressorEntity e) {
      return e != null
         && p.isAlive()
         && !p.isSpectator()
         && p.level() == e.getLevel()
         && AuthManager.getInstance().isAuthenticated(p)
         && p.distanceToSqr(e.getBlockPos().getX() + 1, e.getBlockPos().getY() + 1, e.getBlockPos().getZ() + 1) <= 64.0
         && e.getLevel().getBlockEntity(e.getBlockPos()) == e
         && intact(p.level(), e.getBlockPos());
   }

   static void request(ServerPlayer p, BlockPos pos, InteractionHand hand, boolean kit) {
      CompressorEntity e = core(p.level(), pos, p.level().getBlockState(pos));
      if (eligible(p, e)) {
         p.closeContainer();
         if (kit && !e.locked) {
            if (e.owner != null && !e.owner(p)) {
               p.sendOverlayMessage(Component.literal("Solo quien colocó el compresor puede protegerlo."));
            } else {
               pending(p, e, hand, true);
            }
         } else if (e.locked && !e.owner(p)) {
            pending(p, e, hand, false);
         } else {
            open(p, e);
         }
      }
   }

   private static void pending(ServerPlayer p, CompressorEntity e, InteractionHand hand, boolean setup) {
      Compressor.Pending pending = new Compressor.Pending(UUID.randomUUID(), e, hand, setup, p.level().getGameTime() + 1200L);
      PENDING.put(p.getUUID(), pending);
      prompt(p, pending, "");
   }

   private static void prompt(ServerPlayer p, Compressor.Pending s, String message) {
      ServerPlayNetworking.send(p, new PinChestPayload(s.session, s.setup, "__compressor__" + message));
   }

   static UUID pendingSession(ServerPlayer p) {
      Compressor.Pending s = (Compressor.Pending)PENDING.get(p.getUUID());
      return s == null ? null : s.session;
   }

   static boolean submit(ServerPlayer p, PinChestSubmitPayload payload) {
      Compressor.Pending s = (Compressor.Pending)PENDING.get(p.getUUID());
      if (s == null || !s.session.equals(payload.session())) {
         return false;
      }

      if (payload.cancel()) {
         PENDING.remove(p.getUUID());
         return true;
      }

      CompressorEntity e = s.core;
      if (!eligible(p, e) || p.level().getGameTime() > s.expires) {
         PENDING.remove(p.getUUID());
         return true;
      }

      if (!payload.pin().matches("[0-9]{4}")) {
         prompt(p, s, "Usá exactamente 4 dígitos.");
         return true;
      }

      if (!s.setup) {
         if (!e.locked) {
            PENDING.remove(p.getUUID());
            return true;
         }

         long now = p.level().getGameTime();
         if (now < e.lockedUntil) {
            prompt(p, s, "Demasiados intentos. Esperá un minuto.");
            return true;
         }

         if (!e.matches(payload.pin())) {
            if (++e.failures >= 5) {
               e.failures = 0;
               e.lockedUntil = now + 1200L;
            }

            e.setChanged();
            prompt(p, s, "PIN incorrecto.");
            return true;
         } else {
            e.failures = 0;
            e.lockedUntil = 0L;
            e.setChanged();
            PENDING.remove(p.getUUID());
            open(p, e);
            return true;
         }
      } else if (!e.locked && (e.owner == null || e.owner(p)) && p.getItemInHand(s.hand).is(ProtectedChests.KIT)) {
         closeViewers(e);
         e.owner = p.getUUID();
         e.protect(payload.pin());
         if (!p.isCreative()) {
            p.getItemInHand(s.hand).shrink(1);
         }

         PENDING.remove(p.getUUID());
         ServerPlayNetworking.send(p, new PinChestPayload(s.session, true, "__complete__"));
         return true;
      } else {
         PENDING.remove(p.getUUID());
         return true;
      }
   }

   static void open(ServerPlayer p, CompressorEntity e) {
      PENDING.remove(p.getUUID());
      p.openMenu(new SimpleMenuProvider((id, inv, player) -> new CompressorMenu(id, inv, e), Component.literal("Compresor")));
   }

   static void closeViewers(CompressorEntity e) {
      for (ServerPlayer p : ((ServerLevel)e.getLevel()).getServer().getPlayerList().getPlayers()) {
         if (p.containerMenu instanceof CompressorMenu m && m.entity == e) {
            p.closeContainer();
         }
      }
   }

   public static boolean replace(Level level, BlockPos pos, BlockState old, BlockState replacement, int flags, int limit) {
      CompressorEntity e = core(level, pos, old);
      if (e != null && !e.locked) {
         BlockPos base = e.getBlockPos();
         closeViewers(e);
         List<ItemStack> stacks = e.items.stream().map(ItemStack::copy).toList();
         e.items.clear();
         e.revision++;
         edit(() -> {
            for (int i = 0; i < 8; i++) {
               level.setBlock(CompressorBlock.part(base, i), Blocks.AIR.defaultBlockState(), 3);
            }
         });
         if (level instanceof ServerLevel) {
            for (ItemStack stack : stacks) {
               if (!stack.isEmpty()) {
                  Block.popResource(level, base, stack);
               }
            }

            Block.popResource(level, base, new ItemStack(ITEM));
         }

         boolean[] placed = new boolean[]{false};
         edit(() -> placed[0] = level.setBlock(pos, replacement, flags, limit));
         return replacement.isAir() || placed[0];
      } else {
         return false;
      }
   }

   private Compressor() {
   }

   private record Pending(UUID session, CompressorEntity core, InteractionHand hand, boolean setup, long expires) {
   }
}
