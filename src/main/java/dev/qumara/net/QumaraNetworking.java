package dev.qumara.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class QumaraNetworking {
   public static void registerPayloads() {
      PayloadTypeRegistry.clientboundPlay().register(DangerZonePayload.ID, DangerZonePayload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(DangerZoneRemovePayload.ID, DangerZoneRemovePayload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(ShakePayload.ID, ShakePayload.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(NubePayload.ID, NubePayload.CODEC);
   }

   public static void shake(ServerLevel world, Vec3 center, double radius, int ticks, float intensity, int lookAtId, int lookTicks) {
      ShakePayload p = new ShakePayload(ticks, intensity, lookAtId, lookTicks);

      for (ServerPlayer pl : PlayerLookup.around(world, center, radius)) {
         ServerPlayNetworking.send(pl, p);
      }
   }

   private QumaraNetworking() {
   }
}
