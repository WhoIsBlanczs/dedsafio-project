package dev.qumara.net;

import dev.qumara.QumaraMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

/** Nube de veneno morada: el cliente la dibuja como niebla espesa. */
public record NubePayload(double x, double y, double z, float r0, float rMax, int grow, int life) implements CustomPacketPayload {
   public static final Type<NubePayload> ID = new Type<>(QumaraMod.id("nube_veneno"));
   public static final StreamCodec<RegistryFriendlyByteBuf, NubePayload> CODEC = new StreamCodec<RegistryFriendlyByteBuf, NubePayload>() {
      public NubePayload decode(RegistryFriendlyByteBuf b) {
         return new NubePayload(b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readInt(), b.readInt());
      }

      public void encode(RegistryFriendlyByteBuf b, NubePayload p) {
         b.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z).writeFloat(p.r0).writeFloat(p.rMax).writeInt(p.grow).writeInt(p.life);
      }
   };

   public Type<? extends CustomPacketPayload> type() {
      return ID;
   }
}
