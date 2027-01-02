package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record RoulettePreviewPayload(int color) implements CustomPacketPayload {
   public static final Type<RoulettePreviewPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_preview"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RoulettePreviewPayload> CODEC = StreamCodec.of(
      (buf, v) -> buf.writeVarInt(v.color), buf -> new RoulettePreviewPayload(buf.readVarInt())
   );

   public RoulettePreviewPayload(int color) {
      if (color >= 0 && color < RouletteColor.values().length) {
         this.color = color;
      } else {
         throw new IllegalArgumentException("Invalid roulette preview payload");
      }
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
