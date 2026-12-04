package dev.qumara.net;

import dev.qumara.QumaraMod;
import dev.qumara.combat.DangerShape;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record DangerZonePayload(int id, DangerShape shape, double y, int ageTicks, int duration, int linger, int style) implements CustomPacketPayload {
   public static final Type<DangerZonePayload> ID = new Type(QumaraMod.id("danger_zone"));
   public static final StreamCodec<RegistryFriendlyByteBuf, DangerZonePayload> CODEC = new StreamCodec<RegistryFriendlyByteBuf, DangerZonePayload>() {
      public DangerZonePayload decode(RegistryFriendlyByteBuf buf) {
         int id = buf.readVarInt();
         double y = buf.readDouble();
         int age = buf.readVarInt();
         int dur = buf.readVarInt();
         int linger = buf.readVarInt();
         int style = buf.readVarInt();
         return new DangerZonePayload(id, DangerShape.read(buf), y, age, dur, linger, style);
      }

      public void encode(RegistryFriendlyByteBuf buf, DangerZonePayload p) {
         buf.writeVarInt(p.id).writeDouble(p.y).writeVarInt(p.ageTicks).writeVarInt(p.duration).writeVarInt(p.linger).writeVarInt(p.style);
         p.shape.write(buf);
      }
   };

   public Type<? extends CustomPacketPayload> type() {
      return ID;
   }
}
