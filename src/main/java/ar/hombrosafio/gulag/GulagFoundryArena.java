package ar.hombrosafio.gulag;

import ar.hombrosafio.gulag.Gulag.Arena;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

public final class GulagFoundryArena {
   public static final int X = 8960;
   public static final int Z = 8192;
   public static final int BASE = 84;
   public static final int LEVELS = 3;
   public static final int SPACING = 8;
   public static final int RADIUS = 40;
   public static final int ROOF = 118;
   public static final int BUILD_BUDGET = 1600;
   public static final int CHANGE_BUDGET = 128;
   public static final Arena ARENA = new Arena("La fundición", 8987.5, 85.0, 8192.5, 42, "Tres alturas · plataformas y rampas");
   private static final BlockState METAL = Blocks.IRON_BLOCK.defaultBlockState();
   private static final BlockState DARK = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
   private static final int[][] CENTERS = new int[8][2];
   private static final List<GulagFoundryArena.Surface> SURFACES;
   private static final ArrayDeque<GulagFoundryArena.Change> changes;
   private static ServerLevel owner;
   private static boolean ready;
   private static boolean building;
   private static int cursor;
   private static int chunk;

   private GulagFoundryArena() {
   }

   public static int floorY(int floor) {
      return 84 + 8 * floor;
   }

   public static Vec3 padCenter(int floor, int pad) {
      return new Vec3(8960 + CENTERS[pad][0] + 0.5, floorY(floor) + 1, 8192 + CENTERS[pad][1] + 0.5);
   }

   private static boolean pad(int x, int z, int p, int size) {
      return Math.abs(x - CENTERS[p][0]) <= size && Math.abs(z - CENTERS[p][1]) <= size;
   }

   private static int[] rampCoordinates(int x, int z, int turn) {
      return switch (turn) {
         case 0 -> new int[]{x, z - 7};
         case 1 -> new int[]{z, -x - 7};
         case 2 -> new int[]{-x, -z - 7};
         default -> new int[]{-z, x - 7};
      };
   }

   private static BlockState surface(int x, int y, int z) {
      for (int f = 0; f < 2; f++) {
         for (int turn = 0; turn < 4; turn++) {
            int[] r = rampCoordinates(x, z, turn);
            int n = r[0] - 10;
            if (n >= 0 && n <= 16 && Math.abs(r[1]) <= 2) {
               int elevation = 84 + f * 8 + n / 2 + n % 2;
               if (y == elevation) {
                  return n % 2 == 0 ? METAL : (BlockState)Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
               }
            }
         }
      }

      if (y >= 84 && y <= floorY(2) && (y - 84) % 8 == 0) {
         int f = (y - 84) / 8;
         int r2 = x * x + z * z;
         boolean floor = r2 >= 625 && r2 <= 841
            || r2 >= 81 && r2 <= 144
            || Math.abs(x) <= 1 && Math.abs(z) >= 10 && Math.abs(z) <= 28
            || Math.abs(z) <= 1 && Math.abs(x) >= 10 && Math.abs(x) <= 28;

         for (int p = 0; p < 8; p++) {
            floor |= pad(x, z, p, 3);
         }

         if (!floor) {
            return null;
         }

         if (f > 0) {
            for (int turn = 0; turn < 4; turn++) {
               int[] r = rampCoordinates(x, z, turn);
               if (r[0] >= 10 && r[0] <= 25 && Math.abs(r[1]) <= 2) {
                  return null;
               }
            }
         }

         return METAL;
      } else {
         return null;
      }
   }

   private static List<GulagFoundryArena.Surface> createSurfaces() {
      ArrayList<GulagFoundryArena.Surface> result = new ArrayList();

      for (int y = 84; y <= floorY(2); y++) {
         for (int x = -33; x <= 33; x++) {
            for (int z = -33; z <= 33; z++) {
               BlockState state = surface(x, y, z);
               if (state != null) {
                  result.add(new GulagFoundryArena.Surface(new BlockPos(8960 + x, y, 8192 + z), state, Math.min(2, (y - 84) / 8)));
               }
            }
         }
      }

      return List.copyOf(result);
   }

   public static List<GulagFoundryArena.Surface> surfaces() {
      return SURFACES;
   }

   public static boolean ready(ServerLevel level) {
      if (owner != level) {
         owner = level;
         invalidate();
      }

      return ready;
   }

   public static void invalidate() {
      building = false;
      ready = false;
      chunk = 0;
      cursor = 0;
      changes.clear();
   }

   public static void prepare(ServerLevel level) {
      if (!ready(level) && !building) {
         building = true;
         chunk = 0;
         cursor = 0;
         changes.clear();
      }
   }

   private static BlockState blueprint(int x, int y, int z) {
      int r2 = x * x + z * z;
      if (r2 > 1681) {
         return Blocks.AIR.defaultBlockState();
      }

      if (y == 78) {
         return Blocks.BEDROCK.defaultBlockState();
      }

      if (y == 79) {
         return r2 <= 1156 ? Blocks.LAVA.defaultBlockState() : DARK;
      }

      if (y == 118) {
         return Math.abs(x) > 1 && Math.abs(z) > 1 && r2 < 1444 ? Blocks.GLASS.defaultBlockState() : DARK;
      }

      if (r2 >= 1521) {
         if (Math.floorMod(x, 10) == 0 || Math.floorMod(z, 10) == 0) {
            return DARK;
         } else {
            return y != 84 && y != 100 && y != 111
               ? (Blocks.GRAY_STAINED_GLASS).defaultBlockState()
               : ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(Math.floorMod(x + z, 6) < 3 ? DyeColor.YELLOW : DyeColor.BLACK)).defaultBlockState();
         }
      } else {
         if (y == 111 && r2 >= 1225) {
            return ((Block)Blocks.CUT_COPPER.waxed().pick(WeatherState.UNAFFECTED)).defaultBlockState();
         }

         if (y == 112 && r2 >= 1444) {
            return Blocks.IRON_BARS.defaultBlockState();
         }

         for (int p = 0; p < 8; p++) {
            int px = (int)Math.round(36.0 * Math.cos(p * Math.PI / 4.0));
            int pz = (int)Math.round(36.0 * Math.sin(p * Math.PI / 4.0));
            if (Math.abs(x - px) <= 1 && Math.abs(z - pz) <= 1) {
               return y % 8 == 0 ? ((Block)Blocks.CUT_COPPER.waxed().pick(WeatherState.UNAFFECTED)).defaultBlockState() : DARK;
            }

            if (x == CENTERS[p][0] && z == CENTERS[p][1] && y >= 114) {
               return y == 114 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.CHAIN.defaultBlockState();
            }
         }

         if (r2 <= 25) {
            if (r2 >= 16) {
               return Blocks.TINTED_GLASS.defaultBlockState();
            } else {
               return Math.floorMod(y, 4) == 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.MAGMA_BLOCK.defaultBlockState();
            }
         } else {
            BlockState state = surface(x, y, z);
            if (state == null) {
               return Blocks.AIR.defaultBlockState();
            }

            for (int p = 0; p < 8; p++) {
               if (y >= 84 && (y - 84) % 8 == 0 && pad(x, z, p, 3)) {
                  if (!pad(x, z, p, 2)) {
                     return ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(Math.floorMod(x + z, 2) == 0 ? DyeColor.YELLOW : DyeColor.BLACK)).defaultBlockState();
                  }

                  return x == CENTERS[p][0] && z == CENTERS[p][1] ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState();
               }
            }

            return state;
         }
      }
   }

   public static void buildTick(ServerLevel level) {
      if (!ready(level) && building) {
         int minX = 557;
         int minZ = 509;
         int width = 562 - minX + 1;
         if (chunk < width * width) {
            level.getChunk(minX + chunk % width, minZ + chunk / width);
            chunk++;
         } else {
            int side = 83;
            int bottom = 78;
            int total = side * side * (118 - bottom + 1);
            int end = Math.min(total, cursor + 1600);

            while (cursor < end) {
               int i = cursor++;
               int x = i % side - 41;
               int z = i / side % side - 41;
               int y = bottom + i / (side * side);
               BlockPos pos = new BlockPos(8960 + x, y, 8192 + z);
               BlockState target = blueprint(x, y, z);
               if (!level.getBlockState(pos).equals(target)) {
                  level.setBlock(pos, target, 2);
               }
            }

            if (cursor == total) {
               ready = true;
               building = false;
            }
         }
      }
   }

   public static int progress() {
      return ready ? 100 : Math.min(99, cursor * 100 / 282449);
   }

   public static List<Vec3> spawns() {
      ArrayList<Vec3> points = new ArrayList();

      for (int f = 0; f < 3; f++) {
         for (int p = 0; p < 8; p++) {
            for (int x = -2; x <= 2; x += 2) {
               for (int z = -2; z <= 2; z += 2) {
                  points.add(padCenter(f, p).add(x, 0.0, z));
               }
            }
         }
      }

      return points;
   }

   public static boolean outside(Vec3 p) {
      double x = p.x - 8960.0 - 0.5;
      double z = p.z - 8192.0 - 0.5;
      return x * x + z * z > 1190.25 || p.y > floorY(2) + 4;
   }

   public static int padAt(GulagFoundryArena.Surface s, int size) {
      int y = s.pos.getY();
      if (y >= 84 && (y - 84) % 8 == 0) {
         for (int p = 0; p < 8; p++) {
            if (pad(s.pos.getX() - 8960, s.pos.getZ() - 8192, p, size)) {
               return p;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   public static boolean safe(Vec3 position, Set<Integer> selected, int size) {
      for (int f = 0; f < 3; f++) {
         if (Math.abs(position.y - (floorY(f) + 1)) < 0.8) {
            for (int p = 0; p < 8; p++) {
               if (selected.contains(f * 8 + p)
                  && Math.abs(position.x - padCenter(f, p).x) <= size + 0.5
                  && Math.abs(position.z - padCenter(f, p).z) <= size + 0.5) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static double safeDistance(Vec3 position, Set<Integer> selected) {
      return selected.stream().mapToDouble(i -> position.distanceToSqr(padCenter(i / 8, i % 8))).min().orElse(10000.0);
   }

   public static void paint(Set<Integer> selected, int size, boolean warning, boolean melt) {
      if (!changes.isEmpty()) {
         throw new IllegalStateException("La fundición todavía está cambiando el suelo.");
      }

      for (GulagFoundryArena.Surface s : SURFACES) {
         int pad = padAt(s, size);
         boolean safe = pad >= 0 && selected.contains(s.floor * 8 + pad);
         BlockState target;
         if (safe) {
            target = (Blocks.LIME_CONCRETE).defaultBlockState();
         } else if (melt) {
            target = Blocks.AIR.defaultBlockState();
         } else if (warning && s.state.is(Blocks.SMOOTH_STONE_SLAB)) {
            target = s.state;
         } else if (warning) {
            target = ((Block)ar.hombrosafio.compat.P.CONCRETE.pick(Math.floorMod(s.pos.getX() + s.pos.getZ(), 2) == 0 ? DyeColor.ORANGE : DyeColor.YELLOW)).defaultBlockState();
         } else {
            target = blueprint(s.pos.getX() - 8960, s.pos.getY(), s.pos.getZ() - 8192);
         }

         changes.addLast(new GulagFoundryArena.Change(s.pos, target));
      }
   }

   public static void changeTick(ServerLevel level) {
      for (int i = 0; i < 128 && !changes.isEmpty(); i++) {
         GulagFoundryArena.Change c = (GulagFoundryArena.Change)changes.removeFirst();
         if (!level.getBlockState(c.pos).equals(c.state)) {
            level.setBlock(c.pos, c.state, 2);
         }
      }
   }

   public static boolean idle() {
      return changes.isEmpty();
   }

   static {
      for (int i = 0; i < 8; i++) {
         CENTERS[i][0] = (int)Math.round(27.0 * Math.cos(i * Math.PI / 4.0));
         CENTERS[i][1] = (int)Math.round(27.0 * Math.sin(i * Math.PI / 4.0));
      }

      SURFACES = createSurfaces();
      changes = new ArrayDeque();
   }

   private record Change(BlockPos pos, BlockState state) {
   }

   public record Surface(BlockPos pos, BlockState state, int floor) {
   }
}
