package com.alvaro842.remake.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record RiftStylePayload(boolean orange) implements CustomPacketPayload {
   public static final Type<RiftStylePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "sky_style"));
   public static final StreamCodec<ByteBuf, RiftStylePayload> CODEC = ByteBufCodecs.BOOL.map(RiftStylePayload::new, RiftStylePayload::orange);

   public Type<RiftStylePayload> type() {
      return TYPE;
   }
}
