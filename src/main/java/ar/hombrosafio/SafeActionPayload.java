package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record SafeActionPayload(int containerId, String action, int red, int green, int blue) implements CustomPacketPayload {
   public static final Type<SafeActionPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "safe_action"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SafeActionPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeVarInt(v.containerId);
      buf.writeUtf(v.action, 32);
      buf.writeVarInt(v.red);
      buf.writeVarInt(v.green);
      buf.writeVarInt(v.blue);
   }, buf -> new SafeActionPayload(buf.readVarInt(), buf.readUtf(32), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
