package ar.hombrosafio;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record ActiveChangesPayload(List<ActiveChangesPayload.Entry> changes, long serverNow) implements CustomPacketPayload {
   public static final Type<ActiveChangesPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "active_changes_v2"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ActiveChangesPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeVarInt(v.changes.size());

      for (ActiveChangesPayload.Entry e : v.changes) {
         buf.writeUtf(e.id, 64);
         buf.writeLong(e.since);
      }

      buf.writeLong(v.serverNow);
   }, buf -> {
      int count = buf.readVarInt();
      if (count >= 0 && count <= 256) {
         ArrayList<ActiveChangesPayload.Entry> changes = new ArrayList();

         for (int i = 0; i < count; i++) {
            changes.add(new ActiveChangesPayload.Entry(buf.readUtf(64), buf.readLong()));
         }

         return new ActiveChangesPayload(changes, buf.readLong());
      } else {
         throw new IllegalArgumentException("Invalid active changes length");
      }
   });

   public ActiveChangesPayload {
      changes = List.copyOf(changes);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public record Entry(String id, long since) {
   }
}
