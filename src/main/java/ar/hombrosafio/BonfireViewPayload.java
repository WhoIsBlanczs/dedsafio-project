package ar.hombrosafio;

import ar.hombrosafio.ViewSnapshot.Fallen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record BonfireViewPayload(
   boolean soulAvailable, boolean canRevive, boolean busy, int spoons, int forks, List<Fallen> fallen, String message, boolean started
) implements CustomPacketPayload {
   public static final Type<BonfireViewPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "bonfire_view"));
   public static final StreamCodec<RegistryFriendlyByteBuf, BonfireViewPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeBoolean(v.soulAvailable);
      buf.writeBoolean(v.canRevive);
      buf.writeBoolean(v.busy);
      buf.writeVarInt(v.spoons);
      buf.writeVarInt(v.forks);
      buf.writeVarInt(v.fallen.size());

      for (Fallen p : v.fallen) {
         buf.writeUtf(p.id(), 36);
         buf.writeUtf(p.name(), 16);
      }

      buf.writeUtf(v.message, 512);
      buf.writeBoolean(v.started);
   }, buf -> {
      boolean soul = buf.readBoolean();
      boolean can = buf.readBoolean();
      boolean busy = buf.readBoolean();
      int spoons = buf.readVarInt();
      int forks = buf.readVarInt();
      int size = buf.readVarInt();
      if (size >= 0 && size <= 100) {
         ArrayList<Fallen> fallen = new ArrayList(size);

         for (int i = 0; i < size; i++) {
            fallen.add(new Fallen(buf.readUtf(36), buf.readUtf(16)));
         }

         return new BonfireViewPayload(soul, can, busy, spoons, forks, List.copyOf(fallen), buf.readUtf(512), buf.readBoolean());
      } else {
         throw new IllegalArgumentException("Invalid bonfire player count");
      }
   });

   public static BonfireViewPayload empty() {
      return new BonfireViewPayload(true, false, false, 0, 0, List.of(), "", false);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
