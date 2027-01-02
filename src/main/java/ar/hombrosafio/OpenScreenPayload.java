package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record OpenScreenPayload(boolean shop) implements CustomPacketPayload {
   public static final Type<OpenScreenPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "open_screen"));
   public static final StreamCodec<RegistryFriendlyByteBuf, OpenScreenPayload> CODEC = StreamCodec.of(
      (buf, value) -> buf.writeBoolean(value.shop), buf -> new OpenScreenPayload(buf.readBoolean())
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
