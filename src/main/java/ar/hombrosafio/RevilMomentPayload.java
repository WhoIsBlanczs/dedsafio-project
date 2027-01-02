package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record RevilMomentPayload(boolean active) implements CustomPacketPayload {
   public static final Type<RevilMomentPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "revil_moment"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RevilMomentPayload> CODEC = StreamCodec.of(
      (buf, v) -> buf.writeBoolean(v.active), buf -> new RevilMomentPayload(buf.readBoolean())
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
