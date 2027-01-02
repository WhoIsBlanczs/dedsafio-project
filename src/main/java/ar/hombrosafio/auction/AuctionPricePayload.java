package ar.hombrosafio.auction;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record AuctionPricePayload(int containerId, int red, int green, int blue) implements CustomPacketPayload {
   public static final Type<AuctionPricePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "auction_price"));
   public static final StreamCodec<RegistryFriendlyByteBuf, AuctionPricePayload> CODEC = StreamCodec.of((b, v) -> {
      b.writeVarInt(v.containerId());
      b.writeVarInt(v.red());
      b.writeVarInt(v.green());
      b.writeVarInt(v.blue());
   }, b -> new AuctionPricePayload(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
