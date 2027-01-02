package ar.hombrosafio.coliseo;

import net.minecraft.server.level.ServerLevel;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class MapacheCutscene {
   public static final int TICKS = 110;
   public static final double RANGE = 160.0;
   private static final Set<UUID> watching = new HashSet();
   private static int endTick = -1;

   private MapacheCutscene() {
   }

   public static void register() {
      PayloadTypeRegistry.playS2C().register(MapacheCutscene.Payload.TYPE, MapacheCutscene.Payload.CODEC);
      ServerLivingEntityEvents.ALLOW_DAMAGE.register((AllowDamage)(entity, source, amount) -> !(entity instanceof ServerPlayer p && watching(p)));
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)s -> {
         watching.clear();
         endTick = -1;
      });
   }

   public static boolean watching(ServerPlayer player) {
      if (endTick < 0) {
         return false;
      } else if (player.level().getServer().getTickCount() > endTick) {
         watching.clear();
         endTick = -1;
         return false;
      } else {
         return watching.contains(player.getUUID());
      }
   }

   public static void start(ServerPlayer boss) {
      MinecraftServer server = boss.level().getServer();
      watching.clear();
      MapacheCutscene.Payload payload = new MapacheCutscene.Payload(boss.getId(), 110, boss.getYRot());

      for (ServerPlayer p : ((ServerLevel)boss.level()).players()) {
         if ((p == boss || !(p.distanceTo(boss) > 160.0)) && ServerPlayNetworking.canSend(p, MapacheCutscene.Payload.TYPE)) {
            ServerPlayNetworking.send(p, payload);
            watching.add(p.getUUID());
         }
      }

      endTick = server.getTickCount() + 110 + 5;
   }

   public static void stop(MinecraftServer server) {
      if (endTick >= 0) {
         for (UUID id : watching) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && ServerPlayNetworking.canSend(p, MapacheCutscene.Payload.TYPE)) {
               ServerPlayNetworking.send(p, new MapacheCutscene.Payload(0, 0, 0.0F));
            }
         }

         watching.clear();
         endTick = -1;
      }
   }

   public record Payload(int entity, int ticks, float yaw) implements CustomPacketPayload {
      public static final Type<MapacheCutscene.Payload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "mapache_cutscene"));
      public static final StreamCodec<RegistryFriendlyByteBuf, MapacheCutscene.Payload> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         MapacheCutscene.Payload::entity,
         ByteBufCodecs.VAR_INT,
         MapacheCutscene.Payload::ticks,
         ByteBufCodecs.FLOAT,
         MapacheCutscene.Payload::yaw,
         MapacheCutscene.Payload::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
