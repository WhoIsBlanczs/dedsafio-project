package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record RoulettePayload(long sequence, int elapsed, int color, String message) implements CustomPacketPayload {
   public static final RoulettePayload NONE = new RoulettePayload(0L, -1, 0, "");
   public static final Type<RoulettePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RoulettePayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeVarLong(v.sequence);
      buf.writeVarInt(v.elapsed);
      buf.writeVarInt(v.color);
      buf.writeUtf(v.message, 256);
   }, buf -> new RoulettePayload(buf.readVarLong(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(256)));

   public RoulettePayload(long sequence, int elapsed, int color, String message) {
      if (elapsed >= -1 && elapsed <= 278 && color >= 0 && color < RouletteColor.values().length && message.length() <= 256) {
         this.sequence = sequence;
         this.elapsed = elapsed;
         this.color = color;
         this.message = message;
      } else {
         throw new IllegalArgumentException("Invalid roulette payload");
      }
   }

   public boolean active() {
      return this.elapsed >= 0 && this.elapsed < 278;
   }

   public RouletteColor chosen() {
      return RouletteColor.values()[this.color];
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
