package ar.hombrosafio;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record DeathVoteRosterPayload(int round, List<DeathVoteRosterPayload.Entry> entries) implements CustomPacketPayload {
   public static final Type<DeathVoteRosterPayload> TYPE = new Type(RedDisasters.id("death_vote_roster"));
   public static final StreamCodec<RegistryFriendlyByteBuf, DeathVoteRosterPayload> CODEC = StreamCodec.of((b, v) -> {
      b.writeInt(v.round);
      b.writeVarInt(v.entries.size());

      for (DeathVoteRosterPayload.Entry e : v.entries) {
         b.writeUUID(e.id);
         b.writeUtf(e.name, 32);
         b.writeBoolean(e.eligible);
      }
   }, b -> {
      int round = b.readInt();
      int size = b.readVarInt();
      if (size >= 0 && size <= 1024) {
         ArrayList<DeathVoteRosterPayload.Entry> list = new ArrayList();

         for (int i = 0; i < size; i++) {
            list.add(new DeathVoteRosterPayload.Entry(b.readUUID(), b.readUtf(32), b.readBoolean()));
         }

         return new DeathVoteRosterPayload(round, List.copyOf(list));
      } else {
         throw new IllegalArgumentException("Invalid vote roster");
      }
   });

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public record Entry(UUID id, String name, boolean eligible) {
   }
}
