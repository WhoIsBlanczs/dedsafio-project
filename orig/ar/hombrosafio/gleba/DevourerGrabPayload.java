package ar.hombrosafio.gleba;

import ar.hombrosafio.space.Spaceflight;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record DevourerGrabPayload(UUID session, int presses, boolean active) implements CustomPacketPayload {
   public static final Type<DevourerGrabPayload> TYPE = new Type(Spaceflight.id("devourer_grab"));
   public static final StreamCodec<RegistryFriendlyByteBuf, DevourerGrabPayload> CODEC = StreamCodec.of((b, p) -> {
      b.writeUUID(p.session);
      b.writeVarInt(p.presses);
      b.writeBoolean(p.active);
   }, b -> new DevourerGrabPayload(b.readUUID(), b.readVarInt(), b.readBoolean()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
