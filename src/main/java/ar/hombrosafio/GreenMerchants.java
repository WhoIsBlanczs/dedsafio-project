package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.MerchantTradeCatalog.Buy;
import ar.hombrosafio.config.Settings;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.PushReaction;

public final class GreenMerchants {
   public static EntityType<GreenMerchantEntity> TYPE;
   public static Item CRYSTAL;
   public static Item SPAWN_EGG;
   public static EntityType<DormantMerchantEntity> DORMANT_TYPE;
   public static Item DORMANT_ITEM;
   public static DormantMerchantBlock DORMANT_BLOCK;
   public static BlockEntityType<DormantMerchantBlockEntity> DORMANT_BLOCK_ENTITY_TYPE;
   public static MenuType<ManagedMerchantMenu> MENU_TYPE;
   public static final int OFFER_COUNT = 7;

   public static int dailyLimit() {
      return Settings.COMERCIANTE_LIMITE_DIARIO.getInt();
   }

   private GreenMerchants() {
   }

   public static void register() {
      MerchantSounds.register();
      MENU_TYPE = (MenuType<ManagedMerchantMenu>)Registry.register(
         BuiltInRegistries.MENU, id("comerciante"), new ExtendedScreenHandlerType<ManagedMerchantMenu, Integer>(ManagedMerchantMenu::new, (net.minecraft.network.codec.StreamCodec)ByteBufCodecs.VAR_INT)
      );
      ResourceKey<EntityType<?>> entityKey = ResourceKey.create(Registries.ENTITY_TYPE, id("comerciante"));
      TYPE = (EntityType<GreenMerchantEntity>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         entityKey,
         P.build(P.noLootTable(Builder.of(GreenMerchantEntity::new, MobCategory.MISC).sized(0.75F, 2.125F).eyeHeight(1.75F).clientTrackingRange(8)), entityKey)
      );
      FabricDefaultAttributeRegistry.register(TYPE, GreenMerchantEntity.createAttributes());
      ResourceKey<Item> crystalKey = ResourceKey.create(Registries.ITEM, id("cristal_verde"));
      CRYSTAL = (Item)Registry.register(BuiltInRegistries.ITEM, crystalKey, new Item(new Properties()));
      ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, id("comerciante_spawn_egg"));
      SPAWN_EGG = (Item)Registry.register(BuiltInRegistries.ITEM, eggKey, new SpawnEggItem(TYPE, 0xFFFFFF, 0xFFFFFF, new Properties()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)output -> output.accept(SPAWN_EGG));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)output -> output.accept(CRYSTAL));
      ResourceKey<EntityType<?>> dormantKey = ResourceKey.create(Registries.ENTITY_TYPE, id("comerciante_apagado"));
      DORMANT_TYPE = (EntityType<DormantMerchantEntity>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         dormantKey,
         P.build(P.noLootTable(Builder.of(DormantMerchantEntity::new, MobCategory.MISC).sized(1.3F, 1.82F).clientTrackingRange(8).fireImmune()), dormantKey)
      );
      ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id("comerciante_apagado"));
      DORMANT_BLOCK = (DormantMerchantBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         blockKey,
         new DormantMerchantBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
               
               .strength(2.0F, 6.0F)
               .noOcclusion()
               .sound(SoundType.METAL)
               .pushReaction(PushReaction.BLOCK)
         )
      );
      DORMANT_BLOCK_ENTITY_TYPE = (BlockEntityType<DormantMerchantBlockEntity>)Registry.register(
         BuiltInRegistries.BLOCK_ENTITY_TYPE, id("comerciante_apagado"), new BlockEntityType(DormantMerchantBlockEntity::new, Set.of(DORMANT_BLOCK), null)
      );
      ResourceKey<Item> figureKey = ResourceKey.create(Registries.ITEM, id("comerciante_apagado"));
      DORMANT_ITEM = (Item)Registry.register(
         BuiltInRegistries.ITEM, figureKey, new DormantMerchantItem(DORMANT_BLOCK, new Properties().stacksTo(16))
      );
      ((BlockItem)DORMANT_ITEM).registerBlocks(Item.BY_BLOCK, DORMANT_ITEM);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register((ModifyEntries)output -> output.accept(DORMANT_ITEM));
      VillagerRetirement.register();
   }

   private static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static int requiredLevel(int index) {
      return index / 2 + 1;
   }

   public static int requiredLevel(MerchantOffer offer, int index) {
      if (index < 6) {
         return requiredLevel(index);
      }

      for (MerchantKind kind : MerchantKind.values()) {
         if (offer.getResult().is(kind.product())) {
            return kind.requiredLevel;
         }
      }

      return 3;
   }

   public static int levelStart(int level) {
      return level <= 1 ? 0 : (level == 2 ? 10 : 30);
   }

   public static int levelForXp(int xp) {
      return xp >= 30 ? 3 : (xp >= 10 ? 2 : 1);
   }

   public static void updateAvailability(MerchantOffers offers, int xp, int[] dailyUses) {
      int level = levelForXp(xp);

      for (int i = 0; i < offers.size(); i++) {
         MerchantOffer offer = (MerchantOffer)offers.get(i);
         offer.resetSpecialPriceDiff();
         offer.resetUses();

         for (int used = 0; used < Math.clamp(i < dailyUses.length ? dailyUses[i] : 0L, 0, dailyLimit()); used++) {
            offer.increaseUses();
         }

         if (requiredLevel(offer, i) > level) {
            offer.setToOutOfStock();
         }
      }
   }

   public static MerchantOffers createOffers() {
      return createOffers(0);
   }

   public static MerchantOffers createOffers(int xp) {
      return createOffers(xp, new int[7]);
   }

   public static MerchantOffers createOffers(int xp, int[] dailyUses) {
      return createOffers(MerchantKind.BAGS, xp, dailyUses);
   }

   public static MerchantOffers createOffers(MerchantKind kind, int xp, int[] dailyUses) {
      return createOffers(kind, xp, dailyUses, MerchantTradeCatalog.roll(RandomSource.create()));
   }

   public static MerchantOffers createOffers(MerchantKind kind, int xp, int[] dailyUses, List<Buy> catalog) {
      if (!MerchantTradeCatalog.isValid(catalog)) {
         throw new IllegalArgumentException("Invalid merchant catalog");
      }

      kind = kind.activeKind();
      MerchantOffers offers = new MerchantOffers();

      for (Buy selected : catalog) {
         buy(offers, selected.item(), selected.quantity());
      }

      offers.add(new MerchantOffer(new ItemCost(CRYSTAL, kind.price), new ItemStack(kind.product()), dailyLimit(), 1, 0.0F));
      updateAvailability(offers, xp, dailyUses);
      return offers;
   }

   public static int discountPercent(int trades) {
      return trades >= 50 ? 15 : (trades >= 25 ? 10 : (trades >= 10 ? 5 : 0));
   }

   public static void applyDiscounts(MerchantOffers offers, int trades) {
      int percent = discountPercent(trades);

      for (MerchantOffer offer : offers) {
         int base = offer.getBaseCostA().getCount();
         offer.setSpecialPriceDiff(-Math.min(base - 1, base * percent / 100));
      }
   }

   private static void buy(MerchantOffers offers, Item resource, int quantity) {
      offers.add(new MerchantOffer(new ItemCost(resource, quantity), new ItemStack(CRYSTAL), dailyLimit(), 1, 0.0F));
   }
}
