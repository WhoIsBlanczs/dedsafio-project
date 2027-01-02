package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.Input;
import ar.hombrosafio.auth.AuthManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class VineTrapManager {
   private static final Map<UUID, VineTrapManager.Trap> TRAPS = new ConcurrentHashMap();

   public static void register() {
      PayloadTypeRegistry.playS2C().register(VineTrapPayload.TYPE, VineTrapPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(VineKeyPayload.TYPE, VineKeyPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(VineKeyPayload.TYPE, (payload, context) -> context.server().execute(() -> {
         if (AuthManager.getInstance().isAuthenticated(context.player())) {
            press(context.player(), payload);
         }
      }));
      ServerTickEvents.END_SERVER_TICK.register(VineTrapManager::tick);
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> TRAPS.remove(handler.player.getUUID()));
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> TRAPS.clear());
   }

   public static boolean isTrapped(ServerPlayer player) {
      return TRAPS.containsKey(player.getUUID());
   }

   public static VineTrapPayload view(ServerPlayer player) {
      VineTrapManager.Trap trap = (VineTrapManager.Trap)TRAPS.get(player.getUUID());
      return trap == null ? null : payload(trap, true);
   }

   public static void trap(ServerPlayer player) {
      trap(player, null);
   }

   public static void trap(ServerPlayer player, UUID owner) {
      if (player.isAlive() && !player.isCreative() && !player.isSpectator() && AuthManager.getInstance().isAuthenticated(player)) {
         VineTrapManager.Trap existing = (VineTrapManager.Trap)TRAPS.get(player.getUUID());
         if (existing != null) {
            send(existing, true);
         } else {
            player.closeContainer();
            player.stopUsingItem();
            player.stopRiding();
            P.setLastClientInput(player, Input.EMPTY);
            VineChallenge challenge = new VineChallenge(65 + player.getRandom().nextInt(26));
            VineTrapManager.Trap trap = new VineTrapManager.Trap(
               player, (net.minecraft.server.level.ServerLevel)player.level(), player.position(), player.getYRot(), player.getXRot(), challenge, owner
            );
            TRAPS.put(player.getUUID(), trap);
            P.setLastClientInput(player, Input.EMPTY);
            send(trap, true);
         }
      }
   }

   public static void press(ServerPlayer player, VineKeyPayload payload) {
      VineTrapManager.Trap trap = (VineTrapManager.Trap)TRAPS.get(player.getUUID());
      if (trap != null) {
         if (!valid(trap)) {
            release(player);
         } else if (trap.challenge.press(payload.session(), payload.letter(), payload.sequence(), player.level().getGameTime())) {
            if (trap.challenge.complete()) {
               release(player);
            } else {
               send(trap, true);
            }
         }
      }
   }

   public static void release(ServerPlayer player) {
      VineTrapManager.Trap trap = (VineTrapManager.Trap)TRAPS.remove(player.getUUID());
      if (trap != null) {
         P.setLastClientInput(player, Input.EMPTY);
         if (ServerPlayNetworking.canSend(player, VineTrapPayload.TYPE)) {
            send(trap, false);
         }
      }
   }

   private static boolean valid(VineTrapManager.Trap trap) {
      return trap.player.isAlive() && !trap.player.isRemoved() && !trap.player.isSpectator() && !trap.player.isCreative() && trap.player.level() == trap.level;
   }

   private static void tick(MinecraftServer server) {
      for (VineTrapManager.Trap trap : TRAPS.values()) {
         ServerPlayer player = trap.player;
         if (server.getPlayerList().getPlayer(player.getUUID()) != player) {
            TRAPS.remove(player.getUUID(), trap);
         } else if (!valid(trap)) {
            release(player);
         } else {
            RestrainedPhysics.step(player, QueenAttacks.pullVector(player));
            if (server.getTickCount() % 20 == 0) {
               send(trap, true);
            }
         }
      }
   }

   public static void releaseOwner(UUID owner) {
      for (VineTrapManager.Trap trap : List.copyOf(TRAPS.values())) {
         if (owner.equals(trap.owner)) {
            release(trap.player);
         }
      }
   }

   private static void send(VineTrapManager.Trap trap, boolean active) {
      if (ServerPlayNetworking.canSend(trap.player, VineTrapPayload.TYPE)) {
         ServerPlayNetworking.send(trap.player, payload(trap, active));
      }
   }

   private static VineTrapPayload payload(VineTrapManager.Trap trap, boolean active) {
      return new VineTrapPayload(trap.challenge.id(), trap.challenge.letter(), trap.challenge.presses(), active, trap.anchor, trap.yaw, trap.pitch);
   }

   private record Trap(ServerPlayer player, ServerLevel level, Vec3 anchor, float yaw, float pitch, VineChallenge challenge, UUID owner) {
   }
}
