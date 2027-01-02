package ar.hombrosafio.config;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class SeasonSync {
   private SeasonSync() {
   }

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(SeasonSync.FlagsPayload.TYPE, SeasonSync.FlagsPayload.CODEC);
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> send(handler.player));
      SeasonConfig.onAnyChange(SeasonSync::sendAll);
   }

   static SeasonSync.FlagsPayload payload() {
      LinkedHashMap<String, Boolean> map = new LinkedHashMap();

      for (Feature f : Feature.values()) {
         map.put(f.id, f.on());
      }

      LinkedHashMap<String, Double> values = new LinkedHashMap();

      for (Setting s : Settings.all()) {
         values.put(s.key, s.get());
      }

      return new SeasonSync.FlagsPayload(map, values);
   }

   static void send(ServerPlayer player) {
      if (ServerPlayNetworking.canSend(player, SeasonSync.FlagsPayload.TYPE)) {
         ServerPlayNetworking.send(player, payload());
      }
   }

   static void sendAll(MinecraftServer server) {
      SeasonSync.FlagsPayload payload = payload();

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (ServerPlayNetworking.canSend(p, SeasonSync.FlagsPayload.TYPE)) {
            ServerPlayNetworking.send(p, payload);
         }
      }
   }

   public record FlagsPayload(Map<String, Boolean> features, Map<String, Double> settings) implements CustomPacketPayload {
      public static final Type<SeasonSync.FlagsPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "season_flags"));
      public static final StreamCodec<RegistryFriendlyByteBuf, SeasonSync.FlagsPayload> CODEC = StreamCodec.of((b, v) -> {
         b.writeVarInt(v.features().size());
         v.features().forEach((k, on) -> {
            b.writeUtf(k, 64);
            b.writeBoolean(on);
         });
         b.writeVarInt(v.settings().size());
         v.settings().forEach((k, value) -> {
            b.writeUtf(k, 64);
            b.writeDouble(value);
         });
      }, b -> {
         int n = b.readVarInt();
         if (n >= 0 && n <= 512) {
            LinkedHashMap<String, Boolean> map = new LinkedHashMap();

            for (int i = 0; i < n; i++) {
               map.put(b.readUtf(64), b.readBoolean());
            }

            n = b.readVarInt();
            if (n >= 0 && n <= 1024) {
               LinkedHashMap<String, Double> values = new LinkedHashMap();

               for (int i = 0; i < n; i++) {
                  values.put(b.readUtf(64), b.readDouble());
               }

               return new SeasonSync.FlagsPayload(map, values);
            } else {
               throw new IllegalArgumentException("Invalid size");
            }
         } else {
            throw new IllegalArgumentException("Invalid size");
         }
      });

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
