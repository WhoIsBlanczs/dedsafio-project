package ar.hombrosafio.coliseo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

public final class ColiseoPlan {
   public static final double WELL = 4.0;
   public static final double RING = 7.0;
   public static final double WALL = 8.6;
   public static final double PITCH = 18.0;
   public static final int SHAFT_DX = -59;
   public static final int SHAFT_DZ = -62;
   public static final int ROOM_FLOOR_HEIGHT = 80;
   public static final int STAIR_TOP_HEIGHT = 26;
   private static final double START = -1.6907964F;
   public final BlockPos floor;
   public final int shaftX;
   public final int shaftZ;
   public final int roomFloor;
   private final double top;
   private final double turns;
   private final double pitch;
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private static final BlockState SHELL = Blocks.DEEPSLATE.defaultBlockState();
   private static final BlockState WALL_STONE = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
   private static final BlockState BRICK = Blocks.NETHER_BRICKS.defaultBlockState();
   private static final BlockState PILLAR = Blocks.MUD_BRICKS.defaultBlockState();
   private static final BlockState TRIM = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
   private static final BlockState STEP = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
   private static final BlockState HALF = (BlockState)Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
   private static final BlockState CARPET_RED = ((Block)Blocks.CONCRETE.pick(DyeColor.RED)).defaultBlockState();
   private static final BlockState GLOW = Blocks.SHROOMLIGHT.defaultBlockState();
   private static final BlockState LADDER = (BlockState)Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
   private static final BlockState LADDER_NORTH = (BlockState)Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
   private static final BlockState COLUMN = Blocks.QUARTZ_BLOCK.defaultBlockState();
   private static final BlockState LIGHT = (BlockState)Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);

   public ColiseoPlan(BlockPos floor, int roomFloor) {
      this.floor = floor.immutable();
      this.roomFloor = roomFloor;
      this.shaftX = floor.getX() + -59;
      this.shaftZ = floor.getZ() + -62;
      this.top = roomFloor - 80 + 26;
      double descent = this.top - (floor.getY() + 1);
      int count = Math.max(1, (int)Math.round(descent / 18.0));
      this.pitch = descent / count;
      this.turns = count * 2 * Math.PI;
   }

   public int minX() {
      return Math.min(this.floor.getX() - 47, this.shaftX - 10);
   }

   public int maxX() {
      return Math.max(this.floor.getX() + 47, this.shaftX + 10);
   }

   public int minZ() {
      return Math.min(this.floor.getZ() - 47, this.shaftZ - 10);
   }

   public int maxZ() {
      return Math.max(this.floor.getZ() + 47, this.shaftZ + 10);
   }

   public int minY() {
      return this.floor.getY() + -3;
   }

   public int maxY() {
      return this.roomFloor;
   }

   public int top() {
      return (int)this.top;
   }

   public int[] columnRange(int x, int z) {
      int lo = Integer.MAX_VALUE;
      int hi = Integer.MIN_VALUE;
      if (Math.hypot(x - this.floor.getX() + 0.5, z - this.floor.getZ() + 0.5) <= 46.5) {
         lo = this.floor.getY() + -3;
         hi = this.floor.getY() + 33;
      }

      if (this.shaftR(x, z) <= 8.6) {
         lo = Math.min(lo, this.floor.getY() - 3);
         hi = Math.max(hi, this.roomFloor);
      }

      if (this.inTunnelColumn(x, z)) {
         lo = Math.min(lo, this.floor.getY() - 1);
         hi = Math.max(hi, this.floor.getY() + 12);
      }

      return lo > hi ? null : new int[]{lo, hi};
   }

   public boolean contains(int x, int y, int z) {
      return this.state(x, y, z, true, false) != null;
   }

   public double shaftR(int x, int z) {
      return Math.hypot(x - this.shaftX + 0.5, z - this.shaftZ + 0.5);
   }

   public boolean hatch(int x, int y, int z) {
      return (y == this.roomFloor || y == this.roomFloor - 1) && (x == this.shaftX - 1 || x == this.shaftX) && (z == this.shaftZ - 7 || z == this.shaftZ - 6);
   }

   private boolean chute(int x, int z) {
      return (x == this.shaftX - 1 || x == this.shaftX) && (z == this.shaftZ - 7 || z == this.shaftZ - 6);
   }

   private boolean column(int x, int z) {
      return x >= this.shaftX - 2 && x <= this.shaftX + 1 && z >= this.shaftZ - 8 && z <= this.shaftZ - 5 && !this.chute(x, z);
   }

   private BlockState ladder(int x, int y, int z) {
      if (this.chute(x, z) && y <= this.roomFloor) {
         if (z == this.shaftZ - 7 && y >= this.top) {
            return LADDER;
         } else {
            return z == this.shaftZ - 6 && y >= this.top + 2.0 ? LADDER_NORTH : null;
         }
      } else {
         return null;
      }
   }

   public boolean gate(int x, int y, int z) {
      return ColiseoLayout.isGateBars(x - this.floor.getX(), y - this.floor.getY(), z - this.floor.getZ());
   }

   public boolean pool(int x, int y, int z) {
      return y >= this.floor.getY() - 2 && y <= this.floor.getY() && this.shaftR(x, z) <= 4.0;
   }

   public BlockState state(int x, int y, int z, boolean hatchOpen, boolean gateOpen) {
      int rx = x - this.floor.getX();
      int ry = y - this.floor.getY();
      int rz = z - this.floor.getZ();
      double sr = this.shaftR(x, z);
      if (this.inTunnelColumn(x, z) && ry >= -1 && ry <= 12) {
         double ar = Math.hypot(rx + 0.5, rz + 0.5);
         if (ar >= 42.5 && sr > 7.0) {
            return this.tunnel(rx, ry, rz);
         }

         if (sr <= 7.0 && this.tunnelInside(rx, ry, rz)) {
            return AIR;
         }
      }

      BlockState arena = ColiseoLayout.state(rx, ry, rz);
      if (arena != null) {
         return gateOpen && this.gate(x, y, z) ? AIR : arena;
      }

      if (this.hatch(x, y, z)) {
         return hatchOpen ? this.ladder(x, y, z) : null;
      }

      if (y > this.top + 1.0) {
         if (y > this.roomFloor - 2) {
            return null;
         } else if (this.chute(x, z)) {
            BlockState ladder = this.ladder(x, y, z);
            return ladder == null ? AIR : ladder;
         } else {
            return this.column(x, z) ? COLUMN : null;
         }
      } else {
         return !(sr > 8.6) && y >= this.floor.getY() - 3 ? this.shaft(x, y, z, sr, hatchOpen) : null;
      }
   }

   private BlockState shaft(int x, int y, int z, double r, boolean hatchOpen) {
      int bottom = this.floor.getY();
      if (y < bottom - 2) {
         return SHELL;
      }

      if (r > 7.0) {
         return y <= bottom ? SHELL : this.wallBlock(x, y, z);
      }

      if (r <= 4.0) {
         if (y <= bottom) {
            return AIR;
         } else {
            return x == this.shaftX && z == this.shaftZ && Math.floorMod(y - bottom, 8) == 4 && y < this.top ? LIGHT : AIR;
         }
      } else {
         if (y < bottom) {
            return SHELL;
         }

         if (y == bottom) {
            return STEP;
         }

         BlockState ladder = this.ladder(x, y, z);
         return ladder != null ? ladder : this.stairs(x, y, z);
      }
   }

   private BlockState stairs(int x, int y, int z) {
      double angle = Math.atan2(z - this.shaftZ + 0.5, x - this.shaftX + 0.5);
      double base = mod(angle - -1.6907964F, Math.PI * 2);

      for (double turn = base; turn <= this.turns; turn += Math.PI * 2) {
         int half = (int)Math.floor(2.0 * (this.top - turn * this.pitch / (Math.PI * 2)));
         if (half % 2 == 0) {
            int s = half / 2;
            if (y == s - 1 || y == s - 2) {
               return STEP;
            }
         } else {
            int s = (half - 1) / 2;
            if (y == s) {
               return HALF;
            }

            if (y == s - 1) {
               return STEP;
            }
         }
      }

      return AIR;
   }

   private BlockState wallBlock(int x, int y, int z) {
      int bottom = this.floor.getY();
      double angle = Math.atan2(z - this.shaftZ + 0.5, x - this.shaftX + 0.5);
      double step = Math.PI / 4;
      double off = angle - Math.round(angle / step) * step;
      if (Math.abs(off) * 8.6 < 0.6) {
         double base = mod(angle - -1.6907964F, Math.PI * 2);

         for (double turn = base; turn <= this.turns; turn += Math.PI * 2) {
            if (y == (int)Math.floor(this.top - turn * this.pitch / (Math.PI * 2)) + 2) {
               return GLOW;
            }
         }
      }

      int band = Math.floorMod(y - bottom, 9);
      return band == 0 ? TRIM : (band == 4 ? BRICK : WALL_STONE);
   }

   private int legZ() {
      return this.shaftZ - this.floor.getZ();
   }

   private int legX() {
      return this.shaftX - this.floor.getX() + 4;
   }

   private static int lateral(int d) {
      return d < 0 ? -d : d + 1;
   }

   private boolean inA(int rx, int rz) {
      return rx >= -5 && rx <= 4 && rz >= this.legZ() - 5 && rz <= -40;
   }

   private boolean inB(int rx, int rz) {
      return rz >= this.legZ() - 5 && rz <= this.legZ() + 4 && rx >= this.legX() && rx <= 4;
   }

   private boolean inTunnelColumn(int x, int z) {
      int rx = x - this.floor.getX();
      int rz = z - this.floor.getZ();
      return this.inA(rx, rz) || this.inB(rx, rz);
   }

   private static int top(int lateral) {
      return lateral == 3 ? 9 : 10;
   }

   private boolean openA(int rx, int rz) {
      return lateral(rx) <= 3 && rz >= this.legZ() - 3 && rz <= -40;
   }

   private boolean openB(int rx, int rz) {
      return lateral(rz - this.legZ()) <= 3 && rx >= this.legX() && rx <= 2;
   }

   private boolean tunnelInside(int rx, int ry, int rz) {
      return this.openA(rx, rz) && ry >= 1 && ry <= top(lateral(rx)) || this.openB(rx, rz) && ry >= 1 && ry <= top(lateral(rz - this.legZ()));
   }

   private BlockState tunnel(int rx, int ry, int rz) {
      int la = lateral(rx);
      int lb = lateral(rz - this.legZ());
      boolean a = this.openA(rx, rz);
      boolean b = this.openB(rx, rz);
      if (this.tunnelInside(rx, ry, rz)) {
         return (!a || ry != top(la) || la > 2 || Math.floorMod(rz, 4) != 0) && (!b || ry != top(lb) || lb > 2 || Math.floorMod(rx, 4) != 0) ? AIR : GLOW;
      } else if (ry <= 0) {
         return ry == 0 && (a || b) ? ((!a || la > 1) && (!b || lb > 1) ? STEP : CARPET_RED) : SHELL;
      } else {
         boolean ia = this.inA(rx, rz);
         boolean ib = this.inB(rx, rz);
         int lateral = Math.min(ia ? la : 99, ib ? lb : 99);
         if (lateral == 4 && ry <= 10) {
            return Math.floorMod(ia && lateral == la ? rz : rx, 4) == 0 ? PILLAR : BRICK;
         } else {
            return lateral <= 4 && ry <= 11 ? TRIM : SHELL;
         }
      }
   }

   private static double mod(double a, double m) {
      double r = a % m;
      return r < 0.0 ? r + m : r;
   }
}
