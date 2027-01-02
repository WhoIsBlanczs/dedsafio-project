package ar.hombrosafio.dungeon;

import ar.hombrosafio.dungeon.CryptLayout.Room;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

final class CryptFurnishings {
   private CryptFurnishings() {
   }

   private static BlockState b(Block block) {
      return block.defaultBlockState();
   }

   private static boolean in(int a, int min, int max) {
      return a >= min && a <= max;
   }

   static BlockState interior(Room room, int x, int y, int z, long variation) {
      if (!room.stairs() && !room.entrance()) {
         if (Math.abs(x - 9) <= 2 && Math.abs(z - 9) <= 2 && y <= 4) {
            return null;
         }

         if (Math.abs(x + 6) <= 2 && Math.abs(z - 2) <= 2 && y <= 4) {
            return null;
         }

         if (Math.abs(x - 5) <= 2 && Math.abs(z - 6) <= 2 && y <= 4) {
            return null;
         }

         if (room.floor() > 0 && !room.boss() && in(x, 8, 15) && in(z, -15, -3)) {
            return null;
         }

         int turns = (int)(variation & 3L);

         for (int n = 0; n < turns; n++) {
            int t = x;
            x = -z;
            z = t;
         }

         int ax = Math.abs(x);
         int az = Math.abs(z);
         if ((az != 5 || ax > 6 || y != 9) && (az != 5 || ax != 6 || !in(y, 1, 8))) {
            if (ax > 2 && az > 2) {
               BlockState detail;
               if (room.boss()) {
                  detail = guardian(x, y, z);
               } else {
                  detail = switch (room.style()) {
                     case 0 -> ossuary(x, y, z);
                     case 1 -> shrine(x, y, z);
                     case 2 -> dig(x, y, z, variation);
                     case 3 -> archive(x, y, z);
                     case 4 -> nest(x, y, z, variation);
                     default -> armory(x, y, z);
                  };
               }

               if (detail == null) {
                  if (ax == 4 && in(az, 9, 14) && y == 1) {
                     detail = b(room.style() == 4 ? Blocks.MOSSY_COBBLESTONE : Blocks.POLISHED_TUFF);
                  }

                  if (ax == 4 && (az == 9 || az == 14) && y == 2) {
                     detail = b(Blocks.CHISELED_STONE_BRICKS);
                  }

                  if (ax >= 14 && az >= 14 && y <= 1 + Math.floorMod(x * 31L + z * 17L + variation, 3)) {
                     detail = b(room.style() == 2 ? Blocks.TUFF : (room.style() == 4 ? Blocks.MANGROVE_ROOTS : Blocks.CRACKED_DEEPSLATE_BRICKS));
                  }

                  if (ax == 16 && (az == 6 || az == 12) && y <= 12) {
                     detail = b(y == 11 ? Blocks.SHROOMLIGHT : Blocks.CHISELED_DEEPSLATE);
                  }
               }

               BlockState var12;
               if (detail == null) {
                  var12 = null;
               } else {
                  var12 = detail.rotate(switch (turns) {
                     case 1 -> Rotation.COUNTERCLOCKWISE_90;
                     case 2 -> Rotation.CLOCKWISE_180;
                     case 3 -> Rotation.CLOCKWISE_90;
                     default -> Rotation.NONE;
                  });
               }

               return var12;
            } else {
               return null;
            }
         } else {
            return b(room.style() == 4 ? Blocks.MANGROVE_ROOTS : (room.style() == 2 ? Blocks.DARK_OAK_LOG : Blocks.CHISELED_TUFF_BRICKS));
         }
      } else {
         return null;
      }
   }

   private static BlockState ossuary(int x, int y, int z) {
      int dx = Math.abs(x + 7);
      int dz = Math.abs(z + 9);
      if (dx <= 2 && dz <= 5 && y <= 3) {
         return b(y == 3 ? Blocks.BONE_BLOCK : Blocks.CHISELED_TUFF_BRICKS);
      } else if (dx == 0 && dz <= 3 && y == 4) {
         return b(Blocks.CHISELED_STONE_BRICKS);
      } else if (x == 9 && z == -6 && y <= 6) {
         return b(y == 5 ? Blocks.BONE_BLOCK : Blocks.POLISHED_BASALT);
      } else if (in(x, 7, 11) && z == -6 && y == 4) {
         return b(Blocks.BONE_BLOCK);
      } else {
         return x == 9 && z == -7 && y == 5 ? b((Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE)) : null;
      }
   }

   private static BlockState shrine(int x, int y, int z) {
      int d = Math.max(Math.abs(x + 8), Math.abs(z + 8));
      if (d <= 4 && y == 1) {
         return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
      } else if (d <= 2 && y == 2) {
         return b(Blocks.CHISELED_POLISHED_BLACKSTONE);
      } else if (d == 0 && in(y, 3, 7)) {
         return b(y == 4 ? Blocks.SHROOMLIGHT : (Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE));
      } else if (d == 1 && in(y, 3, 5)) {
         return b(y == 3 ? Blocks.CHISELED_DEEPSLATE : (Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE));
      } else {
         return x == 6 && z == 12 && y <= 5 ? b(y == 5 ? Blocks.SHROOMLIGHT : Blocks.CHISELED_POLISHED_BLACKSTONE) : null;
      }
   }

   private static BlockState dig(int x, int y, int z, long variation) {
      if (in(x, -10, -4) && in(z, -12, -6)) {
         int top = 1 + Math.floorMod(x * 17L + z * 7L + variation, 3);
         if (y <= top) {
            return b((x + z + y) % 4 == 0 ? (Block)Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE) : Blocks.TUFF);
         }
      }

      if ((x == -11 || x == -4) && z == 8 && y <= 7) {
         return b(Blocks.STRIPPED_DARK_OAK_LOG);
      } else if (in(x, -11, -4) && z == 8 && y == 7) {
         return b(Blocks.DARK_OAK_LOG);
      } else if (x == -7 && in(z, 5, 11) && y == 1) {
         return b(Blocks.DARK_OAK_PLANKS);
      } else if (x == -7 && in(z, 5, 11) && y == 2) {
         return b(Blocks.RAIL);
      } else {
         return x == -10 && z == 7 && y <= 2 ? b(Blocks.CRAFTING_TABLE) : null;
      }
   }

   private static BlockState archive(int x, int y, int z) {
      if (in(x, -10, -5) && in(z, -11, -9) && y <= 2) {
         return b(y == 1 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_OAK_PLANKS);
      } else if (x == -8 && z == -10 && y == 3) {
         return b(Blocks.LECTERN);
      } else if ((x == -10 || x == -5) && z == -10 && y == 3) {
         return b(Blocks.LANTERN);
      } else if (x == -6 && in(z, 7, 14) && y <= 6) {
         return b(y != 1 && y != 6 && z % 4 != 0 ? Blocks.BOOKSHELF : Blocks.DARK_OAK_PLANKS);
      } else {
         return x == 6 && in(z, -13, -7) && y <= 4 ? b(y == 4 ? Blocks.DARK_OAK_PLANKS : Blocks.BOOKSHELF) : null;
      }
   }

   private static BlockState nest(int x, int y, int z, long variation) {
      int dx = Math.abs(x + 8);
      int dz = Math.abs(z + 8);
      if (dx <= 4 && dz <= 4 && y == 1) {
         return b(Blocks.MOSSY_COBBLESTONE);
      } else if ((dx == 2 && dz <= 2 || dz == 2 && dx <= 2) && y <= 3) {
         return b(Blocks.MANGROVE_ROOTS);
      } else if (dx < 2 && dz < 2 && y == 2) {
         return b(Blocks.CALCITE);
      } else if (x == -8 && z == -8 && y == 3) {
         return b((Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE));
      } else if (x == 6 && in(z, 8, 13) && y <= 1 + Math.floorMod(z + variation, 3)) {
         return b(Blocks.MANGROVE_ROOTS);
      } else if (x == -13 && z == 6 && in(y, 1, 10)) {
         return b(Blocks.MUDDY_MANGROVE_ROOTS);
      } else {
         return in(x, -13, -7) && z == 6 && y == 10 ? b(Blocks.MANGROVE_ROOTS) : null;
      }
   }

   private static BlockState armory(int x, int y, int z) {
      if (in(x, -11, -5) && in(z, -10, -8) && y <= 2) {
         return b(y == 1 ? Blocks.CHISELED_TUFF_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
      } else if (x == -8 && z == -9 && y == 3) {
         return b(Blocks.ANVIL);
      } else if ((x == -11 || x == -5) && z == -9 && y == 3) {
         return b(Blocks.GRINDSTONE);
      } else if (x == -6 && in(z, 7, 13) && y <= 3) {
         return b(y == 3 ? Blocks.DARK_OAK_SLAB : Blocks.STRIPPED_DARK_OAK_LOG);
      } else if (x == -6 && (z == 8 || z == 12) && y == 4) {
         return b(Blocks.TARGET);
      } else {
         return x == 6 && z == -9 && y <= 4 ? b(y == 4 ? Blocks.BLAST_FURNACE : Blocks.CHISELED_DEEPSLATE) : null;
      }
   }

   private static BlockState guardian(int x, int y, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (in(ax, 9, 14) && in(az, 9, 14) && y == 1) {
         return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
      } else if (ax == 13 && az == 13 && y <= 9) {
         return b(y == 7 ? Blocks.SHROOMLIGHT : (y == 8 ? (Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE) : Blocks.BONE_BLOCK));
      } else if (in(ax, 11, 15) && az == 13 && y == 6) {
         return b(Blocks.BONE_BLOCK);
      } else {
         return ax == 13 && az == 12 && y == 8 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : null;
      }
   }
}
