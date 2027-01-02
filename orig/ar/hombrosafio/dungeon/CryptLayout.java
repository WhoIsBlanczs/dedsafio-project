package ar.hombrosafio.dungeon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class CryptLayout {
   public static final int SIZE = 161;
   public static final int HEIGHT = 61;
   public static final int STEP = 20;
   public static final int ROOMS = 27;
   public static final int CURRENT_VERSION = 2;
   private final long seed;
   private final int version;
   public final List<CryptLayout.Room> rooms = new ArrayList();
   public final List<CryptLayout.Edge> edges = new ArrayList();
   public final List<CryptLayout.Spawn> spawns = new ArrayList();
   private final Set<Long> joined = new HashSet();

   public CryptLayout(long seed) {
      this(seed, 2);
   }

   public CryptLayout(long seed, int version) {
      this.seed = seed;
      this.version = version;
      Random random = new Random(seed);

      for (int floor = 0; floor < 3; floor++) {
         for (int cell = 0; cell < 9; cell++) {
            int oldStyle = random.nextInt(4);
            int style = version == 0 ? oldStyle : Math.floorMod(cell + floor * 2 + (int)mix(seed + floor * 9127L), 6);
            this.rooms
               .add(
                  new CryptLayout.Room(
                     floor * 9 + cell, floor, 32 + 48 * (cell % 3), 32 + 48 * (cell / 3), style, floor == 2 && cell == 8, floor == 0 && cell == 1, cell == 0
                  )
               );
         }

         HashSet<Integer> seen = new HashSet();
         ArrayDeque<Integer> stack = new ArrayDeque();
         seen.add(0);
         stack.push(0);

         while (!stack.isEmpty()) {
            int cell = (Integer)stack.peek();
            ArrayList<Integer> next = new ArrayList();

            for (int n : neighbors(cell)) {
               if (!seen.contains(n)) {
                  next.add(n);
               }
            }

            if (next.isEmpty()) {
               stack.pop();
            } else {
               int n = (Integer)next.get(random.nextInt(next.size()));
               this.connect(floor * 9 + cell, floor * 9 + n);
               seen.add(n);
               stack.push(n);
            }
         }

         for (int cell = 0; cell < 9; cell++) {
            for (int n : neighbors(cell)) {
               if (n > cell && random.nextInt(4) == 0) {
                  this.connect(floor * 9 + cell, floor * 9 + n);
               }
            }
         }
      }

      for (CryptLayout.Room room : this.rooms) {
         if (!room.entrance && !room.stairs) {
            if (room.boss) {
               this.spawn(room, 0, "guardian", 0, 0, 0);
               this.spawn(room, 1, "guard", -8, 0, -5);
               this.spawn(room, 2, "guard", 8, 0, -5);
               if (version >= 2) {
                  this.reinforcements(room);
               }
            } else {
               this.spawn(room, 0, "guard", -6, 0, 2);
               this.spawn(room, 1, room.floor == 2 ? "cantor" : "scarab", 5, 0, 6);
               if (room.floor > 0) {
                  this.spawn(room, 2, "archer", 11, 4, -11);
               }

               if (version >= 2) {
                  this.reinforcements(room);
               }
            }
         }
      }
   }

   private void reinforcements(CryptLayout.Room room) {
      this.spawn(room, 3, "scarab", -10, 0, 0);
      this.spawn(room, 4, "archer", 0, 0, -10);
      this.spawn(room, 5, "guard", 0, 0, 10);
      if (room.floor() == 2) {
         this.spawn(room, 6, room.boss() ? "scarab" : "cantor", 10, 0, 0);
      }
   }

   private void spawn(CryptLayout.Room r, int slot, String role, int dx, int dy, int dz) {
      this.spawns.add(new CryptLayout.Spawn(r.id, slot, role, r.x + dx, r.floor * 20 + 1 + dy, r.z + dz));
   }

   private static List<Integer> neighbors(int cell) {
      ArrayList<Integer> n = new ArrayList();
      int x = cell % 3;
      int z = cell / 3;
      if (x > 0) {
         n.add(cell - 1);
      }

      if (x < 2) {
         n.add(cell + 1);
      }

      if (z > 0) {
         n.add(cell - 3);
      }

      if (z < 2) {
         n.add(cell + 3);
      }

      return n;
   }

   private static long key(int a, int b) {
      return Math.min(a, b) * 32L + Math.max(a, b);
   }

   private void connect(int a, int b) {
      if (this.joined.add(key(a, b))) {
         this.edges.add(new CryptLayout.Edge(a, b));
      }
   }

   public boolean connected() {
      HashSet<Integer> seen = new HashSet();
      ArrayDeque<Integer> queue = new ArrayDeque();
      seen.add(1);
      queue.add(1);

      while (!queue.isEmpty()) {
         int a = (Integer)queue.remove();
         ArrayList<Integer> next = new ArrayList();

         for (CryptLayout.Edge e : this.edges) {
            if (e.a == a) {
               next.add(e.b);
            }

            if (e.b == a) {
               next.add(e.a);
            }
         }

         if (a == 0) {
            next.add(9);
         }

         if (a == 9) {
            next.add(0);
            next.add(18);
         }

         if (a == 18) {
            next.add(9);
         }

         for (int b : next) {
            if (seen.add(b)) {
               queue.add(b);
            }
         }
      }

      return seen.size() == 27;
   }

   public BlockState block(int x, int y, int z) {
      if (x >= 0 && z >= 0 && x < 161 && z < 161 && y >= 0 && y < 61) {
         long hash = mix(this.seed + x * 734287L + y * 9127L + z * 19349663L);
         Block masonry = Math.floorMod(hash, 11) == 0
            ? Blocks.CRACKED_DEEPSLATE_BRICKS
            : (Math.floorMod(hash, 17) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.DEEPSLATE_BRICKS);
         if (y == 0 && this.version == 0) {
            return floor(x, z);
         }

         if (y == 60) {
            return ((x % 16 == 0 || z % 16 == 0) && x > 8 && x < 152 && z > 8 && z < 152 ? Blocks.SHROOMLIGHT : Blocks.DEEPSLATE_TILES).defaultBlockState();
         }

         if (x != 0 && z != 0 && x != 160 && z != 160) {
            int f = Math.min(2, y / 20);
            int dy = y - f * 20;

            for (int flight = 0; flight < 2; flight++) {
               int sx = flight == 0 ? 22 : 38;
               int start = 20;
               int step = z - start;
               int top = flight * 20 + step + 1;
               if (x >= sx && x <= sx + 4 && step >= 0 && step < 20) {
                  if (y >= flight * 20 + 1 && y < top) {
                     return Blocks.STONE_BRICKS.defaultBlockState();
                  }

                  if (y == top) {
                     return (BlockState)Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
                  }

                  if (y > top && y <= top + 4) {
                     return Blocks.AIR.defaultBlockState();
                  }
               }
            }

            if (dy <= 7) {
               for (CryptLayout.Edge edge : this.edges) {
                  CryptLayout.Room a = (CryptLayout.Room)this.rooms.get(edge.a);
                  if (a.floor == f) {
                     CryptLayout.Room b = (CryptLayout.Room)this.rooms.get(edge.b);
                     int cross = a.z == b.z ? Math.abs(z - a.z) : Math.abs(x - a.x);
                     boolean along = a.z == b.z
                        ? x >= Math.min(a.x, b.x) + 15 && x <= Math.max(a.x, b.x) - 15
                        : z >= Math.min(a.z, b.z) + 15 && z <= Math.max(a.z, b.z) - 15;
                     if (along && cross <= 3) {
                        return corridor(x, dy, z, cross);
                     }
                  }
               }

               if (f == 0 && z <= 17 && Math.abs(x - 80) <= 3) {
                  return corridor(x, dy, z, Math.abs(x - 80));
               }
            }

            int cx = Math.clamp((x - 8) / 48, 0, 2);
            int cz = Math.clamp((z - 8) / 48, 0, 2);
            CryptLayout.Room room = (CryptLayout.Room)this.rooms.get(f * 9 + cz * 3 + cx);
            int dx = Math.abs(x - room.x);
            int dz = Math.abs(z - room.z);
            if (dx > 18 || dz > 18) {
               if (x % 48 != 8 && x % 48 != 9 || z % 48 != 8 && z % 48 != 9) {
                  return y == 0 ? floor(x, z) : Blocks.AIR.defaultBlockState();
               } else {
                  return Blocks.POLISHED_BASALT.defaultBlockState();
               }
            } else {
               if (dy == 0) {
                  return this.version == 0 ? floor(x, z) : CryptDecorations.floor(room, x - room.x, z - room.z);
               }

               if (dy == 18) {
                  return (x % 8 != 0 && z % 8 != 0 ? Blocks.DEEPSLATE_TILES : Blocks.DARK_OAK_LOG).defaultBlockState();
               }

               if (dy > 18) {
                  return Blocks.AIR.defaultBlockState();
               }

               if (dx == 18 || dz == 18) {
                  int along = dx == 18 ? z : x;
                  if (this.version > 0) {
                     BlockState detail = CryptDecorations.wall(room, x - room.x, dy, z - room.z);
                     if (detail != null) {
                        return detail;
                     }
                  }

                  return (Math.floorMod(along, 8) == 0 ? Blocks.BONE_BLOCK : (dy != 3 && dy != 15 ? masonry : Blocks.CHISELED_STONE_BRICKS))
                     .defaultBlockState();
               } else {
                  if (dx == 12 && dz == 12) {
                     return (dy != 3 && dy != 13 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.GILDED_BLACKSTONE).defaultBlockState();
                  }

                  if (dx == 8 && dz == 8 && dy == 14) {
                     return Blocks.SHROOMLIGHT.defaultBlockState();
                  }

                  if (dx == 8 && dz == 8 && dy > 14) {
                     return Blocks.IRON_CHAIN.defaultBlockState();
                  }

                  if (!room.stairs && !room.entrance) {
                     if (this.version == 0 && x >= room.x - 13 && x <= room.x - 10 && z >= room.z + 6 && z <= room.z + 11 && dy <= 2) {
                        return (dy == 1 ? Blocks.BONE_BLOCK : Blocks.SMOOTH_STONE_SLAB).defaultBlockState();
                     }

                     if (room.floor > 0 && !room.boss && x >= room.x + 9 && x <= room.x + 14 && z >= room.z - 14 && z <= room.z - 8 && dy == 4) {
                        return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                     }

                     if (room.floor > 0 && !room.boss && x >= room.x + 10 && x <= room.x + 12 && z >= room.z - 7 && z <= room.z - 4) {
                        int top = -(z - room.z) - 3;
                        if (dy < top) {
                           return Blocks.STONE_BRICKS.defaultBlockState();
                        }

                        if (dy == top) {
                           return (BlockState)Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
                        }
                     }
                  }

                  if (this.version >= 2) {
                     BlockState detail = CryptFurnishings.interior(room, x - room.x, dy, z - room.z, mix(this.seed + room.id * 734287L));
                     if (detail != null) {
                        return detail;
                     }
                  }

                  if (this.version > 0) {
                     BlockState detail = CryptDecorations.interior(room, x - room.x, dy, z - room.z, mix(this.seed + room.id * 734287L));
                     if (detail != null) {
                        return detail;
                     }
                  }

                  return Blocks.AIR.defaultBlockState();
               }
            }
         } else if (z != 0 || Math.abs(x - 80) >= 3 || y >= 8) {
            int along = x != 0 && x != 160 ? x : z;
            if (along % 16 < 2) {
               return (y % 20 < 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.BONE_BLOCK).defaultBlockState();
            } else {
               return y % 20 >= 7 && y % 20 <= 12 && along % 16 >= 5 && along % 16 <= 10
                  ? ((Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE)).defaultBlockState()
                  : masonry.defaultBlockState();
            }
         } else {
            return (x == 80 || x == 81) && (y == 1 || y == 2)
               ? (BlockState)((BlockState)((BlockState)Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH))
                     .setValue(DoorBlock.HALF, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER))
                  .setValue(DoorBlock.HINGE, x == 80 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT)
               : (y >= 4 ? (Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE) : Blocks.CHISELED_STONE_BRICKS).defaultBlockState();
         }
      } else {
         return Blocks.AIR.defaultBlockState();
      }
   }

   private static BlockState corridor(int x, int y, int z, int cross) {
      return y == 0
         ? floor(x, z)
         : (
            y != 7 && cross != 3
               ? Blocks.AIR.defaultBlockState()
               : (y == 4 && Math.floorMod(x + z, 8) == 0 ? Blocks.SHROOMLIGHT : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState()
         );
   }

   private static BlockState floor(int x, int z) {
      return Math.floorMod(x, 8) == 0 && Math.floorMod(z, 8) == 0
         ? Blocks.SHROOMLIGHT.defaultBlockState()
         : ((x + z) % 4 == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
   }

   private static long mix(long n) {
      n = (n ^ n >>> 30) * -4658895280553007687L;
      n = (n ^ n >>> 27) * -7723592293110705685L;
      return n ^ n >>> 31;
   }

   public record Edge(int a, int b) {
   }

   public record Room(int id, int floor, int x, int z, int style, boolean boss, boolean entrance, boolean stairs) {
      public BlockPos chest() {
         return new BlockPos(this.x + 9, this.floor * 20 + 1, this.z + 9);
      }
   }

   public record Spawn(int room, int slot, String role, int x, int y, int z) {
   }
}
