package ar.hombrosafio.jurasico;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record QueenEscapePayload(UUID session, int sequence, boolean down) implements CustomPacketPayload {
   public static final Type<QueenEscapePayload> TYPE = new Type(JurassicContent.id("queen_escape"));
   public static final StreamCodec<RegistryFriendlyByteBuf, QueenEscapePayload> CODEC = StreamCodec.of((b, p) -> {
      b.writeUUID(p.session);
      b.writeVarInt(p.sequence);
      b.writeBoolean(p.down);
   }, b -> new QueenEscapePayload(b.readUUID(), b.readVarInt(), b.readBoolean()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
