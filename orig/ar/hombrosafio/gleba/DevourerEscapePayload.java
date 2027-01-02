package ar.hombrosafio.gleba;

import ar.hombrosafio.space.Spaceflight;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record DevourerEscapePayload(UUID session, int sequence, boolean down) implements CustomPacketPayload {
   public static final Type<DevourerEscapePayload> TYPE = new Type(Spaceflight.id("devourer_escape"));
   public static final StreamCodec<RegistryFriendlyByteBuf, DevourerEscapePayload> CODEC = StreamCodec.of((b, p) -> {
      b.writeUUID(p.session);
      b.writeVarInt(p.sequence);
      b.writeBoolean(p.down);
   }, b -> new DevourerEscapePayload(b.readUUID(), b.readVarInt(), b.readBoolean()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
