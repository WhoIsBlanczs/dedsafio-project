package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record AcidRainPayload(boolean active) implements CustomPacketPayload {
   public static final Type<AcidRainPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "acid_rain"));
   public static final StreamCodec<RegistryFriendlyByteBuf, AcidRainPayload> CODEC = StreamCodec.of(
      (b, v) -> b.writeBoolean(v.active), b -> new AcidRainPayload(b.readBoolean())
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
