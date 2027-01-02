package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.space.GlebaTerrain;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

public final class NonatoLayout {
   public static final int FLOOR = 8;
   public static final int UTERO_RADIUS = 72;
   public static final int UTERO_HEIGHT = 68;
   public static final int GATE_X = 78;
   public static final int DOOR_START = 50;
   public static final int SHELL = 3;
   public static final int EXTENT = 270;
   private static final int RING = 156;
   private static final int OUTER = 226;
   private static final int ENTRY_ANGLE = 322;
   public final int centerX;
   public final int centerZ;
   public final int entrySurface;
   public final List<NonatoLayout.Cavity> cavities = new ArrayList();
   public final List<NonatoLayout.Room> rooms = new ArrayList();
   public final List<NonatoLayout.Rib> ribs = new ArrayList();
   public final List<NonatoLayout.Rib> tumors = new ArrayList();
   public final List<BlockPos> gate = new ArrayList();
   public final List<NonatoLayout.Cavity> tunnels = new ArrayList();
   public final List<NonatoLayout.Cavity> doorway = new ArrayList();

   public NonatoLayout(int centerX, int centerZ, int entrySurface) {
      this.centerX = centerX;
      this.centerZ = centerZ;
      this.entrySurface = entrySurface;
      this.cavities.add(new NonatoLayout.Cavity(centerX, 32.0, centerZ, 72.0, 44.0, 72.0, 8, Integer.MAX_VALUE));
      NonatoLayout.Room ante = this.room(0, NonatoLayout.Kind.ANTECHAMBER, 0, 108, 26);
      this.tunnel(centerX + 50, 8.0, centerZ, ante.x, ante.floor, ante.z);
      this.doorway.addAll(this.tunnels);
      int[] angles = new int[]{34, 70, 106, 142, 178, 214, 250, 286};
      NonatoLayout.Room previous = ante;
      int index = 1;

      for (int angle : angles) {
         NonatoLayout.Room next = this.room(index++, NonatoLayout.Kind.CHAMBER, angle, 156, 23 + index % 3 * 3);
         this.tunnel(previous.x, previous.floor, previous.z, next.x, next.floor, next.z);
         previous = next;
      }

      NonatoLayout.Room entry = this.room(index++, NonatoLayout.Kind.ENTRY, 322, 156, 20);
      this.tunnel(previous.x, previous.floor, previous.z, entry.x, entry.floor, entry.z);
      int[][] sides = new int[][]{{70, 2}, {142, 4}, {214, 6}, {286, 8}};

      for (int[] side : sides) {
         NonatoLayout.Kind kind = side[0] == 142 ? NonatoLayout.Kind.KEEPER : NonatoLayout.Kind.TREASURE;
         NonatoLayout.Room extra = this.room(index++, kind, side[0], 226, kind == NonatoLayout.Kind.KEEPER ? 34 : 24);
         NonatoLayout.Room from = (NonatoLayout.Room)this.rooms.get(side[1]);
         this.tunnel(from.x, from.floor, from.z, extra.x, extra.floor, extra.z);
      }

      this.shaft(entry);

      for (int a = 0; a < 14; a++) {
         double angle = a * Math.PI / 7.0 + 0.31;

         for (int t = 0; t <= 34; t++) {
            double along = t / 34.0;
            double r = 70.0 - along * 30.0;
            this.ribs
               .add(
                  new NonatoLayout.Rib(
                     centerX + Math.cos(angle) * r, 8.0 + Math.sin(along * Math.PI * 0.5) * 56.0, centerZ + Math.sin(angle) * r, 2.8 - along * 1.0
                  )
               );
         }
      }

      for (int a = 0; a < 7; a++) {
         double angle = a * Math.PI * 2.0 / 7.0 + 0.5;
         this.tumors.add(new NonatoLayout.Rib(centerX + Math.cos(angle) * 36.0, 9.0, centerZ + Math.sin(angle) * 36.0, 4.6));
      }

      for (int a = 0; a < 9; a++) {
         double angle = a * Math.PI * 2.0 / 9.0 + 0.1;
         this.tumors.add(new NonatoLayout.Rib(centerX + Math.cos(angle) * 56.0, 9.0, centerZ + Math.sin(angle) * 56.0, 4.0));
      }

      for (int y = 8; y <= 18; y++) {
         for (int z = -11; z <= 11; z++) {
            this.gate.add(new BlockPos(centerX + 78, y, centerZ + z));
         }
      }
   }

   public static int[] entrance(int centerX, int centerZ) {
      double a = Math.toRadians(322.0);
      return new int[]{centerX + (int)Math.round(Math.cos(a) * 156.0), centerZ + (int)Math.round(Math.sin(a) * 156.0)};
   }

   private NonatoLayout.Room room(int index, NonatoLayout.Kind kind, int angle, int radius, int size) {
      double a = Math.toRadians(angle);
      int x = this.centerX + (int)Math.round(Math.cos(a) * radius);
      int z = this.centerZ + (int)Math.round(Math.sin(a) * radius);
      int floor = 9 + index % 3 * 2;
      if (kind == NonatoLayout.Kind.ANTECHAMBER) {
         x = this.centerX + radius;
         z = this.centerZ;
         floor = 8;
      }

      NonatoLayout.Room room = new NonatoLayout.Room(index, kind, x, floor, z, size);
      this.rooms.add(room);
      double height = Math.clamp(size * 0.6, 9.0, 19.0);
      this.cavities.add(new NonatoLayout.Cavity(x, floor + height * 0.45, z, size, height, size, floor, Integer.MAX_VALUE));
      if (kind != NonatoLayout.Kind.ENTRY) {
         for (int n = 0; n < 5; n++) {
            double angle2 = n * Math.PI * 2.0 / 5.0 + 0.7 + index;
            this.tumors.add(new NonatoLayout.Rib(x + Math.cos(angle2) * size * 0.55, floor + 1, z + Math.sin(angle2) * size * 0.55, 2.6 + n % 3 * 0.9));
         }
      }

      return room;
   }

   private void tunnel(double x0, double y0, double z0, double x1, double y1, double z1) {
      double length = Math.hypot(x1 - x0, z1 - z0);
      int steps = (int)Math.max(1.0, length);

      for (int i = 0; i <= steps; i++) {
         double t = (double)i / steps;
         double wander = Math.sin(t * Math.PI * 3.0) * 3.0;
         double nx = (z1 - z0) / Math.max(1.0, length);
         double nz = -(x1 - x0) / Math.max(1.0, length);
         double floor = y0 + (y1 - y0) * t;
         NonatoLayout.Cavity c = new NonatoLayout.Cavity(
            x0 + (x1 - x0) * t + nx * wander, floor + 3.0, z0 + (z1 - z0) * t + nz * wander, 5.0, 5.0, 5.0, (int)Math.round(floor), Integer.MAX_VALUE
         );
         this.cavities.add(c);
         this.tunnels.add(c);
      }
   }

   private void shaft(NonatoLayout.Room entry) {
      this.cavities.add(new NonatoLayout.Cavity(entry.x, this.entrySurface + 1, entry.z, 12.0, 7.0, 12.0, Integer.MIN_VALUE, this.entrySurface - 2));

      for (int a = 0; a < 16; a++) {
         double angle = a * Math.PI / 8.0;
         this.tumors
            .add(new NonatoLayout.Rib(entry.x + Math.cos(angle) * 13.0, this.entrySurface + a % 3 - 1, entry.z + Math.sin(angle) * 13.0, 2.4 + a % 3 * 0.6));
      }

      int steps = (int)Math.ceil((this.entrySurface - entry.floor - 2) / 0.42);

      for (int i = 0; i <= steps; i++) {
         double angle = i * 0.16;
         double y = this.entrySurface - i * 0.42;
         this.cavities
            .add(
               new NonatoLayout.Cavity(
                  entry.x + Math.cos(angle) * 7.0, y, entry.z + Math.sin(angle) * 7.0, 3.4, 3.4, 3.4, Integer.MIN_VALUE, this.entrySurface - 2
               )
            );
      }
   }

   private void add(double x, double y, double z, double r) {
      this.cavities.add(new NonatoLayout.Cavity(x, y, z, r, r, r, Integer.MIN_VALUE, Integer.MAX_VALUE));
   }

   public static boolean validSite(long seed, int x, int z) {
      int[] entry = entrance(x, z);
      int ground = GlebaTerrain.surface(seed, entry[0], entry[1]);
      if (ground >= 48 && GlebaTerrain.surface(seed, x, z) >= 84) {
         for (int a = 0; a < 8; a++) {
            double angle = a * Math.PI / 4.0;
            if (Math.abs(GlebaTerrain.surface(seed, entry[0] + (int)(Math.cos(angle) * 14.0), entry[1] + (int)(Math.sin(angle) * 14.0)) - ground) > 6) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean carved(int x, int y, int z) {
      for (NonatoLayout.Cavity c : this.cavities) {
         if (y >= c.minY() && Math.abs(x - c.x()) <= c.rx() + 1.0 && Math.abs(z - c.z()) <= c.rz() + 1.0 && c.holds(x, y, z, 0.0)) {
            return true;
         }
      }

      return false;
   }

   public boolean nearStructure(int x, int y, int z) {
      if (Math.max(Math.abs(x - this.centerX), Math.abs(z - this.centerZ)) > 270) {
         return false;
      }

      for (NonatoLayout.Cavity c : this.cavities) {
         if (c.holds(x, y, z, 3.5)) {
            return true;
         }
      }

      return false;
   }

   public record Cavity(double x, double y, double z, double rx, double ry, double rz, int minY, int shellTop) {
      public boolean holds(double px, double py, double pz, double extra) {
         if (py < this.minY - extra) {
            return false;
         }

         double dx = (px - this.x) / (this.rx + extra);
         double dy = (py - this.y) / (this.ry + extra);
         double dz = (pz - this.z) / (this.rz + extra);
         return dx * dx + dy * dy + dz * dz <= 1.0;
      }
   }

   public enum Kind {
      ENTRY,
      CHAMBER,
      TREASURE,
      KEEPER,
      ANTECHAMBER;
   }

   public record Rib(double x, double y, double z, double radius) {
   }

   public record Room(int index, NonatoLayout.Kind kind, int x, int floor, int z, int radius) {
      public BlockPos chest(int n) {
         return new BlockPos(this.x + (n == 0 ? this.radius - 4 : -this.radius + 4), this.floor, this.z);
      }
   }
}
