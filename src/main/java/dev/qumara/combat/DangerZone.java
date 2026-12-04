package dev.qumara.combat;

import net.minecraft.world.phys.Vec3;

public record DangerZone(int id, DangerShape shape, double y, long start, int duration, int linger, int style) {
   public static final int SLAM = 0;
   public static final int SWEEP = 1;
   public static final int TONGUE = 2;
   public static final int ROOTS = 3;
   public static final int GARDEN = 4;
   public static final int VINE = 5;
   public static final int RING = 6;
   public static final int THORN = 7;
   public static final int OBSTACLE = 8;
   public static final int GRAB = 9;

   public boolean contains(Vec3 p) {
      return Math.abs(p.y - this.y) <= 3.5 && this.shape.contains(p.x, p.z);
   }

   public long impactTime() {
      return this.start + this.duration;
   }

   public long endTime() {
      return this.start + this.duration + this.linger;
   }
}
