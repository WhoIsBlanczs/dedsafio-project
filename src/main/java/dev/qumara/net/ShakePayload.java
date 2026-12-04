package dev.qumara.net;

import dev.qumara.QumaraMod;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record ShakePayload(int durationTicks, float intensity, int lookAtEntityId, int lookTicks) implements CustomPacketPayload {
   public static final Type<ShakePayload> ID = new Type(QumaraMod.id("shake"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ShakePayload> CODEC = new StreamCodec<RegistryFriendlyByteBuf, ShakePayload>() {
      public ShakePayload decode(RegistryFriendlyByteBuf b) {
         return new ShakePayload(b.readVarInt(), b.readFloat(), b.readInt(), b.readVarInt());
      }

      public void encode(RegistryFriendlyByteBuf b, ShakePayload p) {
         b.writeVarInt(p.durationTicks).writeFloat(p.intensity).writeInt(p.lookAtEntityId).writeVarInt(p.lookTicks);
      }
   };

   public Type<? extends CustomPacketPayload> type() {
      return ID;
   }
}
