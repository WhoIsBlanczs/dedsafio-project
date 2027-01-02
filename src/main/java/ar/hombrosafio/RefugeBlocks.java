package ar.hombrosafio;

import java.util.Set;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;

public final class RefugeBlocks {
   public static Block STONE;
   public static Block BRICKS;
   public static Block PILLAR;
   public static Block TRIM;
   public static Block DARK;
   public static Block LIGHT;
   public static Block SEAL;
   public static RefugeBlocks.GateBlock GATE;
   public static BlockEntityType<RefugeGateEntity> GATE_TYPE;
   private static final ThreadLocal<Boolean> EDIT = ThreadLocal.withInitial(() -> false);

   public static boolean internalEdit() {
      return (Boolean)EDIT.get();
   }

   public static void edit(Runnable action) {
      boolean old = (Boolean)EDIT.get();
      EDIT.set(true);

      try {
         action.run();
      } finally {
         EDIT.set(old);
      }
   }

   public static boolean protectedBlock(BlockState state) {
      return STONE != null
         && (state.is(STONE) || state.is(BRICKS) || state.is(PILLAR) || state.is(TRIM) || state.is(DARK) || state.is(LIGHT) || state.is(SEAL) || state.is(GATE));
   }

   private static Properties properties(String name) {
      return Properties.of()
         .strength(-1.0F, 3600000.0F)
         .noLootTable()
         .pushReaction(PushReaction.BLOCK)
         .sound(SoundType.STONE);
   }

   private static ResourceLocation id(String name) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", name);
   }

   private static Block masonry(String name, int light) {
      Block block = (Block)Registry.register(BuiltInRegistries.BLOCK, id(name), new Block(properties(name).lightLevel(s -> light)));
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
      BlockItem item = (BlockItem)Registry.register(
         BuiltInRegistries.ITEM, key, new BlockItem(block, new net.minecraft.world.item.Item.Properties())
      );
      item.registerBlocks(Item.BY_BLOCK, item);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register((ModifyEntries)out -> out.accept(item));
      return block;
   }

   public static void register() {
      STONE = masonry("refuge_stone", 0);
      BRICKS = masonry("refuge_bricks", 0);
      PILLAR = masonry("refuge_pillar", 0);
      TRIM = masonry("refuge_trim", 0);
      DARK = masonry("refuge_dark", 0);
      LIGHT = masonry("refuge_light", 15);
      SEAL = (Block)Registry.register(BuiltInRegistries.BLOCK, id("refuge_seal"), new Block(properties("refuge_seal").noOcclusion()) {
         protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
         }
      });
      GATE = (RefugeBlocks.GateBlock)Registry.register(
         BuiltInRegistries.BLOCK, id("refuge_gate"), new RefugeBlocks.GateBlock(properties("refuge_gate").noOcclusion())
      );
      GATE_TYPE = (BlockEntityType<RefugeGateEntity>)Registry.register(
         BuiltInRegistries.BLOCK_ENTITY_TYPE, id("refuge_gate"), new BlockEntityType(RefugeGateEntity::new, Set.of(GATE), null)
      );
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, entity) -> !protectedBlock(state));
      RefugeEvent.register();
   }

   private RefugeBlocks() {
   }

   public static final class GateBlock extends BaseEntityBlock {
   protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
      return simpleCodec(p$ -> this);
   }

      GateBlock(Properties properties) {
         super(properties);
      }

      public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
         return new RefugeGateEntity(pos, state);
      }

      protected RenderShape getRenderShape(BlockState state) {
         return RenderShape.INVISIBLE;
      }
   }
}
