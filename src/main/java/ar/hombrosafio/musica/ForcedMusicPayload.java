package ar.hombrosafio.musica;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record ForcedMusicPayload(String sound) implements CustomPacketPayload {
   public static final Type<ForcedMusicPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "forced_music"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ForcedMusicPayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, ForcedMusicPayload::sound, ForcedMusicPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
