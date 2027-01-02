package ar.hombrosafio.handbook;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.Compressor;
import ar.hombrosafio.CompressorRecipe;
import ar.hombrosafio.DisabledNetheriteArmor;
import ar.hombrosafio.ModeratorAccess;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.handbook.HandbookPayload.Goal;
import ar.hombrosafio.handbook.HandbookPayload.MissionView;
import ar.hombrosafio.handbook.HandbookPayload.RecipeInfo;
import ar.hombrosafio.limbo.LimboAccess;
import ar.hombrosafio.missions.DailyMissionData;
import ar.hombrosafio.missions.DailyMissions;
import ar.hombrosafio.missions.MissionGoals;
import ar.hombrosafio.missions.DailyMissionData.Claim;
import ar.hombrosafio.missions.DailyMissionData.Mission;
import ar.hombrosafio.missions.DailyMissionData.ObservedProgress;
import ar.hombrosafio.missions.DailyMissionData.Requirement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SlotDisplay.ItemSlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay.ItemStackSlotDisplay;

public final class HandbookNetwork {
   private static final Set<String> NAMESPACES = Set.of("hombrosafio", "hombroafio", "dedsafio4remake");
   private static final Map<UUID, HandbookNetwork.Viewer> VIEWERS = new HashMap();
   private static RecipeManager cachedManager;
   private static List<String> cachedItems = List.of();
   private static List<RecipeInfo> cachedRecipes = List.of();

   private HandbookNetwork() {
   }

   public static void register() {
      HandbookWorlds.register();
      PayloadTypeRegistry.playS2C().register(HandbookPayload.TYPE, HandbookPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(HandbookRequestPayload.TYPE, HandbookRequestPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         HandbookRequestPayload.TYPE, (payload, context) -> context.server().execute(() -> send(context.player(), false, payload.catalog()))
      );
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> VIEWERS.remove(handler.player.getUUID()));
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         VIEWERS.clear();
         cachedManager = null;
         cachedItems = List.of();
         cachedRecipes = List.of();
      });
   }

   public static boolean open(ServerPlayer player) {
      return send(player, true, true);
   }

   private static boolean send(ServerPlayer player, boolean open, boolean wantCatalog) {
      if (AuthManager.getInstance().isAuthenticated(player.getUUID()) && ServerPlayNetworking.canSend(player, HandbookPayload.TYPE)) {
         MinecraftServer server = player.level().getServer();
         int tick = server.getTickCount();
         HandbookNetwork.Viewer viewer = (HandbookNetwork.Viewer)VIEWERS.computeIfAbsent(player.getUUID(), id -> new HandbookNetwork.Viewer());
         if (!open && tick - viewer.lastRequest < 4) {
            return false;
         }

         viewer.lastRequest = tick;
         RecipeManager manager = server.getRecipeManager();
         boolean catalog = viewer.manager != manager || wantCatalog && tick - viewer.lastCatalog >= 40;
         if (catalog) {
            if (cachedManager != manager) {
               buildCatalog(player, manager);
            }

            viewer.manager = manager;
            viewer.lastCatalog = tick;
         }

         HandbookWorlds.mark(player);
         DailyMissions.observeAll(player);
         DailyMissionData data = DailyMissionData.get(server);
         List<MissionView> missions = data.missions
            .values()
            .stream()
            .sorted(
               Comparator.comparing(Mission::active)
                  .reversed()
                  .thenComparing(Comparator.comparingInt(Mission::day).reversed())
                  .thenComparing(Mission::date, Comparator.reverseOrder())
            )
            .map(m -> mission(player, data, m.date(), m.active()))
            .toList();
         ServerPlayNetworking.send(
            player,
            new HandbookPayload(
               open,
               catalog,
               "",
               missions,
               catalog ? cachedItems : List.of(),
               catalog ? cachedRecipes : List.of(),
               HandbookWorlds.visited(player),
               ModeratorAccess.admin(player.createCommandSourceStack())
            )
         );
         return true;
      } else {
         return false;
      }
   }

   private static MissionView mission(ServerPlayer player, DailyMissionData data, String date, boolean current) {
      Mission mission = (Mission)data.missions.get(date);
      String key = DailyMissionData.key(date, player.getUUID().toString());
      Claim claim = (Claim)data.claims.get(key);
      if (claim != null && !claim.mission().equals(mission.id())) {
         claim = null;
      }

      ObservedProgress observed = (ObservedProgress)data.progress.get(key);
      if (observed != null && !observed.mission().equals(mission.id())) {
         observed = null;
      }

      boolean known = current || claim != null || observed != null;
      ArrayList<Goal> goals = new ArrayList();

      for (Requirement goal : mission.items()) {
         int count = claim != null
            ? goal.count()
            : (
               current
                  ? DailyMissions.progress(player, mission, goal)
                  : (observed == null ? 0 : (Integer)observed.items().getOrDefault(MissionGoals.key(goal), 0))
            );
         goals.add(new Goal(goal.kind(), goal.item(), goal.count(), Math.clamp(count, 0, goal.count())));
      }

      int phase = claim == null ? 0 : (claim.submitted() ? 3 : (claim.issued() ? 2 : 1));
      return new MissionView(date, mission.day(), mission.title(), mission.active(), phase, known, goals, mission.secondary(), mission.chips());
   }

   private static void buildCatalog(ServerPlayer player, RecipeManager manager) {
      LinkedHashSet<String> items = new LinkedHashSet();
      ContextMap context = SlotDisplayContext.fromLevel(player.level());
      ArrayList<RecipeInfo> recipes = new ArrayList();

      for (RecipeHolder<?> holder : manager.getRecipes().stream().sorted(Comparator.comparing(r -> r.id().location().toString())).toList()) {
         if (NAMESPACES.contains(holder.id().location().getNamespace()) && !LimboAccess.hiddenRecipe(holder.id().location())) {
            CompressorRecipe compression = holder.value() instanceof CompressorRecipe recipe ? recipe : null;

            for (RecipeDisplay display : compression == null
               ? holder.value().display()
               : List.of(
                  new FurnaceRecipeDisplay(
                     compression.input().display(),
                     new ItemSlotDisplay((Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "amber"))),
                     new ItemStackSlotDisplay(compression.result()),
                     new ItemSlotDisplay(Compressor.ITEM),
                     compression.durationTicks(),
                     0.0F
                  )
               )) {
               if (display.isEnabled(player.level().enabledFeatures())) {
                  List<ItemStack> results = display.result()
                     .resolveForStacks(context)
                     .stream()
                     .filter(
                        resultx -> !resultx.isEmpty() && resultx.isItemEnabled(player.level().enabledFeatures()) && !DisabledNetheriteArmor.isBlocked(resultx)
                     )
                     .toList();
                  if (!results.isEmpty()) {
                     recipes.add(
                        new RecipeInfo(
                           holder.id().location().toString(),
                           display,
                           compression == null ? 0 : compression.inputCount(),
                           compression == null ? 0 : compression.amberCost()
                        )
                     );

                     for (ItemStack result : results) {
                        items.add(BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                     }
                  }
               }
            }
         }
      }

      if (items.size() <= 4096 && recipes.size() <= 2048) {
         cachedItems = List.copyOf(items);
         cachedRecipes = List.copyOf(recipes);
         cachedManager = manager;
      } else {
         throw new IllegalStateException("Handbook catalog is too large");
      }
   }

   private static final class Viewer {
      int lastRequest = -100;
      int lastCatalog = -100;
      RecipeManager manager;
   }
}
