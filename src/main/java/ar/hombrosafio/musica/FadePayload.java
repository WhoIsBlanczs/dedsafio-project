package ar.hombrosafio.musica;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record FadePayload(boolean active, int durationTicks, int elapsedTicks) implements CustomPacketPayload {
   public static final Type<FadePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "fade_out"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FadePayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL,
      FadePayload::active,
      ByteBufCodecs.VAR_INT,
      FadePayload::durationTicks,
      ByteBufCodecs.VAR_INT,
      FadePayload::elapsedTicks,
      FadePayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
