package ar.hombrosafio.gulag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record GulagPayload(
   boolean visible,
   String phase,
   String arena,
   int seconds,
   int round,
   int remaining,
   String role,
   int rank,
   int points,
   List<GulagPayload.Row> top,
   List<UUID> hiddenNames
) implements CustomPacketPayload {
   public static final GulagPayload NONE = new GulagPayload(false, "", "", 0, 0, 0, "", 0, 0, List.of(), List.of());
   public static final Type<GulagPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "gulag"));
   public static final StreamCodec<RegistryFriendlyByteBuf, GulagPayload> CODEC = StreamCodec.of((b, v) -> {
      b.writeBoolean(v.visible);
      b.writeUtf(v.phase, 40);
      b.writeUtf(v.arena, 64);
      b.writeVarInt(v.seconds);
      b.writeVarInt(v.round);
      b.writeVarInt(v.remaining);
      b.writeUtf(v.role, 40);
      b.writeVarInt(v.rank);
      b.writeVarInt(v.points);
      b.writeVarInt(v.top.size());

      for (GulagPayload.Row r : v.top) {
         b.writeUUID(r.id);
         b.writeUtf(r.name, 32);
         b.writeVarInt(r.points);
         b.writeBoolean(r.online);
         b.writeBoolean(r.winner);
      }

      b.writeVarInt(v.hiddenNames.size());
      v.hiddenNames.forEach(b::writeUUID);
   }, b -> {
      boolean visible = b.readBoolean();
      String phase = b.readUtf(40);
      String arena = b.readUtf(64);
      int seconds = b.readVarInt();
      int round = b.readVarInt();
      int remaining = b.readVarInt();
      String role = b.readUtf(40);
      int rank = b.readVarInt();
      int points = b.readVarInt();
      int n = b.readVarInt();
      if (n >= 0 && n <= 15) {
         ArrayList<GulagPayload.Row> rows = new ArrayList();

         for (int i = 0; i < n; i++) {
            rows.add(new GulagPayload.Row(b.readUUID(), b.readUtf(32), b.readVarInt(), b.readBoolean(), b.readBoolean()));
         }

         n = b.readVarInt();
         if (n >= 0 && n <= 1000) {
            ArrayList<UUID> hidden = new ArrayList();

            for (int i = 0; i < n; i++) {
               hidden.add(b.readUUID());
            }

            return new GulagPayload(visible, phase, arena, seconds, round, remaining, role, rank, points, List.copyOf(rows), List.copyOf(hidden));
         } else {
            throw new IllegalArgumentException("Invalid gulag participant size");
         }
      } else {
         throw new IllegalArgumentException("Invalid gulag ranking size");
      }
   });

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public record Row(UUID id, String name, int points, boolean online, boolean winner) {
   }
}
