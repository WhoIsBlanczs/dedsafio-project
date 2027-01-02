package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record SafeViewPayload(int containerId, long red, long green, long blue, boolean writable) implements CustomPacketPayload {
   public static final Type<SafeViewPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "safe_view"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SafeViewPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeVarInt(v.containerId);
      buf.writeVarLong(v.red);
      buf.writeVarLong(v.green);
      buf.writeVarLong(v.blue);
      buf.writeBoolean(v.writable);
   }, buf -> new SafeViewPayload(buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readBoolean()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
