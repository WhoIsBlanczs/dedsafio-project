package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import ar.hombrosafio.handbook.HandbookNetwork;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import ar.hombrosafio.missions.DailyMissionData.ObservedProgress;
import ar.hombrosafio.missions.DailyMissionData.Requirement;
import ar.hombrosafio.missions.MissionGoals.Kind;
import ar.hombrosafio.missions.MissionSelectionMenu.Opening;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;

public final class DailyMissions implements ModInitializer {
   public static final int ANIMATION_TICKS = 170;
   private static final double LOCK_RADIUS_SQR = 4096.0;
   public static Item TOKEN;
   public static Item PEDESTAL_ITEM;
   public static MissionPedestalBlock PEDESTAL;
   public static BlockEntityType<MissionPedestalEntity> PEDESTAL_TYPE;
   public static MenuType<MissionSelectionMenu> SELECTION_MENU;
   public static MenuType<MissionRewardMenu> REWARD_MENU;
   private static final Set<UUID> SPACE_WARNINGS = new HashSet();
   private static final List<DailyMissions.PendingFinish> PENDING_FINISHES = new ArrayList();

   public void onInitialize() {
      PayloadTypeRegistry.playS2C().register(MissionPedestalAnimPayload.TYPE, MissionPedestalAnimPayload.CODEC);
      SELECTION_MENU = (MenuType<MissionSelectionMenu>)Registry.register(
         BuiltInRegistries.MENU, id("mission_selection"), new ExtendedScreenHandlerType<MissionSelectionMenu, MissionSelectionMenu.Opening>(MissionSelectionMenu::new, Opening.CODEC)
      );
      REWARD_MENU = (MenuType<MissionRewardMenu>)Registry.register(
         BuiltInRegistries.MENU, id("mission_rewards"), new ExtendedScreenHandlerType<MissionRewardMenu, Boolean>(MissionRewardMenu::new, (net.minecraft.network.codec.StreamCodec)ByteBufCodecs.BOOL)
      );
      ResourceKey<Item> tokenKey = ResourceKey.create(Registries.ITEM, id("daily_mission_token"));
      TOKEN = (Item)Registry.register(BuiltInRegistries.ITEM, tokenKey, new Item(new Properties().stacksTo(1)));
      ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id("daily_mission_pedestal"));
      PEDESTAL = (MissionPedestalBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         blockKey,
         new MissionPedestalBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
               
               .strength(-1.0F, 3600000.0F)
               .noLootTable()
               .noOcclusion()
               .sound(SoundType.DEEPSLATE)
               .lightLevel(s -> 3)
         )
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("daily_mission_pedestal"));
      PEDESTAL_ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(PEDESTAL, new Properties()));
      ((BlockItem)PEDESTAL_ITEM).registerBlocks(Item.BY_BLOCK, PEDESTAL_ITEM);
      PEDESTAL_TYPE = (BlockEntityType<MissionPedestalEntity>)Registry.register(
         BuiltInRegistries.BLOCK_ENTITY_TYPE, id("daily_mission_pedestal"), new BlockEntityType(MissionPedestalEntity::new, Set.of(PEDESTAL), null)
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyEntries)out -> out.accept(PEDESTAL_ITEM));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)out -> out.accept(TOKEN));
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         tickPendingAnimations(server);
         if (server.getTickCount() % 20 == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
               checkAll(player);
            }

            DailyMissionData data = DailyMissionData.get(server);

            for (Claim claim : List.copyOf(data.pending.values())) {
               ServerPlayer player = server.getPlayerList().getPlayer(UUID.fromString(claim.player()));
               Mission mission = (Mission)data.missions.get(claim.date());
               if (player != null && mission != null && eligible(player)) {
                  issue(player, data, mission, claim);
               }
            }
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
         observeAll(handler.player);
         if (handler.player.containerMenu instanceof MissionRewardMenu || handler.player.containerMenu instanceof MissionSelectionMenu) {
            handler.player.closeContainer();
         }

         DailyMissionData.get(server).editors.values().removeIf(handler.player.getUUID()::equals);
         SPACE_WARNINGS.remove(handler.player.getUUID());
      });
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof MissionRewardMenu || player.containerMenu instanceof MissionSelectionMenu) {
               player.closeContainer();
            }

            observeAll(player);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         SPACE_WARNINGS.clear();
         PENDING_FINISHES.clear();
      });
      ServerEntityEvents.ENTITY_LOAD
         .register(
            (Load)(entity, level) -> {
               if (P.entityTags(entity).contains("hs_daily_mission_label")
                  && level.getChunkSource().getChunkNow(entity.blockPosition().getX() >> 4, entity.blockPosition().getZ() >> 4) != null
                  && !MissionPedestalBlock.isBase(level.getBlockState(entity.blockPosition().below(3)))
                  && !MissionPedestalBlock.isBase(level.getBlockState(entity.blockPosition().below(2)))) {
                  entity.discard();
               }
            }
         );
      HandbookNetwork.register();
      DailyMissionCommands.register();
      MissionAdmin.register();
      EventMissions.register();
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", path);
   }

   public static String missionKey(int number) {
      return "mission-" + number;
   }

   private static boolean eligible(ServerPlayer player) {
      return player.isAlive() && !player.isSpectator() && !Gulag.temporaryInventory(player) && AuthManager.getInstance().isAuthenticated(player);
   }

   private static Map<String, Integer> inventoryCounts(ServerPlayer player) {
      HashMap<String, Integer> counts = new HashMap();
      DailyMissionData data = DailyMissionData.get(player.level().getServer());
      boolean changed = false;

      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (stack.is(TOKEN)) {
            changed = refreshToken(player, data, stack) || changed;
         }

         if (!stack.isEmpty()) {
            counts.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
         }
      }

      if (changed) {
         player.getInventory().setChanged();
         player.containerMenu.broadcastChanges();
      }

      return counts;
   }

   private static boolean refreshToken(ServerPlayer player, DailyMissionData data, ItemStack stack) {
      CompoundTag tag = ((CustomData)stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag();
      Mission mission = (Mission)data.missions.get(P.getStringOr(tag, "hs_mission_date", ""));
      Claim claim = mission == null ? null : (Claim)data.claims.get(DailyMissionData.key(mission.date(), player.getUUID().toString()));
      if (claim != null
         && claim.issued()
         && claim.mission().equals(mission.id())
         && claim.player().equals(P.getStringOr(tag, "hs_mission_owner", ""))
         && claim.mission().equals(P.getStringOr(tag, "hs_mission_id", ""))
         && claim.ticket().equals(P.getStringOr(tag, "hs_mission_ticket", ""))) {
         MutableComponent name = Component.literal("§bFicha de misión · " + mission.title());
         if (name.equals(stack.get(DataComponents.CUSTOM_NAME))) {
            return false;
         }

         ItemStack appearance = token(player, mission, claim);
         stack.set(DataComponents.CUSTOM_NAME, (Component)appearance.get(DataComponents.CUSTOM_NAME));
         stack.set(DataComponents.LORE, (ItemLore)appearance.get(DataComponents.LORE));
         return true;
      } else {
         return false;
      }
   }

   public static void checkAll(ServerPlayer player) {
      if (eligible(player)) {
         List<Mission> active = DailyMissionData.get(player.level().getServer()).activeMissions();
         Map<String, Integer> counts = inventoryCounts(player);

         for (Mission mission : active) {
            checkPlayer(player, mission.date(), counts);
         }
      }
   }

   public static void observeAll(ServerPlayer player) {
      if (eligible(player)) {
         List<Mission> active = DailyMissionData.get(player.level().getServer()).activeMissions();
         if (!active.isEmpty()) {
            Map<String, Integer> counts = inventoryCounts(player);

            for (Mission mission : active) {
               observeProgress(player, mission.date(), counts);
            }
         }
      }
   }

   public static int progress(ServerPlayer player, Mission mission, Requirement goal) {
      return progress(player, mission, goal, null);
   }

   private static int progress(ServerPlayer player, Mission mission, Requirement goal, Map<String, Integer> inventory) {
      Kind kind = Kind.of(goal.kind());
      if (kind == Kind.ITEM) {
         return inventory != null ? (Integer)inventory.getOrDefault(goal.item(), 0) : count(player, goal);
      }

      DailyMissionData data = DailyMissionData.get(player.level().getServer());
      String key = DailyMissionData.key(mission.date(), player.getUUID().toString());
      if (kind == Kind.VISIT) {
         if (player.level().dimension().location().toString().equals(goal.item())) {
            return 1;
         }

         ObservedProgress seen = (ObservedProgress)data.progress.get(key);
         return seen != null && seen.mission().equals(mission.id()) ? Math.min(1, (Integer)seen.items().getOrDefault(MissionGoals.key(goal), 0)) : 0;
      } else {
         int current = stat(player, kind, goal.item());
         return current < 0 ? 0 : Math.max(0, current - data.baseline(key, mission, MissionGoals.key(goal), current));
      }
   }

   private static int stat(ServerPlayer player, Kind kind, String target) {
      ServerStatsCounter stats = player.getStats();
      ResourceLocation id = ResourceLocation.tryParse(target);

      return switch (kind) {
         case KILL -> "*".equals(target)
            ? stats.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS))
            : (id == null ? -1 : BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(t -> stats.getValue(Stats.ENTITY_KILLED.get(t))).orElse(-1));
         case MINE -> id == null ? -1 : BuiltInRegistries.BLOCK.getOptional(id).map(b -> stats.getValue(Stats.BLOCK_MINED.get(b))).orElse(-1);
         case CRAFT -> id == null ? -1 : BuiltInRegistries.ITEM.getOptional(id).map(i -> stats.getValue(Stats.ITEM_CRAFTED.get(i))).orElse(-1);
         case FISH -> stats.getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT));
         case BREED -> stats.getValue(Stats.CUSTOM.get(Stats.ANIMALS_BRED));
         default -> -1;
      };
   }

   public static int count(ServerPlayer player, Requirement goal) {
      Item item = (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.parse(goal.item()));
      if (item != null && item != Items.AIR) {
         if (Gulag.temporaryInventory(player)) {
            return Gulag.originalItemCount(player, item);
         }

         int count = 0;

         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
               count += stack.getCount();
            }
         }

         return count;
      } else {
         return 0;
      }
   }

   public static void checkPlayer(ServerPlayer player, String date) {
      if (eligible(player)) {
         checkPlayer(player, date, inventoryCounts(player));
      }
   }

   private static void checkPlayer(ServerPlayer player, String date, Map<String, Integer> counts) {
      DailyMissionData data = DailyMissionData.get(player.level().getServer());
      Mission mission = (Mission)data.missions.get(date);
      if (mission != null && mission.active() && !mission.manual() && !mission.items().isEmpty()) {
         observeProgress(player, date, counts);
         String key = DailyMissionData.key(date, player.getUUID().toString());
         Claim claim = (Claim)data.claims.get(key);
         if (claim == null || !claim.issued()) {
            if (claim == null) {
               if (!mission.items().stream().allMatch(goal -> progress(player, mission, goal, counts) >= goal.count())) {
                  return;
               }

               claim = new Claim(date, player.getUUID().toString(), mission.id(), UUID.randomUUID().toString(), false, false);
               data.putClaim(key, claim);
            }

            issue(player, data, mission, claim);
         }
      }
   }

   public static void observeProgress(ServerPlayer player, String date) {
      if (eligible(player)) {
         observeProgress(player, date, inventoryCounts(player));
      }
   }

   private static void observeProgress(ServerPlayer player, String date, Map<String, Integer> inventory) {
      DailyMissionData data = DailyMissionData.get(player.level().getServer());
      Mission mission = (Mission)data.missions.get(date);
      if (mission != null && mission.active()) {
         String key = DailyMissionData.key(date, player.getUUID().toString());
         Claim claim = (Claim)data.claims.get(key);
         LinkedHashMap<String, Integer> counts = new LinkedHashMap();

         for (Requirement goal : mission.items()) {
            counts.put(MissionGoals.key(goal), claim != null ? goal.count() : Math.min(goal.count(), progress(player, mission, goal, inventory)));
         }

         data.observe(key, mission, counts);
      }
   }

   public static void issue(ServerPlayer player, DailyMissionData data, Mission mission, Claim claim) {
      if (eligible(player)) {
         String key = DailyMissionData.key(claim.date(), claim.player());
         Claim current = (Claim)data.claims.get(key);
         if (current != null
            && !current.issued()
            && current.ticket().equals(claim.ticket())
            && claim.player().equals(player.getUUID().toString())
            && claim.mission().equals(mission.id())) {
            if (mission.secondary()) {
               SecondaryMissions.pay(player, data, mission, current);
            } else if (player.getInventory().getFreeSlot() < 0) {
               if (SPACE_WARNINGS.add(player.getUUID())) {
                  P.sendOverlayMessage(player, Component.literal("§b¡Objetivos conseguidos! Hacé espacio en tu inventario para recibir la ficha."));
               }
            } else {
               ItemStack stack = token(player, mission, claim);
               if (player.getInventory().add(stack)) {
                  data.putClaim(key, claim.withIssued());
                  SPACE_WARNINGS.remove(player.getUUID());
                  player.containerMenu.broadcastChanges();
                  P.sendOverlayMessage(player, 
                     Component.literal("§b¡Recibiste la ficha de " + mission.title() + "! Entregala en el pedestal. Conservás tus objetos.")
                  );
                  player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.65F, 1.3F);
               }
            }
         }
      }
   }

   public static ItemStack token(ServerPlayer player, Mission mission, Claim claim) {
      ItemStack stack = new ItemStack(TOKEN);
      CompoundTag tag = new CompoundTag();
      tag.putString("hs_mission_date", claim.date());
      tag.putString("hs_mission_owner", claim.player());
      tag.putString("hs_mission_id", claim.mission());
      tag.putString("hs_mission_ticket", claim.ticket());
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      stack.set(DataComponents.CUSTOM_NAME, Component.literal("§bFicha de misión · " + mission.title()));
      stack.set(
         DataComponents.LORE,
         new ItemLore(
            List.of(
               Component.literal("§7" + mission.title()),
               Component.literal("§7" + player.getName().getString()),
               Component.literal("§3Entregala en el pedestal de misiones.")
            )
         )
      );
      return stack;
   }

   public static boolean redeem(ServerPlayer player, ItemStack held, BlockPos pos) {
      if (!eligible(player)) {
         return false;
      }

      if (!MissionRewards.atPedestal(player, pos)) {
         return false;
      }

      if (!held.is(TOKEN)) {
         status(player);
         return false;
      }

      CompoundTag tag = ((CustomData)held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag();
      String date = P.getStringOr(tag, "hs_mission_date", "");
      String owner = P.getStringOr(tag, "hs_mission_owner", "");
      DailyMissionData data = DailyMissionData.get(player.level().getServer());
      Claim claim = (Claim)data.claims.get(DailyMissionData.key(date, player.getUUID().toString()));
      if (owner.equals(player.getUUID().toString())
         && claim != null
         && claim.issued()
         && claim.ticket().equals(P.getStringOr(tag, "hs_mission_ticket", ""))
         && claim.mission().equals(P.getStringOr(tag, "hs_mission_id", ""))) {
         claim = TokenBlanczs.reabrir(player, data, claim, pos);
         if (claim.submitted()) {
            MissionRewards.openClaim(player, claim, pos);
            return false;
         }

         Mission mission = (Mission)data.missions.get(date);
         if (mission != null && mission.id().equals(claim.mission())) {
            int busyTicks = busyRemainingTicks(player.level().dimension(), pos);
            if (busyTicks > 0) {
               int seconds = Math.max(1, (int)Math.ceil(busyTicks / 20.0));
               P.sendOverlayMessage(player, Component.literal("§eEl pedestal está en uso. Esperá " + seconds + " s para entregar tu ficha."));
               return false;
            } else if (!data.assignReward(claim)) {
               P.sendOverlayMessage(player, Component.literal("§eLos premios todavía no están configurados. Conservá tu ficha y avisale a un admin."));
               return false;
            } else {
               Claim submitted = claim.withSubmitted();
               data.putClaim(DailyMissionData.key(date, owner), submitted);
               held.shrink(1);
               player.containerMenu.broadcastChanges();
               P.sendOverlayMessage(player, Component.literal("§a✔ Ficha aceptada: §f" + mission.title()));
               broadcastAnimation((ServerLevel)player.level(), pos);
               PENDING_FINISHES.add(new DailyMissions.PendingFinish(player.getUUID(), submitted, mission.title(), pos, player.level().dimension(), 170));
               return true;
            }
         } else {
            return false;
         }
      } else {
         P.sendOverlayMessage(player, Component.literal("§cEsta ficha no corresponde a una misión que hayas conseguido."));
         return false;
      }
   }

   public static void broadcastAnimation(ServerLevel level, BlockPos pos) {
      MissionPedestalAnimPayload payload = new MissionPedestalAnimPayload(pos.immutable(), level.dimension().location(), 170);
      Vec3 center = Vec3.atCenterOf(pos);

      for (ServerPlayer viewer : level.players()) {
         if (viewer.position().distanceToSqr(center) <= 9216.0 && ServerPlayNetworking.canSend(viewer, MissionPedestalAnimPayload.TYPE)) {
            ServerPlayNetworking.send(viewer, payload);
         }
      }
   }

   public static boolean hasPendingAnimations() {
      return !PENDING_FINISHES.isEmpty();
   }

   public static int busyRemainingTicks(ResourceKey<Level> dimension, BlockPos pos) {
      int maxRemaining = 0;

      for (DailyMissions.PendingFinish entry : PENDING_FINISHES) {
         if (entry.dimension.equals(dimension) && entry.pos.distSqr(pos) <= 4096.0) {
            maxRemaining = Math.max(maxRemaining, entry.remaining);
         }
      }

      return maxRemaining;
   }

   public static void flushPendingAnimations(MinecraftServer server) {
      ArrayList<DailyMissions.PendingFinish> copy = new ArrayList(PENDING_FINISHES);
      PENDING_FINISHES.clear();

      for (DailyMissions.PendingFinish entry : copy) {
         spawnClimaxParticles(server.getLevel(entry.dimension), entry.pos);
         finishPedestalClaim(server, entry);
      }
   }

   private static void tickPendingAnimations(MinecraftServer server) {
      if (!PENDING_FINISHES.isEmpty()) {
         Iterator<DailyMissions.PendingFinish> it = PENDING_FINISHES.iterator();

         while (it.hasNext()) {
            DailyMissions.PendingFinish entry = (DailyMissions.PendingFinish)it.next();
            entry.remaining--;
            if (entry.remaining == 8) {
               spawnClimaxParticles(server.getLevel(entry.dimension), entry.pos);
            }

            if (entry.remaining <= 0) {
               finishPedestalClaim(server, entry);
               it.remove();
            }
         }
      }
   }

   private static void spawnClimaxParticles(ServerLevel level, BlockPos pos) {
      if (level != null) {
         double cx = pos.getX() + 0.5;
         double cy = pos.getY() + 2.38;
         double cz = pos.getZ() + 0.5;
         level.sendParticles(ParticleTypes.FLASH, cx, cy, cz, 1, 0.0, 0.0, 0.0, 0.0);
         level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 38, 0.35, 0.35, 0.35, 0.14);
         level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cx, cy, cz, 55, 0.45, 0.45, 0.45, 0.16);
      }
   }

   private static void finishPedestalClaim(MinecraftServer server, DailyMissions.PendingFinish entry) {
      ServerPlayer player = server.getPlayerList().getPlayer(entry.playerId);
      if (player != null) {
         player.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 15));
         player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§b§l¡MISIÓN COMPLETADA!")));
         player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§f" + entry.title)));
         P.sendOverlayMessage(player, Component.literal("§bEntregaste la misión: §f" + entry.title));
         if (player.containerMenu == player.inventoryMenu && MissionRewards.atPedestal(player, entry.pos)) {
            MissionRewards.openClaim(player, entry.claim, entry.pos);
         }
      }
   }

   public static void status(ServerPlayer player) {
      if (eligible(player)) {
         DailyMissionData data = DailyMissionData.get(player.level().getServer());
         if (data.activeMissions().isEmpty()) {
            player.sendSystemMessage(Component.literal("§7No hay misiones activas."));
         } else {
            for (Mission mission : data.activeMissions()) {
               status(player, data, mission);
            }
         }
      }
   }

   private static void status(ServerPlayer player, DailyMissionData data, Mission mission) {
      MutableComponent text = Component.literal(
         mission.secondary()
            ? "§6Secundaria · §f" + mission.title() + " §7· paga " + AuctionMoney.format(mission.chips())
            : "§bMisión principal · §f" + mission.title()
      );
      Claim claim = (Claim)data.claims.get(DailyMissionData.key(mission.date(), player.getUUID().toString()));

      for (Requirement goal : mission.items()) {
         int progress = claim == null ? Math.min(goal.count(), progress(player, mission, goal)) : goal.count();
         text.append(Component.literal("\n" + (progress >= goal.count() ? "§a✔ " : "§7• ")))
            .append(MissionGoals.label(goal))
            .append(Component.literal(" §7" + progress + "/" + goal.count()));
      }

      if (mission.secondary()) {
         text.append(
            Component.literal(
               claim == null
                  ? "\n§7Al completarla, las fichas entran solas a tu banco."
                  : (claim.submitted() ? "\n§6Cobrada: las fichas ya están en tu banco." : "\n§eCompletada: el pago se acredita en cuanto se pueda.")
            )
         );
      } else {
         text.append(
            Component.literal(
               claim == null
                  ? (
                     mission.manual()
                        ? "\n§7Participación en evento: un administrador te otorgará esta misión."
                        : "\n§7Completá la lista. Los objetos se conservan; lo demás cuenta desde que empezó la misión."
                  )
                  : (
                     claim.submitted()
                        ? "\n§aMisión entregada. Abrí el pedestal para retirar tus premios."
                        : (claim.issued() ? "\n§bFicha recibida. Entregala en el pedestal." : "\n§eHacé espacio para recibir la ficha.")
                  )
            )
         );
      }

      player.sendSystemMessage(text);
   }

   private static final class PendingFinish {
      final UUID playerId;
      final Claim claim;
      final String title;
      final BlockPos pos;
      final ResourceKey<Level> dimension;
      int remaining;

      PendingFinish(UUID playerId, Claim claim, String title, BlockPos pos, ResourceKey<Level> dimension, int remaining) {
         this.playerId = playerId;
         this.claim = claim;
         this.title = title;
         this.pos = pos.immutable();
         this.dimension = dimension;
         this.remaining = remaining;
      }
   }
}
