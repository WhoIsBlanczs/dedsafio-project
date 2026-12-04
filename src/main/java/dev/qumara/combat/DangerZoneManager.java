package dev.qumara.combat;

import dev.qumara.net.DangerZonePayload;
import dev.qumara.net.DangerZoneRemovePayload;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class DangerZoneManager {
   private static final AtomicInteger IDS = new AtomicInteger(1);
   private static final double RADIUS = 128.0;
   private final ServerLevel world;
   private final List<DangerZone> active = new ArrayList<>();
   private Vec3 anchor = Vec3.ZERO;

   public DangerZoneManager(ServerLevel world) {
      this.world = world;
   }

   public void setAnchor(Vec3 p) {
      this.anchor = p;
   }

   public DangerZone show(DangerShape shape, double y, int durationTicks, int lingerTicks, int style) {
      DangerZone z = new DangerZone(IDS.getAndIncrement(), shape, y, this.world.getGameTime(), durationTicks, lingerTicks, style);
      this.active.add(z);
      this.broadcast(z);
      return z;
   }

   public DangerZone update(DangerZone old, DangerShape shape, double y) {
      DangerZone z = new DangerZone(old.id(), shape, y, old.start(), old.duration(), old.linger(), old.style());
      int i = this.active.indexOf(old);
      if (i >= 0) {
         this.active.set(i, z);
      } else {
         this.active.add(z);
      }

      this.broadcast(z);
      return z;
   }

   public void remove(DangerZone z) {
      if (this.active.remove(z)) {
         for (ServerPlayer p : PlayerLookup.around(this.world, this.anchor, 128.0)) {
            ServerPlayNetworking.send(p, new DangerZoneRemovePayload(z.id()));
         }
      }
   }

   public void clear() {
      if (!this.active.isEmpty()) {
         this.active.clear();

         for (ServerPlayer p : PlayerLookup.around(this.world, this.anchor, 128.0)) {
            ServerPlayNetworking.send(p, new DangerZoneRemovePayload(-1));
         }
      }
   }

   public void tick() {
      long now = this.world.getGameTime();
      Iterator<DangerZone> it = this.active.iterator();

      while (it.hasNext()) {
         if (now > it.next().endTime() + 12L) {
            it.remove();
         }
      }

      if (now % 40L == 0L) {
         for (DangerZone z : this.active) {
            this.broadcast(z);
         }
      }
   }

   private void broadcast(DangerZone z) {
      int age = (int)(this.world.getGameTime() - z.start());
      DangerZonePayload p = new DangerZonePayload(z.id(), z.shape(), z.y(), age, z.duration(), z.linger(), z.style());

      for (ServerPlayer pl : PlayerLookup.around(this.world, this.anchor, 128.0)) {
         ServerPlayNetworking.send(pl, p);
      }
   }

   public List<ServerPlayer> playersIn(DangerZone z) {
      List<ServerPlayer> res = new ArrayList<>();

      for (ServerPlayer p : this.world.players()) {
         if (!p.isSpectator() && p.isAlive() && z.contains(p.position())) {
            res.add(p);
         }
      }

      return res;
   }
}
