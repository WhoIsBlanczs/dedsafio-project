package com.alvaro842.remake.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record RiftSyncPayload(long startTick, long stopTick, int seed) implements CustomPacketPayload {
   public static final RiftSyncPayload NONE = new RiftSyncPayload(-1L, -1L, 0);
   public static final Type<RiftSyncPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("dedsafio4remake", "sync"));
   public static final StreamCodec<ByteBuf, RiftSyncPayload> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_LONG,
      RiftSyncPayload::startTick,
      ByteBufCodecs.VAR_LONG,
      RiftSyncPayload::stopTick,
      ByteBufCodecs.INT,
      RiftSyncPayload::seed,
      RiftSyncPayload::new
   );

   public RiftSyncPayload {
      if (!isValid(startTick, stopTick)) {
         throw new IllegalArgumentException("Estado de sincronización inválido");
      }
   }

   private static boolean isValid(long startTick, long stopTick) {
      return startTick >= -1L && stopTick >= -1L ? stopTick == -1L || startTick >= 0L && stopTick >= startTick : false;
   }

   public Type<RiftSyncPayload> type() {
      return TYPE;
   }
}
