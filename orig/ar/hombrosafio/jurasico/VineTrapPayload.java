package ar.hombrosafio.jurasico;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.world.phys.Vec3;

public record VineTrapPayload(UUID session, int letter, int presses, boolean active, Vec3 anchor, float yaw, float pitch) implements CustomPacketPayload {
   public static final Type<VineTrapPayload> TYPE = new Type(JurassicContent.id("vine_trap"));
   public static final StreamCodec<RegistryFriendlyByteBuf, VineTrapPayload> CODEC = StreamCodec.of(
      (buf, v) -> {
         buf.writeUUID(v.session);
         buf.writeVarInt(v.letter);
         buf.writeVarInt(v.presses);
         buf.writeBoolean(v.active);
         buf.writeDouble(v.anchor.x);
         buf.writeDouble(v.anchor.y);
         buf.writeDouble(v.anchor.z);
         buf.writeFloat(v.yaw);
         buf.writeFloat(v.pitch);
      },
      buf -> new VineTrapPayload(
         buf.readUUID(),
         buf.readVarInt(),
         buf.readVarInt(),
         buf.readBoolean(),
         new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
         buf.readFloat(),
         buf.readFloat()
      )
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
