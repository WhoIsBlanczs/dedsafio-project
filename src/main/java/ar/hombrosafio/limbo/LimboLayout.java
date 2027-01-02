package ar.hombrosafio.limbo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class LimboLayout {
   public static final int ORIGIN_X = 8192;
   public static final int WEST_LIMIT = -260;
   public static final int CELLS = 13;
   public static final int CELL = 18;
   public static final int MIN_X = -117;
   public static final int MIN_Z = -260;
   public static final int FLOOR = 64;
   public static final int ROOF = 108;
   public static final int SPAWN_X = 0;
   public static final int SPAWN_Z = -251;
   public static final int WELL_X = -200;
   public static final int WELL_Z = -143;
   public static final int CORRIDOR_Z = -143;
   public static final int GATE_X = 242;
   public static final int WELL_FLOOR = 46;
   public static final int WELL_RADIUS = 20;
   private final LimboExterior exterior;
   private final long seed;
   private final LimboOcean ocean;
   private final int[] passages = new int[169];
   private final boolean[][] open = new boolean[234][234];
   private final byte[][] floors = new byte[234][234];
   private final boolean[][] puddles = new boolean[234][234];
   private static final int[] DX = new int[]{0, 1, 0, -1};
   private static final int[] DZ = new int[]{-1, 0, 1, 0};

   public static int logicalX(int x) {
      return x >= 7932 ? x - 8192 : x;
   }

   public LimboOcean ocean() {
      return this.ocean;
   }

   public LimboExterior exterior() {
      return this.exterior;
   }

   public LimboLayout(long seed) {
      this.seed = seed;
      this.ocean = new LimboOcean(seed);
      this.exterior = new LimboExterior(seed, this.ocean);
      Random random = new Random(seed ^ 327647314511L);
      boolean[] seen = new boolean[this.passages.length];
      ArrayDeque<Integer> stack = new ArrayDeque();
      stack.push(6);
      seen[6] = true;

      while (!stack.isEmpty()) {
         int at = (Integer)stack.peek();
         int x = at % 13;
         int z = at / 13;
         ArrayList<Integer> choices = new ArrayList();

         for (int d = 0; d < 4; d++) {
            int nx = x + DX[d];
            int nz = z + DZ[d];
            if (valid(nx, nz) && !seen[nz * 13 + nx]) {
               choices.add(d);
            }
         }

         if (choices.isEmpty()) {
            stack.pop();
         } else {
            int d = (Integer)choices.get(random.nextInt(choices.size()));
            int next = (z + DZ[d]) * 13 + x + DX[d];
            this.connect(at, next, d);
            seen[next] = true;
            stack.push(next);
         }
      }

      for (int z = 0; z < 13; z++) {
         for (int x = 0; x < 13; x++) {
            for (int d : new int[]{1, 2}) {
               if (valid(x + DX[d], z + DZ[d]) && random.nextInt(12) == 0) {
                  this.connect(z * 13 + x, (z + DZ[d]) * 13 + x + DX[d], d);
               }
            }
         }
      }

      for (int z = 0; z < 13; z++) {
         for (int x = 0; x < 13; x++) {
            int wx = -117 + x * 18 + 9;
            int wz = -260 + z * 18 + 9;
            int radius = 3 + random.nextInt(3);

            for (int d : new int[]{1, 2}) {
               if (this.connected(x, z, d)) {
                  int bx = wx + DX[d] * 18;
                  int bz = wz + DZ[d] * 18;
                  int mx = (wx + bx) / 2 + random.nextInt(11) - 5;
                  int mz = (wz + bz) / 2 + random.nextInt(11) - 5;
                  this.carve(wx, wz, mx, mz, radius);
                  this.carve(mx, mz, bx, bz, radius);
               }
            }

            if (x < 12 && z < 12 && random.nextInt(5) == 0) {
               this.carve(wx, wz, wx + 18, wz + 18, 3 + random.nextInt(2));
            }

            if (x > 0 && z < 12 && random.nextInt(6) == 0) {
               this.carve(wx, wz, wx - 18, wz + 18, 3 + random.nextInt(2));
            }

            if (random.nextInt(9) == 0) {
               this.carve(wx - 4, wz - 2, wx + 4, wz + 2, 7 + random.nextInt(3));
            }
         }
      }

      this.carve(-108, -143, -117, -143, 5);
      this.carve(99, -143, 117, -143, 8);

      for (int x = 0; x < 234; x++) {
         for (int z = 0; z < 234; z++) {
            this.floors[x][z] = (byte)(this.computeFloor(x + -117, z + -260) - 64);
            this.puddles[x][z] = this.computePuddle(x + -117, z + -260);
         }
      }
   }

   private void carve(int ax, int az, int bx, int bz, int radius) {
      int dx = bx - ax;
      int dz = bz - az;
      double length = dx * dx + dz * dz;

      for (int x = Math.max(-117, Math.min(ax, bx) - radius); x <= Math.min(116, Math.max(ax, bx) + radius); x++) {
         for (int z = Math.max(-260, Math.min(az, bz) - radius); z <= Math.min(-27, Math.max(az, bz) + radius); z++) {
            double t = length == 0.0 ? 0.0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / length, 0.0, 1.0);
            if (Math.hypot(x - ax - t * dx, z - az - t * dz) <= radius) {
               this.open[x - -117][z - -260] = true;
            }
         }
      }
   }

   private static boolean valid(int x, int z) {
      return x >= 0 && z >= 0 && x < 13 && z < 13;
   }

   private void connect(int a, int b, int d) {
      this.passages[a] = this.passages[a] | 1 << d;
      this.passages[b] = this.passages[b] | 1 << (d + 2) % 4;
   }

   public boolean connected(int x, int z, int direction) {
      return valid(x, z) && (this.passages[z * 13 + x] & 1 << direction) != 0;
   }

   public static boolean maze(int x, int z) {
      return x >= -117 && x < 117 && z >= -260 && z < -26;
   }

   public static boolean well(int x, int z) {
      long dx = x - -200L;
      long dz = z - -143L;
      return dx * dx + dz * dz < 400L;
   }

   public boolean walkable(int x, int z) {
      return !maze(x, z) ? false : this.open[x - -117][z - -260];
   }

   private static BlockState block(Block b) {
      return b.defaultBlockState();
   }

   private double hash(int x, int z, long salt) {
      long n = this.seed ^ salt ^ x * -7046029254386353131L ^ z * -4417276706812531889L;
      n ^= n >>> 30;
      n *= -4658895280553007687L;
      n ^= n >>> 27;
      return (n & 65535L) / 65535.0;
   }

   private double smooth(int x, int z, int scale, long salt) {
      int cx = Math.floorDiv(x, scale);
      int cz = Math.floorDiv(z, scale);
      double u = (double)Math.floorMod(x, scale) / scale;
      double v = (double)Math.floorMod(z, scale) / scale;
      u = u * u * (3.0 - 2.0 * u);
      v = v * v * (3.0 - 2.0 * v);
      double a = this.hash(cx, cz, salt);
      double b = this.hash(cx + 1, cz, salt);
      double c = this.hash(cx, cz + 1, salt);
      double d = this.hash(cx + 1, cz + 1, salt);
      return (a * (1.0 - u) + b * u) * (1.0 - v) + (c * (1.0 - u) + d * u) * v;
   }

   private int relief(int x, int z) {
      if (this.walkable(x, z) && !(Math.hypot(x - 0, z - -251) < 9.0) && x < 104 && (x > -105 || Math.abs(z - -143) > 6) && !this.column(x, z)) {
         double n = 0.7 * this.smooth(x, z, 9, 1095977009L) + 0.3 * this.smooth(x, z, 4, 1095977010L);
         return n > 0.8 ? 2 : (n > 0.68 ? 1 : (n < 0.2 ? -2 : (n < 0.3 ? -1 : 0)));
      } else {
         return 0;
      }
   }

   public int floor(int x, int z) {
      return maze(x, z) ? 64 + this.floors[x - -117][z - -260] : 64;
   }

   private int computeFloor(int x, int z) {
      int r = this.relief(x, z);
      if (Math.abs(r) == 2) {
         for (int d = 0; d < 4; d++) {
            if (this.relief(x + DX[d], z + DZ[d]) * r <= 0) {
               return 64 + r / 2;
            }
         }
      }

      return 64 + r;
   }

   public boolean puddle(int x, int z) {
      return maze(x, z) && this.puddles[x - -117][z - -260];
   }

   private boolean computePuddle(int x, int z) {
      if (this.relief(x, z) == 0
         && this.walkable(x, z)
         && !(Math.hypot(x - 0, z - -251) < 9.0)
         && !this.column(x, z)
         && !(this.smooth(x, z, 5, 1347765316L) < 0.8)
         && !(this.hash(x >> 3, z >> 3, 1347765317L) < 0.35)) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (this.walkable(x + dx, z + dz) && (this.relief(x + dx, z + dz) < 0 || this.column(x + dx, z + dz))) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean column(int x, int z) {
      if (Math.hypot(x - -200, z - -143) <= 29.0) {
         return false;
      }

      int lx = Math.floorMod(x - -117, 18);
      int lz = Math.floorMod(z - -260, 18);
      return (lx == 2 || lx == 15) && (lz == 4 || lz == 13) && (!this.walkable(x - 2, z) || !this.walkable(x + 2, z));
   }

   private static BlockState paving(int x, int z) {
      return block(Math.floorMod(x, 4) != 0 && Math.floorMod(z, 4) != 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.CHISELED_POLISHED_BLACKSTONE);
   }

   public BlockState state(int x, int y, int z) {
      int worldX = x;
      if (x >= 7932) {
         x -= 8192;
      }

      if (y < 0 || y >= 160) {
         return block(Blocks.AIR);
      } else if (LimboExitRoom.contains(x, z) || LimboExitRoom.passage(x, z)) {
         return LimboExitRoom.state(x, y, z);
      } else if (maze(x, z)) {
         return this.mazeState(x, y, z);
      } else if (x >= 117 && x <= 243 && Math.abs(z - -143) <= 11) {
         return this.corridor(x, y, z);
      } else if (x > 243 && x <= 1280 && Math.abs(z - -143) <= 480) {
         return this.exterior.state(x, y, z, worldX);
      } else {
         return this.exterior.ceiling(x, y, z) ? this.exterior.ceilingStone(x, y, z) : this.ocean.state(worldX, y, z);
      }
   }

   private BlockState mazeState(int x, int y, int z) {
      boolean boundary = x == -117 || x == 116 || z == -260 || z == -27;
      if (!boundary || x == 116 && Math.abs(z - -143) <= 8 || x == -117 && Math.abs(z - -143) <= 4) {
         boolean open = this.walkable(x, z);
         int lx = Math.floorMod(x - -117, 18);
         int lz = Math.floorMod(z - -260, 18);
         if (open) {
            int floor = this.floor(x, z);
            boolean puddle = this.puddle(x, z);
            if (y == 0) {
               return block(Blocks.BEDROCK);
            } else if (puddle && y == 64) {
               return LimboWater.BLOCK.defaultBlockState();
            } else if (y <= floor - (puddle ? 1 : 0)) {
               return block(y < 60 ? Blocks.DEEPSLATE : LimboAsh.BLOCK);
            } else {
               int ceiling = 108 - (Math.min(Math.min(lx, 17 - lx), Math.min(lz, 17 - lz)) < 4 ? 3 : 0);
               if (y >= ceiling) {
                  return block(y == ceiling ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE);
               } else if (this.column(x, z)) {
                  return block(y % 7 == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_DEEPSLATE);
               } else {
                  return y == floor + 1 && !puddle && lx == 4 && lz == 5 && Math.floorMod((x - -117) / 18 + (z - -260) / 18, 3) == 0
                     ? (BlockState)((BlockState)Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true)).setValue(CandleBlock.CANDLES, 3)
                     : block(Blocks.AIR);
               }
            }
         } else {
            return y <= 64
               ? block(y == 0 ? Blocks.BEDROCK : (y == 64 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE))
               : block(y % 9 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS);
         }
      } else {
         return block(y == 0 ? Blocks.BEDROCK : (y % 8 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS));
      }
   }

   private BlockState corridor(int x, int y, int z) {
      int d = Math.abs(z - -143);
      int step = Math.floorMod(x - 117, 12);
      if (y < 64) {
         return block(Blocks.DEEPSLATE);
      } else if (y == 64) {
         return paving(x, z);
      } else {
         int vault = 108 - Math.max(0, d - 2);
         if (d >= 10 || y >= vault || step < 2 && d >= 8 || step < 2 && y >= vault - 3) {
            return block(step < 2 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_TILES);
         } else if (y == 65 && d == 9) {
            return block(Blocks.POLISHED_BLACKSTONE_BRICKS);
         } else if (d == 8 && step == 1 && y == 78) {
            return block(Blocks.CHISELED_POLISHED_BLACKSTONE);
         } else {
            return d == 8 && step == 1 && y == 79 ? block(Blocks.SOUL_LANTERN) : block(Blocks.AIR);
         }
      }
   }
}
