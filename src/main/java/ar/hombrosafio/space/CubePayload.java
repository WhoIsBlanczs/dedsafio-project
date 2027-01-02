package ar.hombrosafio.space;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record CubePayload(int state, long center, int minutes) implements CustomPacketPayload {
   public static final Type<CubePayload> TYPE = new Type(Spaceflight.id("cube"));
   public static final StreamCodec<RegistryFriendlyByteBuf, CubePayload> CODEC = StreamCodec.of((b, v) -> {
      b.writeVarInt(v.state);
      b.writeLong(v.center);
      b.writeVarInt(v.minutes);
   }, b -> new CubePayload(b.readVarInt(), b.readLong(), b.readVarInt()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
