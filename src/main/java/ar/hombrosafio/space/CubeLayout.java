package ar.hombrosafio.space;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

public final class CubeLayout {
   public static final int CELL = 26;
   public static final int N = 3;
   public static final int SIZE = 79;
   public static final int HALF = 39;
   public static final int MARGIN = 4;
   public static final int CORE_MIN = 26;
   public static final int CORE_MAX = 52;
   public static final BlockPos REACTOR = new BlockPos(39, 39, 39);
   public final long seed;
   public final List<CubeLayout.Room> rooms = new ArrayList();
   public final List<BlockPos> levers = new ArrayList();
   public final List<BlockPos> generators = new ArrayList();
   public final List<BlockPos> chests = new ArrayList();
   public final List<BlockPos> drones = new ArrayList();
   public final List<BlockPos> gunships = new ArrayList();
   public final List<BlockPos> carriers = new ArrayList();
   public final List<BlockPos> entrances = new ArrayList();
   public final List<List<BlockPos>> seals = new ArrayList();
   final LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap();
   private final List<int[]> hatches = new ArrayList();
   private final Random r;
   private static final BlockState HULL = CubeBlocks.HULL.defaultBlockState();
   private static final BlockState HULL_PLATE = CubeBlocks.HULL_PLATE.defaultBlockState();
   private static final BlockState HULL_VENT = CubeBlocks.HULL_VENT.defaultBlockState();
   private static final BlockState SEAM = CubeBlocks.HULL_SEAM.defaultBlockState();
   private static final BlockState PANEL = CubeBlocks.PANEL.defaultBlockState();
   private static final BlockState TRIM = CubeBlocks.PANEL_TRIM.defaultBlockState();
   private static final BlockState LIGHT = CubeBlocks.LIGHT.defaultBlockState();
   private static final BlockState STRIPE = CubeBlocks.STRIPE.defaultBlockState();
   private static final BlockState GLASS = CubeBlocks.GLASS.defaultBlockState();
   private static final BlockState FRAME = CubeBlocks.FRAME.defaultBlockState();
   private static final BlockState SEAL = CubeBlocks.SEAL.defaultBlockState();
   private static final BlockState MACHINE = CubeBlocks.MACHINE.defaultBlockState();
   private static final BlockState CORE = CubeBlocks.CORE.defaultBlockState();
   private static final BlockState CORE_LIT = CubeBlocks.CORE_LIT.defaultBlockState();
   private static final BlockState GREEBLE = CubeBlocks.GREEBLE.defaultBlockState();
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();

   public static boolean shell(int cx, int cy, int cz) {
      return cx == 0 || cy == 0 || cz == 0 || cx == 2 || cy == 2 || cz == 2;
   }

   public static boolean inCore(int x, int y, int z) {
      return x > 26 && x < 52 && y > 26 && y < 52 && z > 26 && z < 52;
   }

   public static boolean inside(int x, int y, int z) {
      return x >= 0 && y >= 0 && z >= 0 && x < 79 && y < 79 && z < 79;
   }

   public static boolean interior(int x, int y, int z) {
      return x > 0 && y > 0 && z > 0 && x < 78 && y < 78 && z < 78;
   }

   public Map<BlockPos, BlockState> blocks() {
      return this.blocks;
   }

   public CubeLayout(long seed) {
      this.seed = seed;
      this.r = new Random(seed);
      this.walls();
      ArrayList<int[]> cells = new ArrayList();

      for (int x = 0; x < 3; x++) {
         for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 3; z++) {
               if (shell(x, y, z)) {
                  cells.add(new int[]{x, y, z});
               }
            }
         }
      }

      HashMap<Long, CubeLayout.Role> roles = new HashMap();
      boolean flip = this.r.nextBoolean();
      int e = 2;

      for (int[] c : new int[][]{{0, 0, 0}, {e, e, 0}, {e, 0, e}, {0, e, e}}) {
         roles.put(key(flip ? e - c[0] : c[0], c[1], c[2]), CubeLayout.Role.GENERATOR);
      }

      int[][] faces = new int[][]{{-1, -1, 0}, {-1, -1, e}, {-1, 0, -1}, {-1, e, -1}, {0, -1, -1}, {e, -1, -1}};
      ArrayList<int[]> entranceCells = new ArrayList();

      for (int[] f : faces) {
         int[] c;
         do {
            c = new int[]{f[0] < 0 ? this.r.nextInt(3) : f[0], f[1] < 0 ? this.r.nextInt(3) : f[1], f[2] < 0 ? this.r.nextInt(3) : f[2]};
         } while (roles.containsKey(key(c[0], c[1], c[2])) || centerOfFace(c));

         roles.put(key(c[0], c[1], c[2]), CubeLayout.Role.ENTRANCE);
         entranceCells.add(c);
      }

      ArrayList<int[]> rest = new ArrayList();

      for (int[] c : cells) {
         if (!roles.containsKey(key(c[0], c[1], c[2]))) {
            rest.add(c);
         }
      }

      Collections.shuffle(rest, this.r);

      int i;
      for (i = 0; i < 4 && i < rest.size(); i++) {
         roles.put(key((int[])rest.get(i)), CubeLayout.Role.LOOT);
      }

      for (int j = 0; j < 3 && i < rest.size(); i++) {
         roles.put(key((int[])rest.get(i)), CubeLayout.Role.OXYGEN);
         j++;
      }

      for (int j = 0; j < 5 && i < rest.size(); i++) {
         roles.put(key((int[])rest.get(i)), CubeLayout.Role.DRONES);
         j++;
      }

      for (int j = 0; j < 2 && i < rest.size(); i++) {
         roles.put(key((int[])rest.get(i)), CubeLayout.Role.HANGAR);
         j++;
      }

      for (int[] c : cells) {
         this.rooms.add(new CubeLayout.Room(c[0], c[1], c[2], (CubeLayout.Role)roles.getOrDefault(key(c), CubeLayout.Role.PLAIN)));
      }

      this.maze(cells, (int[])entranceCells.get(0));

      for (CubeLayout.Room room : this.rooms) {
         this.furnish(room);
      }

      for (int[] c : entranceCells) {
         this.entrance(c);
      }

      this.core();
      this.hull();
   }

   private static boolean centerOfFace(int[] c) {
      int mid = 0;

      for (int v : c) {
         if (v == 1) {
            mid++;
         }
      }

      return mid == 2;
   }

   private static long key(int x, int y, int z) {
      return (x * 3 + y) * 3 + z;
   }

   private static long key(int[] c) {
      return key(c[0], c[1], c[2]);
   }

   private static BlockState conduit(Axis axis) {
      return (BlockState)CubeBlocks.CONDUIT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
   }

   private void walls() {
      for (int x = 0; x < 79; x++) {
         for (int y = 0; y < 79; y++) {
            for (int z = 0; z < 79; z++) {
               if ((x % 26 == 0 || y % 26 == 0 || z % 26 == 0) && !inCore(x, y, z)) {
                  boolean hull = x == 0 || y == 0 || z == 0 || x == 78 || y == 78 || z == 78;
                  this.blocks.put(new BlockPos(x, y, z), hull ? this.hullBlock(x, y, z) : this.innerBlock(x, y, z));
               }
            }
         }
      }
   }

   private BlockState innerBlock(int x, int y, int z) {
      int a;
      int b;
      if (x % 26 == 0) {
         a = y;
         b = z;
      } else if (y % 26 == 0) {
         a = x;
         b = z;
      } else {
         a = x;
         b = y;
      }

      int u = a % 26;
      int v = b % 26;
      int q1 = 6;
      int q3 = 20;
      int mid = 13;
      if (u != q1 && u != q3 && u != mid || v != q1 && v != q3 && v != mid || u == mid && v == mid) {
         if (u == 0 || v == 0) {
            return TRIM;
         } else {
            return u != mid && v != mid && u != q1 && v != q1 && u != q3 && v != q3 ? PANEL : TRIM;
         }
      } else {
         return LIGHT;
      }
   }

   private BlockState hullBlock(int x, int y, int z) {
      int a;
      int b;
      if (x == 0 || x == 78) {
         a = y;
         b = z;
      } else if (y != 0 && y != 78) {
         a = x;
         b = y;
      } else {
         a = x;
         b = z;
      }

      int h = this.hash(x, y, z);
      if (a % 7 != 0 && b % 7 != 0) {
         int panel = this.hash(a / 7, b / 7, x != 0 && x != 78 ? (y != 0 && y != 78 ? 3 : 2) : 1);
         if (h % 53 == 0) {
            return LIGHT;
         }

         if (h % 67 == 0) {
            return STRIPE;
         }

         return switch (panel % 4) {
            case 0 -> HULL_PLATE;
            case 1 -> HULL_VENT;
            default -> HULL;
         };
      } else {
         return h % 41 == 0 ? LIGHT : SEAM;
      }
   }

   private int hash(int x, int y, int z) {
      long v = this.seed ^ x * 73856093L ^ y * 19349663L ^ z * 83492791L;
      v ^= v >>> 17;
      v *= 3982152891L;
      v ^= v >>> 11;
      return (int)(v & 2147483647L);
   }

   private void maze(List<int[]> cells, int[] start) {
      HashSet<Long> visited = new HashSet();
      ArrayDeque<int[]> stack = new ArrayDeque();
      stack.push(start);
      visited.add(key(start));
      int[][] dirs = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

      while (!stack.isEmpty()) {
         int[] c = (int[])stack.peek();
         ArrayList<int[]> options = new ArrayList();

         for (int[] d : dirs) {
            int x = c[0] + d[0];
            int y = c[1] + d[1];
            int z = c[2] + d[2];
            if (x >= 0 && y >= 0 && z >= 0 && x < 3 && y < 3 && z < 3 && shell(x, y, z) && !visited.contains(key(x, y, z))) {
               options.add(new int[]{x, y, z});
            }
         }

         if (options.isEmpty()) {
            stack.pop();
         } else {
            int[] next = (int[])options.get(this.r.nextInt(options.size()));
            this.door(c, next);
            visited.add(key(next));
            stack.push(next);
         }
      }

      for (int[] c : cells) {
         for (int[] d : dirs) {
            int x = c[0] + d[0];
            int y = c[1] + d[1];
            int z = c[2] + d[2];
            if (d[0] + d[1] + d[2] >= 0 && x < 3 && y < 3 && z < 3 && shell(x, y, z) && this.r.nextInt(100) < 14) {
               this.door(c, new int[]{x, y, z});
            }
         }
      }
   }

   private void door(int[] a, int[] b) {
      int ax = Math.max(a[0], b[0]);
      int ay = Math.max(a[1], b[1]);
      int az = Math.max(a[2], b[2]);
      boolean alongX = a[0] != b[0];
      boolean alongY = a[1] != b[1];
      int wx = alongX ? ax * 26 : a[0] * 26 + 13;
      int wy = alongY ? ay * 26 : a[1] * 26 + 13;
      int wz = !alongX && !alongY ? az * 26 : a[2] * 26 + 13;

      for (int u = -3; u <= 3; u++) {
         for (int v = -3; v <= 3; v++) {
            BlockPos p = alongX ? new BlockPos(wx, wy + u, wz + v) : (alongY ? new BlockPos(wx + u, wy, wz + v) : new BlockPos(wx + u, wy + v, wz));
            this.blocks.put(p, Math.abs(u) <= 2 && Math.abs(v) <= 2 ? AIR : (Math.abs(u) == 3 && Math.abs(v) == 3 ? LIGHT : FRAME));
         }
      }
   }

   private void entrance(int[] c) {
      CubeLayout.Room room = new CubeLayout.Room(c[0], c[1], c[2], CubeLayout.Role.ENTRANCE);
      BlockPos mid = room.center();
      int axis = c[0] != 0 && c[0] != 2 ? (c[1] != 0 && c[1] != 2 ? 2 : 1) : 0;
      int side = (axis == 0 ? c[0] : (axis == 1 ? c[1] : c[2])) == 0 ? 0 : 78;

      for (int u = -5; u <= 5; u++) {
         for (int v = -5; v <= 5; v++) {
            BlockPos p = axis == 0
               ? new BlockPos(side, mid.getY() + u, mid.getZ() + v)
               : (axis == 1 ? new BlockPos(mid.getX() + u, side, mid.getZ() + v) : new BlockPos(mid.getX() + u, mid.getY() + v, side));
            int m = Math.max(Math.abs(u), Math.abs(v));
            this.blocks.put(p, m <= 3 ? AIR : (m == 4 ? LIGHT : FRAME));
         }
      }

      int out = side == 0 ? -1 : 1;

      for (int d = 1; d <= 2; d++) {
         for (int u = -5; u <= 5; u++) {
            for (int v = -5; v <= 5; v++) {
               int m = Math.max(Math.abs(u), Math.abs(v));
               if (m >= 5) {
                  BlockPos p = axis == 0
                     ? new BlockPos(side + out * d, mid.getY() + u, mid.getZ() + v)
                     : (axis == 1 ? new BlockPos(mid.getX() + u, side + out * d, mid.getZ() + v) : new BlockPos(mid.getX() + u, mid.getY() + v, side + out * d));
                  this.blocks.put(p, (u + v) % 2 == 0 ? SEAM : STRIPE);
               }
            }
         }
      }

      this.hatches.add(new int[]{axis, side, axis == 0 ? mid.getY() : mid.getX(), axis == 2 ? mid.getY() : mid.getZ()});
      this.entrances
         .add(
            axis == 0
               ? new BlockPos(side + out * 3, mid.getY(), mid.getZ())
               : (axis == 1 ? new BlockPos(mid.getX(), side + out * 3, mid.getZ()) : new BlockPos(mid.getX(), mid.getY(), side + out * 3))
         );
   }

   private void furnish(CubeLayout.Room room) {
      BlockPos c = room.center();
      BlockPos min = room.min();
      switch (room.role()) {
         case ENTRANCE:
            this.debris(room, 5);
            break;
         case GENERATOR:
            for (int x = -2; x <= 2; x++) {
               for (int y = -2; y <= 2; y++) {
                  for (int z = -2; z <= 2; z++) {
                     int edges = (Math.abs(x) == 2 ? 1 : 0) + (Math.abs(y) == 2 ? 1 : 0) + (Math.abs(z) == 2 ? 1 : 0);
                     this.blocks
                        .put(
                           c.offset(x, y, z),
                           edges >= 2
                              ? FRAME
                              : (
                                 x == 2 && y == 0 && z == 0
                                    ? MACHINE
                                    : (
                                       edges == 1
                                          ? GLASS
                                          : (
                                             Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) > 1
                                                   || edges != 0
                                                   || (x != 0 || y != 0 || z != 0) && Math.abs(x) + Math.abs(y) + Math.abs(z) != 1
                                                ? MACHINE
                                                : CORE
                                          )
                                    )
                              )
                        );
                  }
               }
            }

            BlockPos lever = c.offset(3, 0, 0);
            this.blocks
               .put(
                  lever,
                  (BlockState)((BlockState)Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL))
                     .setValue(LeverBlock.FACING, Direction.EAST)
               );
            this.levers.add(lever);
            this.generators.add(c);

            for (int y = -3; y > -13; y--) {
               this.blocks.put(c.offset(0, y, 0), y % 4 == 0 ? LIGHT : conduit(Axis.Y));
            }

            for (int t = 3; t < 13; t++) {
               this.blocks.put(c.offset(0, 0, t), conduit(Axis.Z));
               this.blocks.put(c.offset(0, 0, -t), conduit(Axis.Z));
               this.blocks.put(c.offset(-t, 0, 0), conduit(Axis.X));
               this.blocks.put(c.offset(0, t, 0), conduit(Axis.Y));
            }

            this.debris(room, 6);
            break;
         case LOOT:
            int n = 2 + this.r.nextInt(2);

            for (int i = 0; i < n; i++) {
               BlockPos p = min.offset(2 + this.r.nextInt(23), 1, 2 + this.r.nextInt(23));
               this.blocks.put(p, (BlockState)Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.from2DDataValue(this.r.nextInt(4))));
               this.chests.add(p);
            }

            this.platform(room);
            this.debris(room, 7);
            break;
         case OXYGEN:
            for (int k = -1; k <= 1; k += 2) {
               BlockPos p = min.offset(13 + k * 5, 1, 18);
               this.blocks.put(p, OxygenTanks.STATION.defaultBlockState());
               this.blocks.put(p.below(), LIGHT);
            }

            this.platform(room);
            this.debris(room, 6);
            break;
         case DRONES:
            int n2 = 2 + this.r.nextInt(2);

            for (int i = 0; i < n2; i++) {
               this.drones.add(c.offset(this.r.nextInt(15) - 7, this.r.nextInt(15) - 7, this.r.nextInt(15) - 7));
            }

            if (this.r.nextBoolean()) {
               this.gunships.add(c.offset(this.r.nextInt(7) - 3, this.r.nextInt(5) - 2, this.r.nextInt(7) - 3));
            }

            this.platform(room);
            this.debris(room, 9);
            break;
         case HANGAR:
            this.carriers.add(c.offset(0, -1, 0));
            this.drones.add(c.offset(-8, 4, -8));
            this.drones.add(c.offset(8, 4, 8));

            for (int k = -1; k <= 1; k += 2) {
               for (int t = -8; t <= 8; t++) {
                  this.blocks.put(min.offset(13 + t, 1, 13 + k * 9), t % 4 == 0 ? LIGHT : FRAME);
                  this.blocks.put(min.offset(13 + k * 9, 1, 13 + t), t % 4 == 0 ? LIGHT : FRAME);
               }
            }

            this.debris(room, 4);
            break;
         default:
            this.gunships.add(c.offset(this.r.nextInt(7) - 3, this.r.nextInt(5) - 2, this.r.nextInt(7) - 3));
            this.platform(room);
            this.debris(room, 7 + this.r.nextInt(5));
      }
   }

   private void platform(CubeLayout.Room room) {
      BlockPos min = room.min();
      int w = 4 + this.r.nextInt(4);
      int d = 4 + this.r.nextInt(4);
      int y = 3 + this.r.nextInt(20);
      int x0 = 2 + this.r.nextInt(23 - w);
      int z0 = 2 + this.r.nextInt(23 - d);
      if (Math.abs(y - 13) <= 3 && x0 < 17 && x0 + w > 9 && z0 < 17 && z0 + d > 9) {
         y = y < 13 ? 8 : 18;
      }

      for (int x = 0; x < w; x++) {
         for (int z = 0; z < d; z++) {
            boolean corner = (x == 0 || x == w - 1) && (z == 0 || z == d - 1);
            this.blocks.put(min.offset(x0 + x, y, z0 + z), corner ? LIGHT : ((x + z) % 3 == 0 ? STRIPE : TRIM));
         }
      }
   }

   private void debris(CubeLayout.Room room, int count) {
      BlockPos min = room.min();

      for (int i = 0; i < count; i++) {
         if (this.r.nextInt(3) == 0) {
            Axis axis = Axis.values()[this.r.nextInt(3)];
            int u = 2 + this.r.nextInt(23);
            int v = 2 + this.r.nextInt(23);
            if (Math.abs(u - 13) > 4 || Math.abs(v - 13) > 4) {
               for (int t = 1; t < 26; t++) {
                  BlockPos p = axis == Axis.X ? min.offset(t, u, v) : (axis == Axis.Y ? min.offset(u, t, v) : min.offset(u, v, t));
                  this.blocks.put(p, t % 5 == 0 ? LIGHT : conduit(axis));
               }
            }
         } else {
            BlockPos p = min.offset(2 + this.r.nextInt(23), 2 + this.r.nextInt(23), 2 + this.r.nextInt(23));
            if (Math.abs(p.getX() - room.center().getX()) > 1 || Math.abs(p.getY() - room.center().getY()) > 1 || Math.abs(p.getZ() - room.center().getZ()) > 1
               )
             {
               this.blocks.put(p, switch (this.r.nextInt(4)) {
                  case 0 -> GREEBLE;
                  case 1 -> MACHINE;
                  case 2 -> FRAME;
                  default -> GREEBLE;
               });
            }
         }
      }
   }

   private void core() {
      BlockPos c = REACTOR;

      for (int x = -2; x <= 2; x++) {
         for (int y = -2; y <= 2; y++) {
            for (int z = -2; z <= 2; z++) {
               int m = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
               int edges = (Math.abs(x) == 2 ? 1 : 0) + (Math.abs(y) == 2 ? 1 : 0) + (Math.abs(z) == 2 ? 1 : 0);
               this.blocks.put(c.offset(x, y, z), m <= 1 ? CORE_LIT : (edges >= 2 ? FRAME : GLASS));
            }
         }
      }

      for (Direction d : Direction.values()) {
         for (int t = 3; t < 13; t++) {
            BlockPos p = c.relative(d, t);
            this.blocks.put(p, t % 4 == 0 ? LIGHT : conduit(d.getAxis()));
         }
      }

      for (int plane = 0; plane < 3; plane++) {
         double radius = 7.5 + plane * 1.6;

         for (int a = 0; a < 360; a += 3) {
            double s = Math.sin(Math.toRadians(a)) * radius;
            double co = Math.cos(Math.toRadians(a)) * radius;
            BlockPos p = plane == 0
               ? c.offset((int)Math.round(co), (int)Math.round(s), 0)
               : (plane == 1 ? c.offset((int)Math.round(co), 0, (int)Math.round(s)) : c.offset(0, (int)Math.round(co), (int)Math.round(s)));
            this.blocks.put(p, a % 30 == 0 ? LIGHT : SEAM);
         }
      }

      for (Direction d : Direction.values()) {
         BlockPos face = c.relative(d, 13);
         ArrayList<BlockPos> list = new ArrayList();

         for (int u = -2; u <= 2; u++) {
            for (int v = -2; v <= 2; v++) {
               BlockPos p = switch (d.getAxis()) {
                  case X -> face.offset(0, u, v);
                  case Y -> face.offset(u, 0, v);
                  default -> face.offset(u, v, 0);
               };
               this.blocks.put(p, (u + v) % 2 == 0 ? SEAL : STRIPE);
               list.add(p);
            }
         }

         this.seals.add(list);
      }
   }

   private void hull() {
      for (Direction d : Direction.values()) {
         for (int i = 0; i < 140; i++) {
            int u = 1 + this.r.nextInt(73);
            int v = 1 + this.r.nextInt(73);
            int w = 1 + this.r.nextInt(4);
            int h = 1 + this.r.nextInt(4);
            int depth = 1 + this.r.nextInt(2);

            for (int a = 0; a < w; a++) {
               for (int b = 0; b < h; b++) {
                  for (int k = 1; k <= depth; k++) {
                     int side = d.getAxisDirection() == AxisDirection.POSITIVE ? 78 + k : -k;

                     BlockPos p = switch (d.getAxis()) {
                        case X -> new BlockPos(side, u + a, v + b);
                        case Y -> new BlockPos(u + a, side, v + b);
                        default -> new BlockPos(u + a, v + b, side);
                     };
                     if (!this.blocks.containsKey(p) && !this.nearHatch(d, p)) {
                        LinkedHashMap var16 = this.blocks;
                        BlockState var10002;
                        if (k == depth && this.r.nextInt(9) == 0) {
                           var10002 = LIGHT;
                        } else {
                           switch (this.r.nextInt(4)) {
                              case 0:
                                 var10002 = HULL_VENT;
                                 break;
                              case 1:
                                 var10002 = HULL_PLATE;
                                 break;
                              case 2:
                                 var10002 = GREEBLE;
                                 break;
                              default:
                                 var10002 = HULL;
                           }
                        }

                        var16.put(p, var10002);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean nearHatch(Direction d, BlockPos p) {
      int axis = d.getAxis().ordinal();
      int side = d.getAxisDirection() == AxisDirection.POSITIVE ? 78 : 0;

      for (int[] h : this.hatches) {
         if (h[0] == axis && h[1] == side) {
            int a = axis == 0 ? p.getY() : p.getX();
            int b = axis == 2 ? p.getY() : p.getZ();
            if (Math.abs(a - h[2]) <= 7 && Math.abs(b - h[3]) <= 7) {
               return true;
            }
         }
      }

      return false;
   }

   public enum Role {
      PLAIN,
      ENTRANCE,
      GENERATOR,
      LOOT,
      OXYGEN,
      DRONES,
      HANGAR;
   }

   public record Room(int cx, int cy, int cz, CubeLayout.Role role) {
      public BlockPos min() {
         return new BlockPos(this.cx * 26, this.cy * 26, this.cz * 26);
      }

      public BlockPos center() {
         return new BlockPos(this.cx * 26 + 13, this.cy * 26 + 13, this.cz * 26 + 13);
      }
   }
}
