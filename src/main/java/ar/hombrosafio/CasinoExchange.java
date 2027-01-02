package ar.hombrosafio;

import net.minecraft.world.entity.npc.AbstractVillager;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.crystal.CrystalColor;
import ar.hombrosafio.crystal.CrystalEvent;
import ar.hombrosafio.oil.Distillation;
import ar.hombrosafio.space.Spaceflight;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

public final class CasinoExchange {
   public static CasinoExchange.ExchangeBlock BLOCK;
   public static Item ITEM;

   private CasinoExchange() {
   }

   public static void register() {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("hombrosafio", "chip_exchange_pedestal");
      ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
      BLOCK = (CasinoExchange.ExchangeBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         blockKey,
         new CasinoExchange.ExchangeBlock(
            Properties.of().strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().sound(SoundType.DEEPSLATE).lightLevel(s -> 3)
         )
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
      ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(BLOCK, new net.minecraft.world.item.Item.Properties()));
      ((BlockItem)ITEM).registerBlocks(Item.BY_BLOCK, ITEM);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyEntries)out -> out.accept(ITEM));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
         if (handler.player.containerMenu instanceof CasinoExchange.ExchangeMenu) {
            handler.player.closeContainer();
         }
      });
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof CasinoExchange.ExchangeMenu) {
               player.closeContainer();
            }
         }
      });
   }

   public static MerchantOffers offers() {
      MerchantOffers offers = new MerchantOffers();
      offers.add(
         new MerchantOffer(
            new ItemCost(Casino.chip(ChipTier.BLUE), Settings.INTERCAMBIO_AZULES_POR_NARANJA.getInt()),
            new ItemStack(Casino.chip(ChipTier.ORANGE)),
            Integer.MAX_VALUE,
            0,
            0.0F
         )
      );
      offers.add(new MerchantOffer(new ItemCost(GreenMerchants.CRYSTAL, 1), new ItemStack(Casino.chip(ChipTier.BLUE)), Integer.MAX_VALUE, 0, 0.0F));
      offers.add(new MerchantOffer(new ItemCost(Casino.chip(ChipTier.GREEN), 10), new ItemStack(Spaceflight.SHIP_ITEM), Integer.MAX_VALUE, 0, 0.0F));
      offers.add(new MerchantOffer(new ItemCost(Casino.chip(ChipTier.BLUE), 20), new ItemStack(Distillation.GASOLINE), Integer.MAX_VALUE, 0, 0.0F));
      Item pink = (Item)CrystalEvent.FRAGMENTS.get(CrystalColor.PINK);

      for (CrystalColor color : CrystalColor.values()) {
         if (color != CrystalColor.PINK) {
            offers.add(new MerchantOffer(new ItemCost((ItemLike)CrystalEvent.FRAGMENTS.get(color), 2), new ItemStack(pink), Integer.MAX_VALUE, 0, 0.0F));
         }
      }

      return offers;
   }

   public static boolean atPedestal(ServerPlayer player, ServerLevel level, BlockPos base) {
      if (player.level() == level
         && player.isAlive()
         && !player.isSpectator()
         && AuthManager.getInstance().isAuthenticated(player)
         && !(player.distanceToSqr(base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5) > 64.0)) {
         BlockState lower = level.getBlockState(base);
         BlockState upper = level.getBlockState(base.above());
         return lower.is(BLOCK)
            && lower.getValue(TallPedestalBlock.HALF) == DoubleBlockHalf.LOWER
            && upper.is(BLOCK)
            && upper.getValue(TallPedestalBlock.HALF) == DoubleBlockHalf.UPPER;
      } else {
         return false;
      }
   }

   public static void open(ServerPlayer player, BlockPos base) {
      if (atPedestal(player, player.level(), base)) {
         CasinoExchange.ExchangeMerchant merchant = new CasinoExchange.ExchangeMerchant(player, base);
         OptionalInt container = player.openMenu(
            new SimpleMenuProvider(
               (id, inv, p) -> new CasinoExchange.ExchangeMenu(id, inv, merchant), Component.translatable("block.hombrosafio.chip_exchange_pedestal")
            )
         );
         if (container.isPresent()) {
            player.sendMerchantOffers(container.getAsInt(), merchant.getOffers(), 1, 0, false, false);
         }
      }
   }

   public static final class ExchangeBlock extends TallPedestalBlock {
      ExchangeBlock(Properties properties) {
         super(properties);
      }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(held, state, level, pos, player, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
         return this.useWithoutItem(state, level, pos, player, hit);
      }

      protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
         if (player instanceof ServerPlayer serverPlayer) {
            if (!Feature.CAMBISTA.on()) {
               SeasonGates.tellClosed(serverPlayer, Feature.CAMBISTA);
               return InteractionResult.SUCCESS;
            }

            CasinoExchange.open(serverPlayer, basePos(pos, state));
         }

         return InteractionResult.SUCCESS;
      }
   }

   public static final class ExchangeMenu extends MerchantMenu {
      private final CasinoExchange.ExchangeMerchant merchant;
      private final Player owner;
      private boolean active = true;

      ExchangeMenu(int id, Inventory inventory, CasinoExchange.ExchangeMerchant merchant) {
         super(id, inventory, merchant);
         this.merchant = merchant;
         this.owner = inventory.player;
      }

      public boolean stillValid(Player player) {
         return this.active && player == this.owner && this.merchant.stillValid(player);
      }

      public void clicked(int index, int button, ClickType input, Player player) {
         if (this.stillValid(player) && index < this.slots.size() && (index >= 0 || index == -999)) {
            super.clicked(index, button, input, player);
         }
      }

      public ItemStack quickMoveStack(Player player, int index) {
         return this.stillValid(player) && index >= 0 && index < this.slots.size() ? super.quickMoveStack(player, index) : ItemStack.EMPTY;
      }

      public void setSelectionHint(int index) {
         if (this.stillValid(this.owner) && index >= 0 && index < this.merchant.getOffers().size()) {
            super.setSelectionHint(index);
         }
      }

      public void tryMoveItems(int index) {
         if (this.stillValid(this.owner) && index >= 0 && index < this.merchant.getOffers().size()) {
            super.tryMoveItems(index);
         }
      }

      public void removed(Player player) {
         if (player == this.owner && this.active) {
            this.active = false;
            super.removed(player);
         }
      }
   }

   public static final class ExchangeMerchant extends AbstractVillager {
      private final ServerPlayer owner;
      private final ServerLevel sourceLevel;
      private final BlockPos base;
      private final MerchantOffers fixedOffers = CasinoExchange.offers();

      ExchangeMerchant(ServerPlayer player, BlockPos base) {
         super(GreenMerchants.TYPE, player.level());
         this.owner = player;
         this.sourceLevel = player.level());
         this.base = base.immutable();
         this.setPos(base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5);
         this.setTradingPlayer(player);
      }

      public MerchantOffers getOffers() {
         return this.fixedOffers;
      }

      public void overrideOffers(MerchantOffers ignored) {
      }

      public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
         return null;
      }

      protected void updateTrades(ServerLevel level) {
      }

      protected void rewardTradeXp(MerchantOffer offer) {
      }

      public void notifyTrade(MerchantOffer offer) {
         offer.resetUses();
      }

      public boolean showProgressBar() {
         return false;
      }

      public boolean canRestock() {
         return false;
      }

      public boolean isClientSide() {
         return false;
      }

      public boolean stillValid(Player player) {
         return player == this.owner && this.getTradingPlayer() == this.owner && CasinoExchange.atPedestal(this.owner, this.sourceLevel, this.base);
      }
   }
}((net.minecraft.server.level.ServerLevel)
