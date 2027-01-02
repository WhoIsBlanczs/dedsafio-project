package ar.hombrosafio.space;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record ShipControlPayload(int entityId, boolean held, int thrust, boolean boost, float yaw, float pitch) implements CustomPacketPayload {
   public static final Type<ShipControlPayload> TYPE = new Type(Spaceflight.id("ship_control"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ShipControlPayload> CODEC = StreamCodec.of((b, v) -> {
      b.writeVarInt(v.entityId);
      b.writeBoolean(v.held);
      b.writeByte(v.thrust);
      b.writeBoolean(v.boost);
      b.writeFloat(v.yaw);
      b.writeFloat(v.pitch);
   }, b -> new ShipControlPayload(b.readVarInt(), b.readBoolean(), Math.clamp(b.readByte(), -1, 1), b.readBoolean(), b.readFloat(), b.readFloat()));

   public ShipControlPayload(int entityId, boolean held) {
      this(entityId, held, 0, false, 0.0F, 0.0F);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
