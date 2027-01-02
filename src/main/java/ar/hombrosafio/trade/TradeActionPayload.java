package ar.hombrosafio.trade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record TradeActionPayload(int containerId, String action, long red, long green, long blue) implements CustomPacketPayload {
   public static final Type<TradeActionPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "trade_action"));
   public static final StreamCodec<RegistryFriendlyByteBuf, TradeActionPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeVarInt(v.containerId);
      buf.writeUtf(v.action, 32);
      buf.writeVarLong(v.red);
      buf.writeVarLong(v.green);
      buf.writeVarLong(v.blue);
   }, buf -> new TradeActionPayload(buf.readVarInt(), buf.readUtf(32), buf.readVarLong(), buf.readVarLong(), buf.readVarLong()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
