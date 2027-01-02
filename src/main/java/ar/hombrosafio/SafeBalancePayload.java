package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record SafeBalancePayload(long red, long green, long blue) implements CustomPacketPayload {
   public static final Type<SafeBalancePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "safe_balance"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SafeBalancePayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeVarLong(v.red);
      buf.writeVarLong(v.green);
      buf.writeVarLong(v.blue);
   }, buf -> new SafeBalancePayload(buf.readVarLong(), buf.readVarLong(), buf.readVarLong()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
