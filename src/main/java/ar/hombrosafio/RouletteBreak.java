package ar.hombrosafio;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class RouletteBreak {
   public static final int OVERDRIVE = 60;
   public static final int BREAK = 150;
   public static final int END = 185;
   private static long sequence;
   private static long startedNanos;
   private static int elapsed = -1;
   private static int lastSent;

   private RouletteBreak() {
   }

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(RouletteBreak.Payload.TYPE, RouletteBreak.Payload.CODEC);
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         if (active()) {
            send(handler.player);
         }
      });
      ServerTickEvents.END_SERVER_TICK.register(RouletteBreak::tick);
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> elapsed = -1);
   }

   public static boolean active() {
      return elapsed >= 0;
   }

   public static void start(MinecraftServer server) {
      sequence++;
      startedNanos = System.nanoTime();
      elapsed = 0;
      lastSent = 0;
      server.getPlayerList().getPlayers().forEach(RouletteBreak::send);
   }

   public static void cancel(MinecraftServer server) {
      elapsed = -1;
      server.getPlayerList().getPlayers().forEach(RouletteBreak::send);
   }

   private static void tick(MinecraftServer server) {
      if (active()) {
         elapsed = (int)Math.max(elapsed, (System.nanoTime() - startedNanos) / 50000000L);
         if (elapsed >= 185) {
            elapsed = -1;
            server.getPlayerList().getPlayers().forEach(RouletteBreak::send);
         } else {
            if (elapsed - lastSent >= 10) {
               lastSent = elapsed;
               server.getPlayerList().getPlayers().forEach(RouletteBreak::send);
            }
         }
      }
   }

   private static void send(ServerPlayer player) {
      if (ServerPlayNetworking.canSend(player, RouletteBreak.Payload.TYPE)) {
         ServerPlayNetworking.send(player, new RouletteBreak.Payload(sequence, elapsed));
      }
   }

   public record Payload(long sequence, int elapsed) implements CustomPacketPayload {
      public static final Type<RouletteBreak.Payload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_break"));
      public static final StreamCodec<RegistryFriendlyByteBuf, RouletteBreak.Payload> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_LONG, RouletteBreak.Payload::sequence, ByteBufCodecs.VAR_INT, RouletteBreak.Payload::elapsed, RouletteBreak.Payload::new
      );

      public boolean active() {
         return this.elapsed >= 0 && this.elapsed < 185;
      }

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
