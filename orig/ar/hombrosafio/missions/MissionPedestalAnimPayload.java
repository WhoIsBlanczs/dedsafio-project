package ar.hombrosafio.missions;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record MissionPedestalAnimPayload(BlockPos pos, Identifier dimension, int durationTicks) implements CustomPacketPayload {
   public static final Type<MissionPedestalAnimPayload> TYPE = new Type(Identifier.fromNamespaceAndPath("hombrosafio", "mission_pedestal_anim"));
   public static final StreamCodec<RegistryFriendlyByteBuf, MissionPedestalAnimPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeBlockPos(v.pos);
      buf.writeIdentifier(v.dimension);
      buf.writeVarInt(v.durationTicks);
   }, buf -> new MissionPedestalAnimPayload(buf.readBlockPos(), buf.readIdentifier(), buf.readVarInt()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
