package ar.hombrosafio.handbook;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record HandbookRequestPayload(boolean catalog) implements CustomPacketPayload {
   public static final Type<HandbookRequestPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "handbook_request_v2"));
   public static final StreamCodec<RegistryFriendlyByteBuf, HandbookRequestPayload> CODEC = StreamCodec.of(
      (buf, v) -> buf.writeBoolean(v.catalog), buf -> new HandbookRequestPayload(buf.readBoolean())
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
