package ar.hombrosafio.oil;

import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.dungeon.DungeonEdits;
import ar.hombrosafio.jurasico.JurassicShapeBlock;
import ar.hombrosafio.oil.CrudeOil.Flowing;
import ar.hombrosafio.oil.CrudeOil.OilBlock;
import ar.hombrosafio.oil.CrudeOil.Source;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.PushReaction;

public final class OilMachine {
   public static OilPumpBlock BLOCK;
   public static Block SOIL;
   public static Block SEEP;
   public static Item ITEM;
   public static Item CRUDE;
   public static FlowingFluid SOURCE_OIL;
   public static FlowingFluid FLOWING_OIL;
   public static Block OIL_BLOCK;
   public static BlockEntityType<OilPumpEntity> TYPE;
   public static MenuType<OilPumpMenu> MENU;
   private static final ThreadLocal<Boolean> EDIT = ThreadLocal.withInitial(() -> false);

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("hombrosafio", path);
   }

   public static void register() {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id("oil_extractor"));
      BLOCK = (OilPumpBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         key,
         new OilPumpBlock(
            Properties.of()
               .setId(key)
               .strength(4.0F, 1200.0F)
               .sound(SoundType.NETHERITE_BLOCK)
               .noOcclusion()
               .noLootTable()
               .pushReaction(PushReaction.IMMOVEABLE)
         )
      );
      TYPE = (BlockEntityType<OilPumpEntity>)Registry.register(
         BuiltInRegistries.BLOCK_ENTITY_TYPE, id("oil_extractor"), new BlockEntityType(OilPumpEntity::new, Set.of(BLOCK))
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("oil_extractor"));
      ITEM = (Item)Registry.register(
         BuiltInRegistries.ITEM, itemKey, new BlockItem(BLOCK, new net.minecraft.world.item.Item.Properties().setId(itemKey).stacksTo(1))
      );
      ((BlockItem)ITEM).registerBlocks(Item.BY_BLOCK, ITEM);
      ResourceKey<Block> soilKey = ResourceKey.create(Registries.BLOCK, id("oil_soaked_dirt"));
      SOIL = (Block)Registry.register(BuiltInRegistries.BLOCK, soilKey, new Block(Properties.of().setId(soilKey).strength(0.6F).sound(SoundType.MUD)));
      ResourceKey<Block> seepKey = ResourceKey.create(Registries.BLOCK, id("oil_seep"));
      SEEP = (Block)Registry.register(
         BuiltInRegistries.BLOCK,
         seepKey,
         new JurassicShapeBlock(
            Properties.of().setId(seepKey).strength(0.2F).noCollision().noOcclusion().replaceable().noLootTable().sound(SoundType.MUD),
            Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0),
            false
         )
      );
      SOURCE_OIL = (FlowingFluid)Registry.register(BuiltInRegistries.FLUID, id("crude_oil"), new Source());
      FLOWING_OIL = (FlowingFluid)Registry.register(BuiltInRegistries.FLUID, id("flowing_crude_oil"), new Flowing());
      ResourceKey<Block> oilKey = ResourceKey.create(Registries.BLOCK, id("crude_oil"));
      OIL_BLOCK = (Block)Registry.register(
         BuiltInRegistries.BLOCK,
         oilKey,
         new OilBlock(SOURCE_OIL, Properties.of().setId(oilKey).noCollision().strength(100.0F).noLootTable().replaceable().liquid().sound(SoundType.MUD))
      );
      ResourceKey<Item> crudeKey = ResourceKey.create(Registries.ITEM, id("crude_oil_bucket"));
      CRUDE = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         crudeKey,
         new BucketItem(SOURCE_OIL, new net.minecraft.world.item.Item.Properties().setId(crudeKey).stacksTo(16).craftRemainder(Items.BUCKET))
      );
      MENU = (MenuType<OilPumpMenu>)Registry.register(BuiltInRegistries.MENU, id("oil_extractor"), new MenuType(OilPumpMenu::new, FeatureFlagSet.of()));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyOutput)out -> out.accept(ITEM));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register((ModifyOutput)out -> out.accept(CRUDE));
      OilFields.register();
      Distillation.register();
   }

   public static boolean internalEdit() {
      return (Boolean)EDIT.get();
   }

   public static void edit(Runnable r) {
      boolean before = (Boolean)EDIT.get();
      EDIT.set(true);

      try {
         r.run();
      } finally {
         EDIT.set(before);
      }
   }

   public static OilPumpEntity core(BlockGetter level, BlockPos pos, BlockState state) {
      if (!state.is(BLOCK)) {
         return null;
      } else {
         BlockPos base = OilPumpBlock.base(pos, state);
         if (level instanceof Level l && !l.hasChunkAt(base)) {
            return null;
         } else {
            return level.getBlockEntity(base) instanceof OilPumpEntity e ? e : null;
         }
      }
   }

   public static boolean intact(Level l, BlockPos base, Direction facing) {
      for (int i = 0; i < 18; i++) {
         BlockPos p = OilPumpBlock.part(base, facing, i);
         if (!l.hasChunkAt(p)) {
            return false;
         }

         BlockState s = l.getBlockState(p);
         if (!s.is(BLOCK) || (Integer)s.getValue(OilPumpBlock.PART) != i || s.getValue(OilPumpBlock.FACING) != facing) {
            return false;
         }
      }

      return true;
   }

   public static boolean eligible(ServerPlayer p, OilPumpEntity e) {
      return e != null
         && p.isAlive()
         && !p.isSpectator()
         && p.level() == e.getLevel()
         && AuthManager.getInstance().isAuthenticated(p)
         && p.distanceToSqr(e.getBlockPos().getX() + 0.5, e.getBlockPos().getY() + 1, e.getBlockPos().getZ() + 0.5) <= 64.0
         && p.level().getBlockEntity(e.getBlockPos()) == e
         && intact(p.level(), e.getBlockPos(), (Direction)e.getBlockState().getValue(OilPumpBlock.FACING));
   }

   public static void open(ServerPlayer p, BlockPos pos, BlockState s) {
      OilPumpEntity e = core(p.level(), pos, s);
      if (eligible(p, e)) {
         p.openMenu(new SimpleMenuProvider((id, inv, player) -> new OilPumpMenu(id, inv, e), Component.literal("Extractor de petróleo")));
      }
   }

   public static void closeViewers(OilPumpEntity e) {
      if (e.getLevel() instanceof ServerLevel l) {
         for (ServerPlayer p : l.getServer().getPlayerList().getPlayers()) {
            if (p.containerMenu instanceof OilPumpMenu m && m.entity == e) {
               p.closeContainer();
            }
         }
      }
   }

   public static boolean replace(Level level, BlockPos pos, BlockState old, BlockState replacement, int flags, int limit) {
      OilPumpEntity e = core(level, pos, old);
      if (e == null) {
         if (!level.hasChunkAt(OilPumpBlock.base(pos, old))) {
            return false;
         }

         boolean[] result = new boolean[]{false};
         edit(() -> result[0] = level.setBlock(pos, replacement, flags, limit));
         return result[0];
      } else {
         BlockPos base = e.getBlockPos();
         Direction facing = (Direction)e.getBlockState().getValue(OilPumpBlock.FACING);
         closeViewers(e);
         ItemStack portable = new ItemStack(ITEM);
         portable.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(TYPE, e.saveWithoutMetadata(level.registryAccess())));
         edit(() -> {
            for (int i = 0; i < 18; i++) {
               BlockPos p = OilPumpBlock.part(base, facing, i);
               if (level.getBlockState(p).is(BLOCK)) {
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
               }
            }
         });
         if (level instanceof ServerLevel && !DungeonEdits.active(level, pos)) {
            Block.popResource(level, base, portable);
         }

         boolean[] result = new boolean[]{false};
         edit(() -> result[0] = level.setBlock(pos, replacement, flags, limit));
         return replacement.isAir() || result[0];
      }
   }

   private OilMachine() {
   }
}
