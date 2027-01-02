package ar.hombrosafio;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record ViewSnapshot(
   boolean active,
   boolean ready,
   int x,
   int y,
   int z,
   int charges,
   String status,
   int buildPercent,
   String phase,
   int wheelTicks,
   int revealTicks,
   String selected,
   int ritualTicks,
   boolean preview,
   int flashTicks,
   int revision,
   List<ViewSnapshot.Fallen> fallen,
   List<String> changes
) implements CustomPacketPayload {
   public static final Type<ViewSnapshot> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "view"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ViewSnapshot> CODEC = StreamCodec.of(ViewSnapshot::write, ViewSnapshot::read);

   public static ViewSnapshot empty() {
      return new ViewSnapshot(false, false, 0, 0, 0, 0, "", -1, "", 0, 0, "", 0, false, 0, 0, List.of(), List.of());
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   private static void write(RegistryFriendlyByteBuf buf, ViewSnapshot v) {
      buf.writeBoolean(v.active);
      buf.writeBoolean(v.ready);
      buf.writeInt(v.x);
      buf.writeInt(v.y);
      buf.writeInt(v.z);
      buf.writeVarInt(v.charges);
      buf.writeUtf(v.status);
      buf.writeVarInt(v.buildPercent);
      buf.writeUtf(v.phase);
      buf.writeVarInt(v.wheelTicks);
      buf.writeVarInt(v.revealTicks);
      buf.writeUtf(v.selected);
      buf.writeVarInt(v.ritualTicks);
      buf.writeBoolean(v.preview);
      buf.writeVarInt(v.flashTicks);
      buf.writeVarInt(v.revision);
      buf.writeVarInt(v.fallen.size());

      for (ViewSnapshot.Fallen player : v.fallen) {
         buf.writeUtf(player.id);
         buf.writeUtf(player.name);
      }

      buf.writeVarInt(v.changes.size());

      for (String change : v.changes) {
         buf.writeUtf(change);
      }
   }

   private static ViewSnapshot read(RegistryFriendlyByteBuf buf) {
      boolean active = buf.readBoolean();
      boolean ready = buf.readBoolean();
      int x = buf.readInt();
      int y = buf.readInt();
      int z = buf.readInt();
      int charges = buf.readVarInt();
      String status = buf.readUtf();
      int buildPercent = buf.readVarInt();
      String phase = buf.readUtf();
      int wheelTicks = buf.readVarInt();
      int revealTicks = buf.readVarInt();
      String selected = buf.readUtf();
      int ritualTicks = buf.readVarInt();
      boolean preview = buf.readBoolean();
      int flashTicks = buf.readVarInt();
      int revision = buf.readVarInt();
      int fallenCount = boundedCount(buf.readVarInt());
      ArrayList<ViewSnapshot.Fallen> fallen = new ArrayList(fallenCount);

      for (int i = 0; i < fallenCount; i++) {
         fallen.add(new ViewSnapshot.Fallen(buf.readUtf(), buf.readUtf()));
      }

      int changeCount = boundedCount(buf.readVarInt());
      ArrayList<String> changes = new ArrayList(changeCount);

      for (int i = 0; i < changeCount; i++) {
         changes.add(buf.readUtf());
      }

      return new ViewSnapshot(
         active,
         ready,
         x,
         y,
         z,
         charges,
         status,
         buildPercent,
         phase,
         wheelTicks,
         revealTicks,
         selected,
         ritualTicks,
         preview,
         flashTicks,
         revision,
         List.copyOf(fallen),
         List.copyOf(changes)
      );
   }

   private static int boundedCount(int count) {
      if (count >= 0 && count <= 100) {
         return count;
      } else {
         throw new IllegalArgumentException("Invalid Micosafio view list length: " + count);
      }
   }

   public record Fallen(String id, String name) {
   }
}
