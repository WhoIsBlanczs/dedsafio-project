package ar.hombrosafio.gulag;

import ar.hombrosafio.gulag.Gulag.Arena;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class GulagFloorArena {
   public static final int X = 8448;
   public static final int Z = 8192;
   public static final int BASE = 80;
   public static final int RADIUS = 44;
   public static final int FLOORS = 5;
   public static final int SPACING = 10;
   public static final int TOP = 120;
   public static final int ROOF = 133;
   public static final int BUILD_BUDGET = 1800;
   public static final int CHANGE_BUDGET = 128;
   public static final int WARNING_TICKS = 14;
   public static final Arena ARENA = new Arena("Piso en caída", 8448.5, 125.0, 8192.5, 66, "Cinco pisos · 89 × 89");
   private static final DyeColor[] COLORS = new DyeColor[]{DyeColor.MAGENTA, DyeColor.LIGHT_BLUE, DyeColor.LIME, DyeColor.ORANGE, DyeColor.PURPLE};
   private static ServerLevel owner;
   private static int cursor;
   private static int chunk;
   private static boolean ready;
   private static boolean building;
   private static final ArrayDeque<GulagFloorArena.Tile> pending = new ArrayDeque();
   private static final Set<BlockPos> triggered = new HashSet();

   private GulagFloorArena() {
   }

   public static boolean ready(ServerLevel level) {
      if (owner != level) {
         owner = level;
         ready = false;
         building = false;
         chunk = 0;
         cursor = 0;
         pending.clear();
         triggered.clear();
      }

      return ready;
   }

   public static void prepare(ServerLevel level) {
      if (!ready(level) && !building) {
         building = true;
         chunk = 0;
         cursor = 0;
         pending.clear();
         triggered.clear();
      }
   }

   public static void invalidate() {
      ready = false;
      building = false;
      chunk = 0;
      cursor = 0;
      pending.clear();
      triggered.clear();
   }

   private static BlockState blueprint(int x, int y, int z) {
      int edge = 45;
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (y != 133) {
         if (ax != edge && az != edge) {
            if (y >= 80 && y <= 120 && (y - 80) % 10 == 0) {
               int floor = (y - 80) / 10;
               return Math.floorMod(x, 8) == 0 && Math.floorMod(z, 8) == 0
                  ? Blocks.SEA_LANTERN.defaultBlockState()
                  : ((Block)Blocks.CONCRETE.pick(Math.floorMod(Math.floorDiv(x, 3) + Math.floorDiv(z, 3), 2) == 0 ? COLORS[floor] : DyeColor.WHITE))
                     .defaultBlockState();
            } else {
               return y == 74 ? ((Block)Blocks.CONCRETE.pick(DyeColor.BLACK)).defaultBlockState() : Blocks.AIR.defaultBlockState();
            }
         } else {
            int along = ax == edge ? z : x;
            if (Math.floorMod(along, 12) == 0) {
               return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            } else {
               return Math.floorMod(y - 80, 10) == 0
                  ? ((Block)Blocks.CONCRETE.pick(COLORS[Math.min(4, Math.max(0, (y - 80) / 10))])).defaultBlockState()
                  : ((Block)Blocks.STAINED_GLASS.pick(DyeColor.GRAY)).defaultBlockState();
            }
         }
      } else {
         return Math.floorMod(x, 12) != 0 && Math.floorMod(z, 12) != 0 ? Blocks.GLASS.defaultBlockState() : Blocks.SEA_LANTERN.defaultBlockState();
      }
   }

   public static void buildTick(ServerLevel level) {
      if (!ready(level) && building) {
         int minX = 525;
         int minZ = 509;
         int width = 530 - minX + 1;
         if (chunk < width * width) {
            level.getChunk(minX + chunk % width, minZ + chunk / width);
            chunk++;
         } else {
            int side = 91;
            int bottom = 74;
            int height = 133 - bottom + 1;
            int total = side * side * height;
            int end = Math.min(total, cursor + 1800);

            while (cursor < end) {
               int i = cursor++;
               int x = i % side - 44 - 1;
               int z = i / side % side - 44 - 1;
               int y = bottom + i / (side * side);
               BlockPos pos = new BlockPos(8448 + x, y, 8192 + z);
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
      int side = 91;
      return ready ? 100 : Math.min(99, cursor * 100 / (side * side * 60));
   }

   public static boolean playable(BlockPos pos) {
      return Math.abs(pos.getX() - 8448) <= 44 && Math.abs(pos.getZ() - 8192) <= 44 && pos.getY() >= 80 && pos.getY() <= 120 && (pos.getY() - 80) % 10 == 0;
   }

   public static boolean stable(BlockPos pos) {
      return playable(pos) && !triggered.contains(pos);
   }

   public static void trigger(ServerLevel level, BlockPos pos, int clock) {
      if (playable(pos) && !level.getBlockState(pos).isAir() && triggered.add(pos.immutable())) {
         pending.addLast(new GulagFloorArena.Tile(pos.immutable(), clock + 14));
         level.setBlock(pos, ((Block)Blocks.CONCRETE.pick(DyeColor.YELLOW)).defaultBlockState(), 2);
      }
   }

   public static void collapseTick(ServerLevel level, int clock) {
      int budget = 128;

      while (budget-- > 0 && !pending.isEmpty() && ((GulagFloorArena.Tile)pending.peekFirst()).due <= clock) {
         GulagFloorArena.Tile tile = (GulagFloorArena.Tile)pending.removeFirst();
         level.setBlock(tile.pos, Blocks.AIR.defaultBlockState(), 2);
      }
   }

   public static List<Vec3> spawns() {
      ArrayList<Vec3> points = new ArrayList();

      for (int x = -36; x <= 36; x += 6) {
         for (int z = -36; z <= 36; z += 6) {
            points.add(new Vec3(8448 + x + 0.5, 121.0, 8192 + z + 0.5));
         }
      }

      return points;
   }

   public static boolean outside(Vec3 pos) {
      return Math.abs(pos.x - 8448.5) > 44.5 || Math.abs(pos.z - 8192.5) > 44.5 || pos.y > 133.0;
   }

   private record Tile(BlockPos pos, int due) {
   }
}
