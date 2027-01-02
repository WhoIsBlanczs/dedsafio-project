package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auction.AdminAuctions;
import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonGates;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.team.Team;
import ar.hombrosafio.team.TeamManager;
import ar.hombrosafio.team.TeamRank;
import ar.hombrosafio.team.TeamSafeStorage;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.math.Transformation;
import com.mojang.serialization.JsonOps;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class SafeManager {
   public static final ResourceLocation SAFE_ID = ResourceLocation.fromNamespaceAndPath("hombrosafio", "safe");
   public static final ResourceLocation SAFE_VISUAL_ID = ResourceLocation.fromNamespaceAndPath("hombrosafio", "safe_visual");
   public static final ResourceLocation SAFE_MENU_ID = ResourceLocation.fromNamespaceAndPath("hombrosafio", "safe_menu");
   public static SafeBlock SAFE_BLOCK;
   public static Block SAFE_VISUAL_BLOCK;
   public static Item SAFE_ITEM;
   public static MenuType<SafeMenu> SAFE_MENU_TYPE;
   public static PersonalSafeBlock PERSONAL_SAFE_BLOCK;
   public static Item PERSONAL_SAFE_ITEM;
   public static MenuType<SafeMenu> PERSONAL_MENU_TYPE;
   private static final Map<TeamSafeStorage, SimpleContainer> TEAM_CONTAINERS = new IdentityHashMap();

   private SafeManager() {
   }

   public static void register() {
      if (SAFE_BLOCK == null) {
         ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, SAFE_ID);
         ResourceKey<Block> visualKey = ResourceKey.create(Registries.BLOCK, SAFE_VISUAL_ID);
         ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, SAFE_ID);
         ResourceKey<MenuType<?>> menuKey = ResourceKey.create(Registries.MENU, SAFE_MENU_ID);
         SAFE_VISUAL_BLOCK = (Block)Registry.register(
            BuiltInRegistries.BLOCK, visualKey, new SafeManager.SafeVisualBlock(Properties.of().noOcclusion().noLootTable())
         );
         SAFE_BLOCK = (SafeBlock)Registry.register(
            BuiltInRegistries.BLOCK,
            blockKey,
            new SafeBlock(Properties.of().strength(5.0F, 1200.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops())
         );
         SAFE_ITEM = (Item)Registry.register(
            BuiltInRegistries.ITEM, itemKey, new BlockItem(SAFE_BLOCK, new net.minecraft.world.item.Item.Properties().stacksTo(64))
         );
         SAFE_MENU_TYPE = (MenuType<SafeMenu>)Registry.register(BuiltInRegistries.MENU, menuKey, new MenuType(SafeMenu::new, FeatureFlagSet.of()));
         ResourceLocation atmId = ResourceLocation.fromNamespaceAndPath("hombrosafio", "personal_safe");
         ResourceKey<Block> atmBlock = ResourceKey.create(Registries.BLOCK, atmId);
         ResourceKey<Item> atmItem = ResourceKey.create(Registries.ITEM, atmId);
         ResourceKey<MenuType<?>> atmMenu = ResourceKey.create(Registries.MENU, ResourceLocation.fromNamespaceAndPath("hombrosafio", "personal_safe_menu"));
         PERSONAL_SAFE_BLOCK = (PersonalSafeBlock)Registry.register(
            BuiltInRegistries.BLOCK,
            atmBlock,
            new PersonalSafeBlock(
               Properties.of().strength(4.0F, 1200.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)
            )
         );
         PERSONAL_SAFE_ITEM = (Item)Registry.register(
            BuiltInRegistries.ITEM, atmItem, new BlockItem(PERSONAL_SAFE_BLOCK, new net.minecraft.world.item.Item.Properties())
         );
         PERSONAL_MENU_TYPE = (MenuType<SafeMenu>)Registry.register(BuiltInRegistries.MENU, atmMenu, new MenuType(SafeMenu::personal, FeatureFlagSet.of()));
         PayloadTypeRegistry.playS2C().register(SafeViewPayload.TYPE, SafeViewPayload.CODEC);
         ServerLifecycleEvents.SERVER_STARTING.register((ServerStarting)server -> TEAM_CONTAINERS.clear());
         ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> TEAM_CONTAINERS.clear());
         PayloadTypeRegistry.playS2C().register(SafeBalancePayload.TYPE, SafeBalancePayload.CODEC);
         PayloadTypeRegistry.playS2C().register(OpenSafePayload.TYPE, OpenSafePayload.CODEC);
         PayloadTypeRegistry.playC2S().register(SafeActionPayload.TYPE, SafeActionPayload.CODEC);
         ServerPlayNetworking.registerGlobalReceiver(SafeActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (AuthManager.getInstance().isAuthenticated(player)) {
               context.server().execute(() -> {
                  if (AuthManager.getInstance().isAuthenticated(player)) {
                     handleAction(player, payload);
                  }
               });
            }
         });
      }
   }

   public static String displayTag(BlockPos origin) {
      return "hs_safe_" + origin.getX() + "_" + origin.getY() + "_" + origin.getZ();
   }

   public static void ensureDisplay(ServerLevel level, BlockPos origin, Direction facing) {
      String tag = displayTag(origin);
      List<BlockDisplay> existing = level.getEntitiesOfClass(BlockDisplay.class, new AABB(origin).inflate(6.0), e -> P.entityTags(e).contains(tag));
      if (existing.isEmpty()) {
         BlockDisplay display = (BlockDisplay)ar.hombrosafio.compat.P.create(EntityType.BLOCK_DISPLAY, level, EntitySpawnReason.COMMAND);
         if (display != null) {
            display.setPos(origin.getX(), origin.getY(), origin.getZ());
            display.setBlockState((BlockState)SAFE_VISUAL_BLOCK.defaultBlockState().setValue(SafeBlock.FACING, facing));
            display.setTransformation(new Transformation(new Vector3f(0.0F, 0.0F, 0.0F), new Quaternionf(), new Vector3f(4.0F, 4.0F, 4.0F), new Quaternionf()));
            display.setViewRange(4.0F);
            display.addTag(tag);
            display.addTag("hs_safe_visual");
            level.addFreshEntity(display);
         }
      }
   }

   public static void removeDisplay(ServerLevel level, BlockPos origin) {
      String tag = displayTag(origin);
      level.getEntitiesOfClass(BlockDisplay.class, new AABB(origin).inflate(6.0), e -> P.entityTags(e).contains(tag)).forEach(Entity::discard);
   }

   public static void openSafe(ServerPlayer player) {
      openTeamSafe(player, null);
   }

   public static void openTeamSafe(ServerPlayer player, BlockPos anchor) {
      Team team = TeamManager.getInstance().getTeamByPlayer(player.getUUID());
      if (team == null) {
         P.sendOverlayMessage(player, Component.literal("Necesitás un equipo para usar esta safe."));
      } else {
         open(player, new SafeManager.Account(team, null), anchor);
      }
   }

   public static void openPersonalSafe(ServerPlayer player) {
      openPersonalSafe(player, null);
   }

   public static void openPersonalSafe(ServerPlayer player, BlockPos anchor) {
      PlayerState data = Hombrosafio.instance().getPlayerState(player);
      if (data != null) {
         open(player, new SafeManager.Account(null, data), anchor);
      }
   }

   private static void open(ServerPlayer player, SafeManager.Account account, BlockPos anchor) {
      if (!Feature.BOVEDA.on()) {
         SeasonGates.tellClosed(player, Feature.BOVEDA);
      } else {
         SafeManager.Session session = new SafeManager.Session(player, account, anchor);
         if (session.canView(player)) {
            boolean team = account.team != null;

            SimpleContainer container;
            try {
               container = team ? teamContainer(player, account) : new SimpleContainer(0);
               account.setFunds(account.funds());
            } catch (RuntimeException e) {
               player.sendSystemMessage(Component.literal("No se pudo leer la safe; sus datos se conservaron."));
               return;
            }

            MenuType<SafeMenu> type = team ? SAFE_MENU_TYPE : PERSONAL_MENU_TYPE;
            player.openMenu(
               new SimpleMenuProvider(
                  (id, inventory, p) -> new SafeMenu(type, id, inventory, team, container, session),
                  Component.literal(team ? "Safe del equipo · " + account.team.getName() : "Cajero personal")
               )
            );
            if (player.containerMenu instanceof SafeMenu menu) {
               menu.broadcastChanges();
            }

            player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.8F, 0.85F);
         }
      }
   }

   private static SimpleContainer teamContainer(ServerPlayer player, SafeManager.Account account) {
      TeamSafeStorage data = account.team.getSafe();
      SimpleContainer existing = (SimpleContainer)TEAM_CONTAINERS.get(data);
      if (existing != null) {
         return existing;
      }

      SafeManager.SharedSafeContainer container = new SafeManager.SharedSafeContainer();
      RegistryOps<JsonElement> ops = player.registryAccess().createSerializationContext(JsonOps.INSTANCE);
      if (data.items != null) {
         for (int i = 0; i < Math.min(9, data.items.size()); i++) {
            String saved = (String)data.items.get(i);
            if (saved != null && !saved.isBlank()) {
               container.setItem(i, (ItemStack)ItemStack.OPTIONAL_CODEC.parse(ops, JsonParser.parseString(saved)).getOrThrow());
            }
         }
      }

      container.save = () -> {
         ArrayList<String> items = new ArrayList(9);

         for (int ix = 0; ix < 9; ix++) {
            ItemStack stack = container.getItem(ix);
            items.add(stack.isEmpty() ? "" : ((JsonElement)ItemStack.OPTIONAL_CODEC.encodeStart(ops, stack).getOrThrow()).toString());
         }

         data.items = items;
         account.save();
      };
      TEAM_CONTAINERS.put(data, container);
      return container;
   }

   public static void sync(ServerPlayer player) {
      PlayerState data = Hombrosafio.instance().getPlayerState(player);
      if (data != null) {
         SafeManager.Account account = new SafeManager.Account(null, data);
         SafeFunds funds = account.funds();
         account.setFunds(funds);
         ServerPlayNetworking.send(player, new SafeBalancePayload(funds.red(), funds.green(), funds.blue()));
      }
   }

   private static SafeManager.Session writableSession(ServerPlayer player) {
      return player.containerMenu instanceof SafeMenu menu && menu.session != null && menu.session.canWrite() ? menu.session : null;
   }

   public static void handleAction(ServerPlayer player, SafeActionPayload payload) {
      if (player.containerMenu instanceof SafeMenu menu && payload.containerId() == menu.containerId && writableSession(player) != null) {
         if (payload.red() >= 0 && payload.green() >= 0 && payload.blue() >= 0) {
            boolean changed = false;
            switch (payload.action()) {
               case "deposit":
               case "withdraw":
                  ChipTier[] tiers = new ChipTier[]{ChipTier.RED, ChipTier.GREEN, ChipTier.BLUE};
                  int[] counts = new int[]{payload.red(), payload.green(), payload.blue()};

                  for (int i = 0; i < tiers.length; i++) {
                     if (counts[i] > 0) {
                        changed |= "deposit".equals(payload.action())
                           ? deposit(player, tiers[i], counts[i], false)
                           : withdraw(player, tiers[i], counts[i], false);
                     }
                  }

                  if (changed) {
                     feedback(player, "deposit".equals(payload.action()) ? "Fichas depositadas." : "Fichas retiradas.", "deposit".equals(payload.action()));
                  } else {
                     P.sendOverlayMessage(player, Component.literal("No se pudo completar: revisá el saldo, las fichas y el espacio libre."));
                  }

                  return;
               case "deposit_all":
                  depositAll(player);
                  return;
            }
         }
      }
   }

   public static boolean deposit(ServerPlayer player, ChipTier tier, int amount) {
      return deposit(player, tier, amount, true);
   }

   public static boolean deposit(ServerPlayer player, ChipTier tier, int amount, boolean feedback) {
      SafeManager.Session session = writableSession(player);
      if (session != null && tier != null && tier != ChipTier.ORANGE && amount >= 0) {
         Item item = Casino.chip(tier);
         int have = 0;

         for (ItemStack stack : P.getNonEquipmentItems(player.getInventory())) {
            if (stack.is(item)) {
               have += stack.getCount();
            }
         }

         int take = amount == 0 ? have : Math.min(amount, have);
         if (take == 0) {
            return false;
         }

         SafeFunds next;
         try {
            next = session.account.funds().credit(tier.value, take);
         } catch (ArithmeticException | IllegalArgumentException e) {
            return false;
         }

         int left = take;

         for (ItemStack stack : P.getNonEquipmentItems(player.getInventory())) {
            if (stack.is(item) && left > 0) {
               int n = Math.min(left, stack.getCount());
               stack.shrink(n);
               left -= n;
            }
         }

         session.account.setFunds(next);
         commit(player, session);
         if (feedback) {
            feedback(player, "Guardaste " + tier.describe(take) + ".", true);
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean withdraw(ServerPlayer player, ChipTier tier, int amount) {
      return withdraw(player, tier, amount, true);
   }

   public static boolean withdraw(ServerPlayer player, ChipTier tier, int amount, boolean feedback) {
      SafeManager.Session session = writableSession(player);
      if (session != null && tier != null && tier != ChipTier.ORANGE && amount >= 0) {
         ItemStack prototype = new ItemStack(Casino.chip(tier));
         int capacity = 0;

         for (ItemStack stack : P.getNonEquipmentItems(player.getInventory())) {
            if (stack.isEmpty()) {
               capacity += prototype.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(stack, prototype)) {
               capacity += Math.max(0, prototype.getMaxStackSize() - stack.getCount());
            }
         }

         int wanted = amount == 0 ? capacity : Math.min(capacity, amount);

         int give;
         try {
            if (session.account.team == null) {
               long reserved = AdminAuctions.reserved(player.level().getServer(), player.getUUID());
               BigInteger available = session.account.funds().value().subtract(BigInteger.valueOf(reserved)).max(BigInteger.ZERO);
               give = available.divide(BigInteger.valueOf(tier.value)).min(BigInteger.valueOf(wanted)).intValueExact();
               if (give == 0 && reserved > 0L) {
                  P.sendOverlayMessage(player, Component.literal("Tenés " + AuctionMoney.format(reserved) + " reservadas por tu puja en la subasta."));
               }
            } else {
               give = session.account.funds().available(tier.value, wanted);
            }
         } catch (IllegalStateException e) {
            P.sendOverlayMessage(player, Component.literal("Cajero pausado: no se pudo verificar la reserva de la subasta."));
            return false;
         }

         if (give == 0) {
            return false;
         }

         int inserted = 0;
         int left = give;

         while (left > 0) {
            int batch = Math.min(prototype.getMaxStackSize(), left);
            ItemStack stack = new ItemStack(prototype.getItem(), batch);
            player.getInventory().add(stack);
            inserted += batch - stack.getCount();
            left -= batch;
            if (!stack.isEmpty()) {
               break;
            }
         }

         if (inserted == 0) {
            return false;
         }

         session.account.setFunds(session.account.funds().debit(tier.value, inserted));
         commit(player, session);
         if (feedback) {
            feedback(player, "Retiraste " + tier.describe(inserted) + ".", false);
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean depositAll(ServerPlayer player) {
      if (writableSession(player) == null) {
         return false;
      }

      boolean changed = false;

      for (ChipTier tier : new ChipTier[]{ChipTier.RED, ChipTier.GREEN, ChipTier.BLUE}) {
         changed |= deposit(player, tier, 0, false);
      }

      if (changed) {
         feedback(player, "Guardaste todas tus fichas; el saldo se convirtió automáticamente.", true);
      }

      return changed;
   }

   private static void commit(ServerPlayer player, SafeManager.Session session) {
      session.account.save();
      player.getInventory().setChanged();
      if (session.account.team == null) {
         sync(player);
      }

      player.containerMenu.broadcastChanges();
   }

   private static void feedback(ServerPlayer player, String message, boolean depositing) {
      if (depositing) {
         player.level().playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.9F, 1.1F);
      } else {
         player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.2F);
      }

      P.sendOverlayMessage(player, Component.literal(message));
   }

   static final class Account {
      final Team team;
      final PlayerState personal;

      Account(Team team, PlayerState personal) {
         this.team = team;
         this.personal = personal;
      }

      SafeFunds funds() {
         if (this.team != null) {
            TeamSafeStorage data = this.team.getSafe();
            return SafeFunds.ofRaw(data.red, data.green, data.blue);
         } else {
            return SafeFunds.ofRaw(this.personal.safeRed, this.personal.safeGreen, this.personal.safeBlue);
         }
      }

      void setFunds(SafeFunds funds) {
         if (this.team != null) {
            TeamSafeStorage data = this.team.getSafe();
            data.red = funds.red();
            data.green = funds.green();
            data.blue = funds.blue();
         } else {
            this.personal.safeRed = funds.red();
            this.personal.safeGreen = funds.green();
            this.personal.safeBlue = funds.blue();
         }
      }

      void save() {
         if (this.team != null) {
            TeamManager.getInstance().save();
         } else {
            Hombrosafio.instance().persist();
         }
      }
   }

   public static final class SafeVisualBlock extends Block {
      public SafeVisualBlock(Properties properties) {
         super(properties);
         this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(SafeBlock.FACING, Direction.NORTH));
      }

      protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
         builder.add(new Property[]{SafeBlock.FACING});
      }
   }

   static final class Session {
      final ServerPlayer player;
      final SafeManager.Account account;
      final ServerLevel level;
      final BlockPos anchor;

      Session(ServerPlayer player, SafeManager.Account account, BlockPos anchor) {
         this.player = player;
         this.account = account;
         this.level = ((net.minecraft.server.level.ServerLevel)player.level());
         this.anchor = anchor == null ? null : anchor.immutable();
      }

      boolean canView(Player viewer) {
         if (Gulag.managed(this.player)) {
            return false;
         }

         if (viewer == this.player && this.player.isAlive() && !this.player.isSpectator() && this.player.level() == this.level) {
            if (this.account.team == null
               || TeamManager.getInstance().getTeamByPlayer(this.player.getUUID()) == this.account.team && this.account.team.isMember(this.player.getUUID())) {
               if (this.anchor == null) {
                  return true;
               }

               if (this.level.getChunkSource().getChunkNow(this.anchor.getX() >> 4, this.anchor.getZ() >> 4) == null) {
                  return false;
               }

               BlockState state = this.level.getBlockState(this.anchor);
               if (!state.is(this.account.team != null ? SafeManager.SAFE_BLOCK : SafeManager.PERSONAL_SAFE_BLOCK)) {
                  return false;
               }

               double center = this.account.team != null ? 2.0 : 0.5;
               return this.player.distanceToSqr(this.anchor.getX() + center, this.anchor.getY() + 1, this.anchor.getZ() + center) <= 64.0;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }

      boolean canWrite() {
         return this.canView(this.player) && (this.account.team == null || this.account.team.hasRank(this.player.getUUID(), TeamRank.OFFICER));
      }
   }

   private static final class SharedSafeContainer extends SimpleContainer {
      Runnable save;

      SharedSafeContainer() {
         super(9);
      }

      public void setChanged() {
         super.setChanged();
         if (this.save != null) {
            this.save.run();
         }
      }
   }
}
