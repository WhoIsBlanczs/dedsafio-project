package ar.hombrosafio.limbo;

import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.Hombrosafio.PlayerState;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public record SoulStatus(boolean available) implements CustomPacketPayload {
   public static final Type<SoulStatus> TYPE = new Type(Limbo.id("personal_soul_status"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SoulStatus> CODEC = StreamCodec.of(
      (b, p) -> b.writeBoolean(p.available), b -> new SoulStatus(b.readBoolean())
   );
   private static final Map<UUID, Boolean> sent = new HashMap();

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static Component recoveryMessage(String name) {
      return Component.literal(name + " recuperó su alma.").withStyle(ChatFormatting.AQUA);
   }

   public static void announceRecovery(MinecraftServer server, String name) {
      server.getPlayerList().broadcastSystemMessage(recoveryMessage(name), false);
   }

   public static boolean available(ServerPlayer p) {
      PlayerState state = Hombrosafio.instance().getPlayerState(p);
      return state != null && !state.soulSpent;
   }

   public static void sync(ServerPlayer p) {
      if (ServerPlayNetworking.canSend(p, TYPE)) {
         boolean value = available(p);
         if (!Objects.equals(sent.get(p.getUUID()), value)) {
            ServerPlayNetworking.send(p, new SoulStatus(value));
            sent.put(p.getUUID(), value);
         }
      }
   }

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
      ServerPlayConnectionEvents.JOIN.register((Join)(h, s, server) -> {
         sent.remove(h.player.getUUID());
         sync(h.player);
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, s) -> sent.remove(h.player.getUUID()));
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> sent.clear());
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
         if (s.getTickCount() % 5 == 0) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
               sync(p);
            }
         }
      });
   }
}
