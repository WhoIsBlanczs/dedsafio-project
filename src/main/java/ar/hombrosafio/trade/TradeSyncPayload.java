package ar.hombrosafio.trade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record TradeSyncPayload(
   int containerId,
   long myRed,
   long myGreen,
   long myBlue,
   boolean myConfirmed,
   long otherRed,
   long otherGreen,
   long otherBlue,
   boolean otherConfirmed,
   String otherName,
   long cajeroRed,
   long cajeroGreen,
   long cajeroBlue
) implements CustomPacketPayload {
   public static final Type<TradeSyncPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "trade_sync"));
   public static final StreamCodec<RegistryFriendlyByteBuf, TradeSyncPayload> CODEC = StreamCodec.of(
      (buf, v) -> {
         buf.writeVarInt(v.containerId);
         buf.writeVarLong(v.myRed);
         buf.writeVarLong(v.myGreen);
         buf.writeVarLong(v.myBlue);
         buf.writeBoolean(v.myConfirmed);
         buf.writeVarLong(v.otherRed);
         buf.writeVarLong(v.otherGreen);
         buf.writeVarLong(v.otherBlue);
         buf.writeBoolean(v.otherConfirmed);
         buf.writeUtf(v.otherName, 64);
         buf.writeVarLong(v.cajeroRed);
         buf.writeVarLong(v.cajeroGreen);
         buf.writeVarLong(v.cajeroBlue);
      },
      buf -> new TradeSyncPayload(
         buf.readVarInt(),
         buf.readVarLong(),
         buf.readVarLong(),
         buf.readVarLong(),
         buf.readBoolean(),
         buf.readVarLong(),
         buf.readVarLong(),
         buf.readVarLong(),
         buf.readBoolean(),
         buf.readUtf(64),
         buf.readVarLong(),
         buf.readVarLong(),
         buf.readVarLong()
      )
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
