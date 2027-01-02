package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.space.Spaceflight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record NonatoCuePayload(String text, int color, float shake, float flash) implements CustomPacketPayload {
   public static final Type<NonatoCuePayload> TYPE = new Type(Spaceflight.id("nonato_cue"));
   public static final StreamCodec<RegistryFriendlyByteBuf, NonatoCuePayload> CODEC = StreamCodec.of((b, p) -> {
      b.writeUtf(p.text, 96);
      b.writeInt(p.color);
      b.writeFloat(p.shake);
      b.writeFloat(p.flash);
   }, b -> new NonatoCuePayload(b.readUtf(96), b.readInt(), b.readFloat(), b.readFloat()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
