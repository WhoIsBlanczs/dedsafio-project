package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.gulag.Gulag.Arena;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

public final class GulagTailArena {
   public static final int X = 8192;
   public static final int Z = 8192;
   public static final int Y = 120;
   public static final int RADIUS = 56;
   public static final int HEIGHT = 32;
   public static final Arena ARENA = new Arena("Salón Colas Locas", 8192.5, 124.0, 8192.5, 80, "Salón cerrado con pasarelas y parkour");
   private static final Block BLACK = concrete(DyeColor.BLACK);
   private static final Block BLUE = concrete(DyeColor.LIGHT_BLUE);
   private static final Block LIME = concrete(DyeColor.LIME);
   private static final Block WHITE = concrete(DyeColor.WHITE);
   private static final Block[] BALLS = new Block[]{
      concrete(DyeColor.YELLOW),
      concrete(DyeColor.MAGENTA),
      concrete(DyeColor.CYAN),
      concrete(DyeColor.LIME),
      concrete(DyeColor.ORANGE),
      concrete(DyeColor.RED),
      BLUE
   };
   private static ServerLevel owner;
   private static List<Entry<BlockPos, BlockState>> plan;
   private static int cursor;
   private static int chunk;
   private static boolean ready;

   private GulagTailArena() {
   }

   private static Block concrete(DyeColor color) {
      return (Block)ar.hombrosafio.compat.P.CONCRETE.pick(color);
   }

   private static Path marker(ServerLevel level) {
      return level.getServer().getWorldPath(LevelResource.ROOT).resolve("hombrosafio/gulag-tail-arena-v2.json");
   }

   public static boolean ready(ServerLevel level) {
      if (owner != level) {
         owner = level;
         plan = null;
         chunk = 0;
         cursor = 0;
         ready = Files.isRegularFile(marker(level), new LinkOption[0])
            && level.getBlockState(new BlockPos(8192, 120, 8192)).is(Blocks.SEA_LANTERN)
            && level.getBlockState(new BlockPos(8136, 122, 8136)).is(Blocks.POLISHED_BASALT)
            && level.getBlockState(new BlockPos(8248, 122, 8248)).is(Blocks.POLISHED_BASALT)
            && level.getBlockState(new BlockPos(8192, 152, 8192)).is(Blocks.DEEPSLATE_TILES);
      }

      return ready;
   }

   public static void prepare(ServerLevel level) {
      if (!ready(level) && plan == null) {
         LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap();
         if (Files.exists(level.getServer().getWorldPath(LevelResource.ROOT).resolve("hombrosafio/gulag-tail-arena-v1.json"), new LinkOption[0])
            || level.getBlockState(new BlockPos(8192, 120, 8192)).is(Blocks.SEA_LANTERN)) {
            box(blocks, -32, 1, -32, 32, 15, 32, Blocks.AIR);
         }

         shell(blocks);
         lowerCourse(blocks);
         gallery(blocks);
         architecture(blocks);
         sign(blocks, "COLAS", 22);
         sign(blocks, "LOCAS", 13);
         plan = new ArrayList(blocks.entrySet());
      }
   }

   private static void shell(Map<BlockPos, BlockState> blocks) {
      for (int x = -56; x <= 56; x++) {
         for (int z = -56; z <= 56; z++) {
            int ax = Math.abs(x);
            int az = Math.abs(z);
            boolean pit = ax >= 6 && ax <= 38 && az >= 6 && az <= 38 && !island(x, z);
            int hash = Math.floorMod(x * 193 + z * 71 + x * z * 11, 37);
            Block floor = pit && hash < 24 ? BALLS[hash % BALLS.length] : BLACK;
            put(blocks, x, 0, z, floor);
            put(blocks, x, 32, z, Blocks.DEEPSLATE_TILES);
            if (x == 0 && z == 0 || !deck(x, z) && Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0) {
               put(blocks, x, 0, z, Blocks.SEA_LANTERN);
            }

            if (ax == 56 || az == 56) {
               int along = ax == 56 ? z : x;
               boolean pillar = Math.floorMod(along, 14) == 0;

               for (int y = 1; y < 32; y++) {
                  Block wall = pillar ? Blocks.POLISHED_BASALT : (y != 4 && y != 26 && y != 30 ? Blocks.DEEPSLATE_BRICKS : LIME);
                  put(blocks, x, y, z, wall);
               }

               if (!pillar && Math.floorMod(along, 14) >= 3 && Math.floorMod(along, 14) <= 11) {
                  int ix = ax == 56 ? x - Integer.signum(x) : x;
                  int iz = az == 56 ? z - Integer.signum(z) : z;

                  for (int y = 7; y <= 24; y++) {
                     put(blocks, ix, y, iz, Math.floorMod(along, 3) == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.GRAY_STAINED_GLASS);
                  }
               }
            }
         }
      }
   }

   private static boolean island(int x, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      return ax >= 13 && ax <= 33 && az >= 13 && az <= 33;
   }

   private static boolean deck(int x, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      return ax <= 5 || az <= 5 || ax >= 39 && ax <= 45 || az >= 39 && az <= 45 || island(x, z);
   }

   private static void lowerCourse(Map<BlockPos, BlockState> blocks) {
      for (int x = -54; x <= 54; x++) {
         for (int z = -54; z <= 54; z++) {
            if (deck(x, z)) {
               boolean edge = !deck(x - 1, z) || !deck(x + 1, z) || !deck(x, z - 1) || !deck(x, z + 1);

               for (int y = 1; y <= 3; y++) {
                  put(blocks, x, y, z, edge ? BLUE : BLACK);
               }

               boolean nearEdge = !deck(x - 2, z) || !deck(x + 2, z) || !deck(x, z - 2) || !deck(x, z + 2);
               if (!edge && (nearEdge && Math.floorMod(x + z, 6) == 0 || Math.floorMod(x, 8) == 0 && Math.floorMod(z, 8) == 0)) {
                  put(blocks, x, 3, z, Blocks.SEA_LANTERN);
               }
            }
         }
      }

      for (int sx : new int[]{-1, 1}) {
         for (int sz : new int[]{-1, 1}) {
            if (sx != sz) {
               box(blocks, sx * 16, 4, sz * 21, sx * 18, 9, sz * 25, Blocks.SMOOTH_SANDSTONE);
               box(blocks, sx * 28, 4, sz * 21, sx * 30, 9, sz * 25, Blocks.SMOOTH_SANDSTONE);
               box(blocks, sx * 16, 10, sz * 21, sx * 30, 10, sz * 25, Blocks.SMOOTH_QUARTZ);

               for (int step = 0; step < 7; step++) {
                  box(blocks, sx * 16, 4, sz * (14 + step), sx * 18, 4 + step, sz * (14 + step), Blocks.SMOOTH_SANDSTONE);
                  box(blocks, sx * 28, 4, sz * (32 - step), sx * 30, 4 + step, sz * (32 - step), Blocks.SMOOTH_SANDSTONE);
               }
            } else {
               for (int dx = -6; dx <= 6; dx++) {
                  for (int dz = -6; dz <= 6; dz++) {
                     int distance = Math.abs(dx) + Math.abs(dz);
                     if (distance <= 8) {
                        int top = 4 + Math.max(0, 4 - distance / 2);

                        for (int y = 4; y <= top; y++) {
                           put(blocks, sx * 23 + dx, y, sz * 23 + dz, y == top ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE);
                        }
                     }
                  }
               }
            }

            for (int i = 0; i < 3; i++) {
               int px = sx * (14 + i * 6);
               int pz = sz * (29 - i * 6);
               int top = 4 + i;
               box(blocks, px - 1, 4, pz - 1, px + 1, top, pz + 1, Blocks.SMOOTH_QUARTZ);

               for (int step = 1; step <= i; step++) {
                  box(blocks, px + sx * (i + 2 - step), 4, pz - 1, px + sx * (i + 2 - step), 3 + step, pz + 1, Blocks.SMOOTH_QUARTZ);
               }
            }

            for (int i = 0; i < 3; i++) {
               int px = sx * (7 + i * 2);
               int pz = sz * 20;
               int top = 2 + i % 2;
               box(blocks, px, 1, pz - 1, px + 1, top, pz + 1, i == 1 ? LIME : BLUE);
               box(blocks, pz - 1, 1, px, pz + 1, top, px + 1, i == 1 ? LIME : BLUE);
            }

            for (int step = 0; step < 3; step++) {
               box(blocks, sx * 15 - 1, 1, sz * (33 + step), sx * 15 + 1, 3 - step, sz * (33 + step), LIME);
               box(blocks, sx * (33 + step), 1, sz * 15 - 1, sx * (33 + step), 3 - step, sz * 15 + 1, LIME);
            }

            put(blocks, sx * 7, 1, sz * 7, BLUE);

            for (int step = 0; step < 3; step++) {
               box(blocks, sx * (6 + step), 1, sz * 9 - 1, sx * (6 + step), 3 - step, sz * 9 + 1, BLUE);
               box(blocks, sz * 9 - 1, 1, sx * (6 + step), sz * 9 + 1, 3 - step, sx * (6 + step), BLUE);
            }
         }
      }

      for (int side : new int[]{-1, 1}) {
         for (int offset : new int[]{-36, -12, 12, 36}) {
            for (int step = 0; step < 3; step++) {
               int distance = 46 + step;
               box(blocks, side * distance, 1, offset - 1, side * distance, 3 - step, offset + 1, BLUE);
               box(blocks, offset - 1, 1, side * distance, offset + 1, 3 - step, side * distance, BLUE);
            }
         }
      }
   }

   private static void gallery(Map<BlockPos, BlockState> blocks) {
      for (int x = -54; x <= 54; x++) {
         for (int z = -54; z <= 54; z++) {
            int ax = Math.abs(x);
            int az = Math.abs(z);
            boolean ring = ax >= 48 || az >= 48;
            boolean bridge = ax <= 2 || az <= 2;
            if (ring || bridge) {
               boolean edge = ring && (ax == 48 && az < 48 || az == 48 && ax < 48) || bridge && (ax == 2 && az < 48 || az == 2 && ax < 48);
               put(blocks, x, 12, z, edge ? LIME : BLACK);
               boolean entrance = ax == 48 && (az <= 1 || Math.abs(az - 30) <= 1) || az == 48 && (ax <= 1 || Math.abs(ax - 30) <= 1);
               if (edge && !entrance) {
                  put(blocks, x, 13, z, LIME);
               }

               if (Math.floorMod(x, 12) == 0 && Math.floorMod(z, 12) == 0) {
                  put(blocks, x, 12, z, Blocks.SEA_LANTERN);
               }

               if (ax == 1 && Math.floorMod(z, 8) == 0 || az == 1 && Math.floorMod(x, 8) == 0) {
                  put(blocks, x, 12, z, Blocks.SEA_LANTERN);
               }
            }
         }
      }

      for (int side : new int[]{-1, 1}) {
         for (int offset : new int[]{-30, 30}) {
            for (int step = 0; step < 9; step++) {
               int distance = 39 + step;
               int top = 4 + step;
               box(blocks, side * distance, 1, offset - 1, side * distance, top, offset + 1, LIME);
               box(blocks, offset - 1, 1, side * distance, offset + 1, top, side * distance, LIME);
            }
         }
      }
   }

   private static void architecture(Map<BlockPos, BlockState> blocks) {
      for (int side : new int[]{-1, 1}) {
         for (int along = -48; along <= 48; along += 24) {
            column(blocks, side * 52, along);
            if (Math.abs(along) != 48) {
               column(blocks, along, side * 52);
            }
         }
      }

      for (int beam = -48; beam <= 48; beam += 24) {
         box(blocks, beam - 1, 29, -55, beam + 1, 30, 55, Blocks.POLISHED_BASALT);
         box(blocks, -55, 29, beam - 1, 55, 30, beam + 1, Blocks.POLISHED_BASALT);
         box(blocks, beam - 1, 28, -55, beam + 1, 28, 55, LIME);
         box(blocks, -55, 28, beam - 1, 55, 28, beam + 1, LIME);
      }

      for (int x = -36; x <= 36; x += 24) {
         for (int z = -36; z <= 36; z += 24) {
            box(blocks, x - 2, 25, z - 1, x + 2, 25, z + 1, LIME);
            box(blocks, x - 1, 24, z - 1, x + 1, 24, z + 1, Blocks.SEA_LANTERN);

            for (int y = 26; y < 32; y++) {
               put(blocks, x, y, z, Blocks.IRON_BARS);
            }
         }
      }

      for (int side : new int[]{-1, 1}) {
         for (int offset = -28; offset <= 28; offset += 28) {
            for (int y = 5; y <= 10; y++) {
               put(blocks, side * 54, y, offset - 4, LIME);
               put(blocks, side * 54, y, offset + 4, LIME);
               put(blocks, offset - 4, y, side * 54, LIME);
               put(blocks, offset + 4, y, side * 54, LIME);
            }

            box(blocks, side * 54, 10, offset - 4, side * 54, 10, offset + 4, LIME);
            box(blocks, offset - 4, 10, side * 54, offset + 4, 10, side * 54, LIME);
            put(blocks, side * 54, 8, offset, Blocks.SEA_LANTERN);
            put(blocks, offset, 8, side * 54, Blocks.SEA_LANTERN);
         }
      }
   }

   private static void column(Map<BlockPos, BlockState> blocks, int x, int z) {
      for (int y = 1; y < 32; y++) {
         box(blocks, x - 1, y, z - 1, x + 1, y, z + 1, y != 5 && y != 13 && y != 26 && y != 31 ? Blocks.POLISHED_BASALT : LIME);
      }

      box(blocks, x - 2, 3, z - 2, x + 2, 4, z + 2, LIME);

      for (int dx : new int[]{-2, 2}) {
         for (int dz : new int[]{-2, 2}) {
            put(blocks, x + dx, 6, z + dz, Blocks.SEA_LANTERN);
         }
      }
   }

   private static void sign(Map<BlockPos, BlockState> blocks, String word, int bottom) {
      Map<Character, String[]> glyphs = Map.of(
         'C',
         new String[]{"01110", "11001", "10000", "10000", "10000", "11001", "01110"},
         'O',
         new String[]{"01110", "11011", "10001", "10001", "10001", "11011", "01110"},
         'L',
         new String[]{"10000", "10000", "10000", "10000", "10000", "10000", "11111"},
         'A',
         new String[]{"01110", "11011", "10001", "11111", "10001", "10001", "10001"},
         'S',
         new String[]{"01111", "11000", "10000", "01110", "00001", "00011", "11110"}
      );
      int start = -(word.length() * 6 - 1) / 2;
      box(blocks, start - 2, bottom - 1, -55, -start + 2, bottom + 7, -55, BLACK);

      for (int i = 0; i < word.length(); i++) {
         for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 5; x++) {
               if (((String[])glyphs.get(word.charAt(i)))[y].charAt(x) == '1') {
                  put(blocks, start + i * 6 + x, bottom + 6 - y, -54, WHITE);
               }
            }
         }
      }

      for (int x = start - 2; x <= -start + 2; x++) {
         put(blocks, x, bottom - 1, -54, LIME);
         put(blocks, x, bottom + 7, -54, LIME);
         if (Math.floorMod(x, 6) == 0) {
            put(blocks, x, bottom - 2, -54, Blocks.SEA_LANTERN);
            put(blocks, x, bottom + 8, -54, Blocks.SEA_LANTERN);
         }
      }
   }

   private static void box(Map<BlockPos, BlockState> blocks, int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
      for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
         for (int y = y1; y <= y2; y++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
               put(blocks, x, y, z, block);
            }
         }
      }
   }

   private static void put(Map<BlockPos, BlockState> blocks, int x, int y, int z, Block block) {
      blocks.put(new BlockPos(8192 + x, 120 + y, 8192 + z), block.defaultBlockState());
   }

   public static void tick(ServerLevel level) {
      if (!ready(level) && plan != null) {
         int minX = 508;
         int minZ = 508;
         int width = 515 - minX + 1;

         for (int n = 0; n < 2 && chunk < width * width; chunk++) {
            level.getChunk(minX + chunk % width, minZ + chunk / width);
            n++;
         }

         if (chunk >= width * width) {
            int end = Math.min(cursor + 700, plan.size());

            while (cursor < end) {
               Entry<BlockPos, BlockState> e = (Entry<BlockPos, BlockState>)plan.get(cursor++);
               if (!level.getBlockState((BlockPos)e.getKey()).equals(e.getValue())) {
                  level.setBlock((BlockPos)e.getKey(), (BlockState)e.getValue(), 2);
               }
            }

            if (cursor == plan.size()) {
               try {
                  Files.createDirectories(marker(level).getParent(), new FileAttribute[0]);
                  Files.writeString(marker(level), "{\"version\":2,\"center\":[8192,124,8192],\"radius\":56,\"height\":32}", new OpenOption[0]);
                  ready = true;
                  plan = null;
               } catch (IOException e) {
                  plan = null;
                  chunk = 0;
                  cursor = 0;
                  throw new IllegalStateException("No se pudo guardar el salón del gulag", e);
               }
            }
         }
      }
   }

   public static List<Vec3> spawns(ServerLevel level) {
      ArrayList<Vec3> points = new ArrayList();

      for (int x = -48; x <= 48; x += 6) {
         for (int z = -48; z <= 48; z += 6) {
            for (int y = 16; y >= 1; y--) {
               BlockPos p = new BlockPos(8192 + x, 120 + y, 8192 + z);
               if (P.isSolidRender(level.getBlockState(p.below())) && level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()) {
                  points.add(Vec3.atBottomCenterOf(p));
                  break;
               }
            }
         }
      }

      if (points.isEmpty()) {
         throw new IllegalStateException("El salón del gulag no tiene lugares de aparición seguros.");
      } else {
         return points;
      }
   }

   public static boolean contains(Vec3 p) {
      return Math.abs(p.x - 8192.5) < 55.0 && Math.abs(p.z - 8192.5) < 55.0 && p.y >= 121.0 && p.y < 151.0;
   }
}
