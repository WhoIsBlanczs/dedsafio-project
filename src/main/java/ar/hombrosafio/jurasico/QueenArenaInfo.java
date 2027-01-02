package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record QueenArenaInfo(BlockPos center, boolean ready, ResourceLocation dimension, boolean protectedArea) implements CustomPacketPayload {
   public static final Type<QueenArenaInfo> TYPE = new Type(JurassicContent.id("queen_arena_info_v2"));
   public static final StreamCodec<RegistryFriendlyByteBuf, QueenArenaInfo> CODEC = StreamCodec.of((b, v) -> {
      b.writeBlockPos(v.center);
      b.writeBoolean(v.ready);
      P.writeIdentifier(b, v.dimension);
      b.writeBoolean(v.protectedArea);
   }, b -> new QueenArenaInfo(b.readBlockPos(), b.readBoolean(), P.readIdentifier(b), b.readBoolean()));

   public QueenArenaInfo(BlockPos center, boolean ready) {
      this(center, ready, JurassicWorld.DIMENSION.location(), ready);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
