package dev.qumara.client.fx;

import dev.qumara.combat.DangerZone;
import dev.qumara.net.DangerZonePayload;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;

public final class ClientDangerZones {
   public static final Map<Integer, ClientDangerZones.Entry> ZONES = new ConcurrentHashMap<>();

   public static void put(DangerZonePayload p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         long now = mc.level.getGameTime();
         long start = now - p.ageTicks();
         DangerZone z = new DangerZone(p.id(), p.shape(), p.y(), start, p.duration(), p.linger(), p.style());
         ClientDangerZones.Entry old = ZONES.get(p.id());
         ZONES.put(p.id(), new ClientDangerZones.Entry(z, start));
         if (old != null && old.removedAt >= 0L) {
            ZONES.get(p.id()).removedAt = -1L;
         }
      }
   }

   public static void remove(int id) {
      Minecraft mc = Minecraft.getInstance();
      long now = mc.level == null ? 0L : mc.level.getGameTime();
      if (id < 0) {
         for (ClientDangerZones.Entry e : ZONES.values()) {
            if (e.removedAt < 0L) {
               e.removedAt = now;
            }
         }
      } else {
         ClientDangerZones.Entry ex = ZONES.get(id);
         if (ex != null && ex.removedAt < 0L) {
            ex.removedAt = now;
         }
      }
   }

   public static void tick(Minecraft mc) {
      if (mc.level == null) {
         ZONES.clear();
      } else {
         long now = mc.level.getGameTime();
         Iterator<ClientDangerZones.Entry> it = ZONES.values().iterator();

         while (it.hasNext()) {
            ClientDangerZones.Entry e = it.next();
            if (e.removedAt >= 0L && now > e.removedAt + 8L || now > e.clientEnd() + 10L) {
               it.remove();
            }
         }
      }
   }

   private ClientDangerZones() {
   }

   public static final class Entry {
      public final DangerZone zone;
      public final long clientStart;
      public long removedAt = -1L;

      Entry(DangerZone z, long clientStart) {
         this.zone = z;
         this.clientStart = clientStart;
      }

      public long clientImpact() {
         return this.clientStart + this.zone.duration();
      }

      public long clientEnd() {
         return this.clientStart + this.zone.duration() + this.zone.linger();
      }
   }
}
