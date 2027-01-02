package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.config.SeasonDrops;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.space.Spaceflight;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class GlebaChest {
   public static Block BLOCK;
   public static Item ITEM;
   public static BlockEntityType<GlebaChest.Entity> TYPE;

   private GlebaChest() {
   }

   public static void register() {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Spaceflight.id("gleba_chest"));
      BLOCK = (Block)Registry.register(
         BuiltInRegistries.BLOCK, key, new GlebaChest.ChestBlock(Properties.of().strength(2.5F).sound(SoundType.SLIME_BLOCK).noOcclusion())
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Spaceflight.id("gleba_chest"));
      ITEM = (Item)Registry.register(
         BuiltInRegistries.ITEM, itemKey, new BlockItem(BLOCK, P.useBlockDescriptionPrefix(new net.minecraft.world.item.Item.Properties()))
      );
      TYPE = (BlockEntityType<GlebaChest.Entity>)Registry.register(
         BuiltInRegistries.BLOCK_ENTITY_TYPE, Spaceflight.id("gleba_chest"), new BlockEntityType(GlebaChest.Entity::new, Set.of(BLOCK), null)
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyEntries)out -> out.accept(ITEM));
   }

   public static List<ItemStack> loot(long seed, int tier, boolean boss) {
      Random random = new Random(seed);
      ArrayList<ItemStack> out = new ArrayList();
      add(out, "glebanoid_meat", boss ? range(random, 10, 16) : range(random, 3 + tier * 2, 7 + tier * 3));
      ArrayList<String> materials = new ArrayList(
         List.of("glebanoid_fiber", "glebanoid_leather", "glebanoid_hair", "glebanoid_teeth", "glebanoid_claws", "glebanoid_rope", "greased_leather")
      );
      Collections.shuffle(materials, random);

      for (int n = 0; n < (boss ? 5 : 2 + tier); n++) {
         add(out, (String)materials.get(n), boss ? range(random, 5, 10) : range(random, 2, 4 + tier * 2));
      }

      add(out, "dilithium", boss ? range(random, 8, 14) : range(random, 2 + tier, 4 + tier * 2));
      if (random.nextBoolean()) {
         add(out, "dilithium_torch", range(random, 2, 4 + tier * 2));
      }

      if (boss || random.nextInt(100) < 30 + tier * 15) {
         add(out, "glebanoid_brain", boss ? range(random, 2, 4) : range(random, 1, 1 + tier / 2));
      }

      if (boss || random.nextInt(100) < 20 + tier * 15) {
         add(out, "glebanoid_lungs", boss ? range(random, 2, 4) : range(random, 1, 1 + tier / 2));
      }

      if (random.nextInt(100) < (boss ? 25 : 3 + tier * 2)) {
         add(out, "osseous_nautilus_shell", 1);
      }

      if (random.nextInt(100) < (boss ? 60 : (tier == 2 ? 8 : 0))) {
         add(out, "glebanoid_heart", 1);
      }

      if (random.nextInt(100) < (boss ? 12 : (tier == 2 ? 2 : 0))) {
         add(out, "glebanoid_upgrade_template", 1);
      }

      Item chips = (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "casino_token_blue"));
      int count = boss ? range(random, 60, 100) : range(random, 6 + tier * 6, 14 + tier * 10);

      while (count > 0) {
         int n = Math.min(count, 64);
         out.add(new ItemStack(chips, n));
         count -= n;
      }

      SeasonDrops.scale(out, Settings.COFRES_GLEBA.get(), random::nextDouble);
      return out;
   }

   private static int range(Random r, int min, int max) {
      return min + r.nextInt(max - min + 1);
   }

   private static void add(List<ItemStack> out, String name, int count) {
      Item item = GlebaResources.item(name);

      while (count > 0) {
         int n = Math.min(count, item.getDefaultInstance().getMaxStackSize());
         out.add(new ItemStack(item, n));
         count -= n;
      }
   }

   public static boolean is(BlockState state) {
      return state.is(BLOCK);
   }

   public static Container container(Level level, BlockPos pos) {
      return level.getBlockEntity(pos) instanceof GlebaChest.Entity e ? e : null;
   }

   public static final class ChestBlock extends BaseEntityBlock {
   protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
      return simpleCodec(p$ -> this);
   }

      public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
      public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
      private static final VoxelShape SHAPE = Block.box(0.5, 0.0, 1.5, 15.5, 15.0, 15.5);

      public ChestBlock(Properties properties) {
         super(properties);
         this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(OPEN, false));
      }

      protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
         return SHAPE;
      }

      protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
         if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof GlebaChest.Entity chest) {
            player.openMenu(chest);
         }

         return InteractionResult.SUCCESS;
      }

      protected void onRemove(BlockState viejo$, Level mundo$, BlockPos sitio$, BlockState nuevo$, boolean movido$) {
         super.onRemove(viejo$, mundo$, sitio$, nuevo$, movido$);
         if (!viejo$.is(nuevo$.getBlock()) && mundo$ instanceof ServerLevel nivel$) {
            this.affectNeighborsAfterRemoval(viejo$, nivel$, sitio$, movido$);
         }
      }

      protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
         level.updateNeighbourForOutputSignal(pos, state.getBlock());
      }

      protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
         if (level.getBlockEntity(pos) instanceof GlebaChest.Entity chest) {
            chest.recheckOpen();
         }
      }

      public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
         return new GlebaChest.Entity(pos, state);
      }

      protected boolean hasAnalogOutputSignal(BlockState state) {
         return true;
      }

      protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
         return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
      }

      protected BlockState rotate(BlockState state, Rotation rotation) {
         return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
      }

      protected BlockState mirror(BlockState state, Mirror mirror) {
         return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
      }

      protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
         builder.add(new Property[]{FACING, OPEN});
      }

      public BlockState getStateForPlacement(BlockPlaceContext context) {
         return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
      }
   }

   public static final class Entity extends RandomizableContainerBlockEntity {
      private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
      private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
         protected void onOpen(Level level, BlockPos pos, BlockState state) {
            Entity.this.sound(state, SoundEvents.SLIME_BLOCK_PLACE, 0.7F);
            Entity.this.sound(state, SoundEvents.SNIFFER_EGG_CRACK, 0.6F);
            Entity.this.update(state, true);
         }

         protected void onClose(Level level, BlockPos pos, BlockState state) {
            Entity.this.sound(state, SoundEvents.SLIME_BLOCK_FALL, 0.6F);
            Entity.this.update(state, false);
         }

         protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int previous, int current) {
         }

         public boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == Entity.this;
         }
      };

      public Entity(BlockPos pos, BlockState state) {
         super(GlebaChest.TYPE, pos, state);
      }

      protected void saveAdditional(net.minecraft.nbt.CompoundTag output$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueOutput output = new ValueOutput(output$, r$);
         super.saveAdditional(output$, r$);
         if (!this.trySaveLootTable(output.tag())) {
            ar.hombrosafio.compat.P.saveAllItems(output, this.items);
         }
      }

      protected void loadAdditional(net.minecraft.nbt.CompoundTag input$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueInput input = new ValueInput(input$, r$);
         super.loadAdditional(input$, r$);
         this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
         if (!this.tryLoadLootTable(input.tag())) {
            ar.hombrosafio.compat.P.loadAllItems(input, this.items);
         }
      }

      public int getContainerSize() {
         return 27;
      }

      protected NonNullList<ItemStack> getItems() {
         return this.items;
      }

      protected void setItems(NonNullList<ItemStack> items) {
         this.items = items;
      }

      protected Component getDefaultName() {
         return Component.translatable("block.hombrosafio.gleba_chest");
      }

      protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
         return ChestMenu.threeRows(id, inventory, this);
      }

      public void startOpen(Player user) {
         if (!this.remove && !user.isSpectator()) {
            this.openers
               .incrementOpeners(user, this.getLevel(), this.getBlockPos(), this.getBlockState());
         }
      }

      public void stopOpen(Player user) {
         if (!this.remove && !user.isSpectator()) {
            this.openers.decrementOpeners(user, this.getLevel(), this.getBlockPos(), this.getBlockState());
         }
      }


      void recheckOpen() {
         if (!this.remove) {
            this.openers.recheckOpeners(this.getLevel(), this.getBlockPos(), this.getBlockState());
         }
      }

      private void update(BlockState state, boolean open) {
         if (state.hasProperty(GlebaChest.ChestBlock.OPEN)) {
            this.level.setBlockAndUpdate(this.getBlockPos(), (BlockState)state.setValue(GlebaChest.ChestBlock.OPEN, open));
         }
      }

      private void sound(BlockState state, SoundEvent event, float pitch) {
         this.level
            .playSound(
               null,
               this.worldPosition.getX() + 0.5,
               this.worldPosition.getY() + 0.7,
               this.worldPosition.getZ() + 0.5,
               event,
               SoundSource.BLOCKS,
               0.6F,
               pitch + this.level.getRandom().nextFloat() * 0.1F
            );
      }
   }
}
