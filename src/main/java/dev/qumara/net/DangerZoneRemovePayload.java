package dev.qumara.net;

import dev.qumara.QumaraMod;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record DangerZoneRemovePayload(int id) implements CustomPacketPayload {
   public static final Type<DangerZoneRemovePayload> ID = new Type(QumaraMod.id("danger_zone_remove"));
   public static final StreamCodec<RegistryFriendlyByteBuf, DangerZoneRemovePayload> CODEC = new StreamCodec<RegistryFriendlyByteBuf, DangerZoneRemovePayload>() {
      public DangerZoneRemovePayload decode(RegistryFriendlyByteBuf buf) {
         return new DangerZoneRemovePayload(buf.readInt());
      }

      public void encode(RegistryFriendlyByteBuf buf, DangerZoneRemovePayload p) {
         buf.writeInt(p.id);
      }
   };

   public Type<? extends CustomPacketPayload> type() {
      return ID;
   }
}
