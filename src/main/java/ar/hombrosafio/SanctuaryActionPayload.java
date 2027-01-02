package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record SanctuaryActionPayload(String action, String data) implements CustomPacketPayload {
   public static final Type<SanctuaryActionPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "sanctuary_action"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SanctuaryActionPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeUtf(v.action);
      buf.writeUtf(v.data != null ? v.data : "");
   }, buf -> new SanctuaryActionPayload(buf.readUtf(), buf.readUtf()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
