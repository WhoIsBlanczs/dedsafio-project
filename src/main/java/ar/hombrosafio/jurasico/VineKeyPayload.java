package ar.hombrosafio.jurasico;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record VineKeyPayload(UUID session, int letter, int sequence) implements CustomPacketPayload {
   public static final Type<VineKeyPayload> TYPE = new Type(JurassicContent.id("vine_key"));
   public static final StreamCodec<RegistryFriendlyByteBuf, VineKeyPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeUUID(v.session);
      buf.writeVarInt(v.letter);
      buf.writeVarInt(v.sequence);
   }, buf -> new VineKeyPayload(buf.readUUID(), buf.readVarInt(), buf.readVarInt()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
