package ar.hombrosafio;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class RefugeStructure {
   public static final int MIN_X = -44;
   public static final int MAX_X = 44;
   public static final int MIN_Z = -4;
   public static final int MAX_Z = 114;
   public static final int MAX_Y = 43;
   public static final int WIDTH = 89;
   public static final int DEPTH = 119;
   public static final int TOTAL = 466004;

   static BlockPos gate(BlockPos origin) {
      return origin.offset(-9, 5, 12);
   }

   static AABB interior(BlockPos origin) {
      return new AABB(origin.getX() - 37, origin.getY() + 5, origin.getZ() + 14, origin.getX() + 38, origin.getY() + 29, origin.getZ() + 108);
   }

   static AABB legacyInterior(BlockPos origin) {
      return new AABB(origin.getX() - 29, origin.getY() + 5, origin.getZ() + 14, origin.getX() + 30, origin.getY() + 29, origin.getZ() + 84);
   }

   static BlockPos position(BlockPos origin, int index) {
      int x = index % 89 + -44;
      int z = index / 89 % 119 + -4;
      int y = index / 10591;
      return origin.offset(x, y, z);
   }

   static BlockState cell(int x, int y, int z) {
      BlockState stone = RefugeBlocks.STONE.defaultBlockState();
      BlockState trim = RefugeBlocks.TRIM.defaultBlockState();
      BlockState dark = RefugeBlocks.DARK.defaultBlockState();
      BlockState pillar = RefugeBlocks.PILLAR.defaultBlockState();
      BlockState brick = RefugeBlocks.BRICKS.defaultBlockState();
      BlockState light = RefugeBlocks.LIGHT.defaultBlockState();
      if (z >= 7 && z <= 112 && Math.abs(x) <= 43 && y <= 2) {
         return y == 2 ? trim : brick;
      }

      if (z >= 7 && z <= 111 && Math.abs(x) <= 42 && y <= 4) {
         if (y != 4) {
            return brick;
         }

         if (Math.abs(x) <= 35 && z >= 15 && z <= 106 && Math.floorMod(x, 12) == 0 && Math.floorMod(z - 16, 12) == 0) {
            return light;
         }

         if (Math.abs(x) != 42 && z != 7 && z != 111) {
            if ((Math.abs(x) == 35 || Math.abs(x) == 36) && z >= 15 && z <= 106) {
               return trim;
            } else {
               return (x + z & 7) == 0 ? trim : stone;
            }
         } else {
            return dark;
         }
      } else {
         if (z >= 0 && z < 7 && Math.abs(x) <= 38 && y <= Math.min(4, z / 2)) {
            return trim;
         }

         boolean wall = Math.abs(x) >= 38 && Math.abs(x) <= 39 && z >= 12 && z <= 109 || (z == 12 || z == 13 || z == 108 || z == 109) && Math.abs(x) <= 39;
         boolean aperture = (z == 12 || z == 13) && x >= -8 && x <= 7 && y >= 5 && y <= 22;
         if (x == -9 && z == 12 && y == 5) {
            return RefugeBlocks.GATE.defaultBlockState();
         }

         if (!wall || y < 5 || y > 28 || aperture) {
            int columnX = Integer.MAX_VALUE;
            int columnZ = Integer.MAX_VALUE;
            if (z >= 5 && z <= 9) {
               for (int cx : new int[]{-36, -28, -20, -12, 11, 19, 27, 35}) {
                  if (Math.abs(x - cx) <= 2) {
                     columnX = x - cx;
                     columnZ = z - 7;
                     break;
                  }
               }
            }

            if (Math.abs(x) >= 39 && Math.abs(x) <= 43 && z >= 16 && z <= 104) {
               int cz = 18 + Math.round((z - 18) / 12.0F) * 12;
               if (Math.abs(z - cz) <= 2) {
                  columnX = x - (x < 0 ? -41 : 41);
                  columnZ = z - cz;
               }
            }

            if (columnX != Integer.MAX_VALUE && y >= 5 && y <= 28) {
               if (y <= 6 || y >= 26) {
                  return trim;
               }

               if (Math.abs(columnX) <= 1 && Math.abs(columnZ) <= 1 && (columnX == 0 || columnZ == 0)) {
                  return pillar;
               }
            }

            if (y < 29 || y > 31 || z < 5 || z > 112 || Math.abs(x) > 43) {
               int pediment = 32 + (40 - Math.abs(x)) * 10 / 40;
               if (Math.abs(x) <= 40 && (z >= 5 && z <= 7 || z >= 110 && z <= 112) && y >= 32 && y <= pediment) {
                  if (y == pediment || y == 32) {
                     return trim;
                  } else {
                     return (z == 5 || z == 112) && y == 35 && Math.abs(x) <= 12 && Math.abs(x) % 4 < 2 ? dark : stone;
                  }
               } else if (z >= 8 && z <= 109 && Math.abs(x) <= 40 && y == pediment) {
                  return trim;
               } else {
                  return y >= 3 && y <= 43 && Math.abs(x) <= 43 && z >= 0 && z <= 112 ? Blocks.AIR.defaultBlockState() : null;
               }
            } else if (y == 29 && z >= 14 && z <= 107 && Math.abs(x) <= 37) {
               return Math.floorMod(x, 8) != 0 && Math.floorMod(z, 8) != 0 ? stone : trim;
            } else {
               return y == 30 ? brick : trim;
            }
         } else if (y != 5 && y != 6 && y != 27 && y != 28) {
            if (z != 12 && z != 13 || x != -10 && x != -9 && x != 8 && x != 9 && (y != 23 || x < -10 || x > 9)) {
               if (Math.abs(x) != 38 && z != 108 || y != 21 || Math.floorMod(z, 12) != 6 && Math.floorMod(x, 12) != 0) {
                  return y % 6 == 0 ? stone : brick;
               } else {
                  return light;
               }
            } else {
               return pillar;
            }
         } else {
            return trim;
         }
      }
   }

   static void barriers(ServerLevel level, BlockPos origin, boolean closed) {
      RefugeBlocks.edit(() -> {
         for (int y = 5; y <= 22; y++) {
            for (int x = -8; x <= 7; x++) {
               for (int z = 12; z <= 13; z++) {
                  level.setBlock(origin.offset(x, y, z), closed ? RefugeBlocks.SEAL.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
               }
            }

            for (int x : new int[]{-8, 7}) {
               for (int z = 4; z <= 11; z++) {
                  level.setBlock(origin.offset(x, y, z), closed ? Blocks.AIR.defaultBlockState() : RefugeBlocks.SEAL.defaultBlockState(), 3);
               }
            }
         }
      });
   }

   private RefugeStructure() {
   }
}
