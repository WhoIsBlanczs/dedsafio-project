package ar.hombrosafio.gleba;

import ar.hombrosafio.space.Spaceflight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record FluidHallucinationPayload() implements CustomPacketPayload {
   public static final Type<FluidHallucinationPayload> TYPE = new Type(Spaceflight.id("fluid_hallucination"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FluidHallucinationPayload> CODEC = StreamCodec.unit(new FluidHallucinationPayload());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
