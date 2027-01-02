package ar.hombrosafio.jurasico;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.world.phys.Vec3;

public record QueenPullPayload(UUID session, int presses, boolean active, Vec3 center, int required) implements CustomPacketPayload {
   public static final Type<QueenPullPayload> TYPE = new Type(JurassicContent.id("queen_pull_v2"));
   public static final StreamCodec<RegistryFriendlyByteBuf, QueenPullPayload> CODEC = StreamCodec.of(
      (b, p) -> {
         b.writeUUID(p.session);
         b.writeVarInt(p.presses);
         b.writeBoolean(p.active);
         b.writeDouble(p.center.x);
         b.writeDouble(p.center.y);
         b.writeDouble(p.center.z);
         b.writeVarInt(p.required);
      },
      b -> new QueenPullPayload(
         b.readUUID(), b.readVarInt(), b.readBoolean(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), Math.clamp(b.readVarInt(), 1, 200)
      )
   );

   public QueenPullPayload(UUID session, int presses, boolean active) {
      this(session, presses, active, Vec3.ZERO, 30);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
