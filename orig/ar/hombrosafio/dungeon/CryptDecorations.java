package ar.hombrosafio.dungeon;

import ar.hombrosafio.dungeon.CryptLayout.Room;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

final class CryptDecorations {
   private CryptDecorations() {
   }

   private static BlockState state(Block block) {
      return block.defaultBlockState();
   }

   private static BlockState slab(Block block) {
      return (BlockState)block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
   }

   private static boolean between(int n, int lo, int hi) {
      return n >= lo && n <= hi;
   }

   static BlockState floor(Room room, int x, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (ax % 8 == 0 && az % 8 == 0) {
         return state(Blocks.SHROOMLIGHT);
      }

      if (room.boss()) {
         int ring = Math.max(ax, az);
         if (ring == 10 || ring == 14) {
            return state((x + z) % 3 == 0 ? (Block)Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE) : Blocks.CHISELED_POLISHED_BLACKSTONE);
         } else {
            return ax > 3 && az > 3 ? state((x + z) % 4 == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES) : state(Blocks.POLISHED_BLACKSTONE);
         }
      } else if (!room.entrance() && !room.stairs()) {
         return state(
            switch (room.style()) {
               case 0 -> (ax == 7 || az == 7) && ax < 15 && az < 15 ? Blocks.BONE_BLOCK : ((x + z) % 4 == 0 ? Blocks.TUFF_BRICKS : Blocks.POLISHED_DEEPSLATE);
               case 1 -> ax == az && ax <= 14
                  ? (Block)Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE)
                  : (ax > 3 && az > 3 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_BLACKSTONE);
               case 2 -> ax > 6 && az > 6 ? ((x * 13 + z * 7) % 5 == 0 ? Blocks.COARSE_DIRT : Blocks.PACKED_MUD) : Blocks.POLISHED_DEEPSLATE;
               case 3 -> ax > 5 && az > 5 ? Blocks.DARK_OAK_PLANKS : ((x + z) % 3 == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
               case 4 -> ax > 5 && az > 5 ? ((x + z) % 4 == 0 ? Blocks.ROOTED_DIRT : Blocks.MOSS_BLOCK) : Blocks.MOSSY_STONE_BRICKS;
               default -> ax > 5 && az > 5 ? Blocks.DARK_OAK_PLANKS : ((x + z) % 4 == 0 ? Blocks.CHISELED_TUFF_BRICKS : Blocks.POLISHED_TUFF);
            }
         );
      } else {
         return state(ax > 3 && az > 3 ? Blocks.POLISHED_DEEPSLATE : Blocks.CHISELED_STONE_BRICKS);
      }
   }

   static BlockState wall(Room room, int x, int y, int z) {
      int along = Math.abs(x) == 18 ? z : x;
      int a = Math.abs(along);
      if (a <= 3) {
         return null;
      }

      if (room.boss()) {
         if ((a == 7 || a == 14) && between(y, 4, 14)) {
            return state(Blocks.BONE_BLOCK);
         }

         if (between(a, 8, 13) && between(y, 6, 11)) {
            return state((Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE));
         }
      } else if (!room.stairs() && !room.entrance()) {
         switch (room.style()) {
            case 0:
               if (!between(a, 6, 15) || a % 4 >= 2 || !between(y, 4, 6) && !between(y, 9, 11)) {
                  break;
               }

               return state(y % 5 == 0 ? Blocks.BONE_BLOCK : Blocks.CHISELED_STONE_BRICKS);
            case 1:
               if ((a == 8 || a == 13) && between(y, 4, 13)) {
                  return state(Blocks.CHISELED_POLISHED_BLACKSTONE);
               }

               if (between(a, 9, 12) && between(y, 6, 11)) {
                  return state(y == 8 ? Blocks.SHROOMLIGHT : (Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE));
               }
               break;
            case 2:
               if (between(a, 6, 15) && between(y, 4, 12)) {
                  return state((a * 3 + y * 7) % 11 < 3 ? (Block)Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE) : Blocks.TUFF);
               }
               break;
            case 3:
               if (between(a, 7, 15) && between(y, 4, 10)) {
                  return state(a % 4 != 0 && y != 7 ? Blocks.BOOKSHELF : Blocks.DARK_OAK_PLANKS);
               }
               break;
            case 4:
               if (between(a, 6, 15) && between(y, 3, 13) && (a + y * 2) % 7 < 3) {
                  return state(y > 9 ? Blocks.MANGROVE_ROOTS : Blocks.MOSSY_COBBLESTONE);
               }
               break;
            default:
               if (between(a, 7, 15) && between(y, 5, 10)) {
                  return state(y != 5 && y != 10 && a % 4 != 0 ? Blocks.CHISELED_TUFF_BRICKS : Blocks.STRIPPED_DARK_OAK_LOG);
               }
         }
      }

      return null;
   }

   static BlockState interior(Room room, int x, int y, int z, long variation) {
      if (room.stairs()) {
         return null;
      }

      if (Math.abs(x - 9) <= 2 && Math.abs(z - 9) <= 2 && y <= 4) {
         return null;
      }

      if (Math.abs(x + 6) <= 2 && Math.abs(z - 2) <= 2 && y <= 4) {
         return null;
      }

      if (Math.abs(x - 5) <= 2 && Math.abs(z - 6) <= 2 && y <= 4) {
         return null;
      }

      if (room.floor() > 0 && !room.boss() && between(x, 8, 15) && between(z, -15, -3)) {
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
      if (!room.boss() && !room.entrance()) {
         BlockState upper = upper(room.style(), x, y, z, variation);
         if (upper != null) {
            return upper;
         }
      }

      if (ax <= 4 || az <= 4) {
         return null;
      }

      if (room.boss()) {
         return boss(x, y, z);
      }

      if (!room.entrance()) {
         BlockState detail = switch (room.style()) {
            case 0 -> ossuary(x, y, z);
            case 1 -> shrine(x, y, z);
            case 2 -> excavation(x, y, z, variation);
            case 3 -> archive(x, y, z, variation);
            case 4 -> nest(x, y, z, variation);
            default -> armory(x, y, z);
         };
         BlockState var13;
         if (detail == null) {
            var13 = null;
         } else {
            var13 = detail.rotate(switch (turns) {
               case 1 -> Rotation.COUNTERCLOCKWISE_90;
               case 2 -> Rotation.CLOCKWISE_180;
               case 3 -> Rotation.CLOCKWISE_90;
               default -> Rotation.NONE;
            });
         }

         return var13;
      } else if (ax == 13 && between(az, 8, 14) && y == 1) {
         return slab(Blocks.POLISHED_BLACKSTONE_SLAB);
      } else {
         return ax == 15 && az == 12 && y <= 6 ? state(y == 6 ? Blocks.SHROOMLIGHT : Blocks.CHISELED_STONE_BRICKS) : null;
      }
   }

   private static BlockState ossuary(int x, int y, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (between(ax, 9, 11) && between(az, 7, 13) && y <= 3) {
         if (y == 1) {
            return state(Blocks.CHISELED_STONE_BRICKS);
         } else {
            return y == 2 ? state(ax == 10 ? Blocks.BONE_BLOCK : Blocks.POLISHED_TUFF) : slab(Blocks.SMOOTH_STONE_SLAB);
         }
      } else {
         return az != 15 || (ax != 15 || y > 7) && (ax != 14 || !between(y, 7, 9)) && (ax != 13 || y != 9) ? null : state(Blocks.BONE_BLOCK);
      }
   }

   private static BlockState upper(int style, int x, int y, int z, long variation) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (ax > 4 && az > 4) {
         switch (style) {
            case 0:
               if (az == 9 && (ax == 15 && y <= 14 || ax == 14 && between(y, 14, 16) || between(ax, 9, 13) && y == 16)) {
                  return state(Blocks.BONE_BLOCK);
               }
               break;
            case 1:
               if (az == 10 && ((ax == 6 || ax == 14) && y <= 11 || between(ax, 6, 14) && y == 11)) {
                  return state(y == 11 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
               }

               if (az == 10 && (ax == 7 || ax == 13) && y == 10) {
                  return slab(Blocks.POLISHED_BLACKSTONE_SLAB);
               }
               break;
            case 2:
               if (ax == 15 && between(az, 7, 14) && y == 8 || az == 14 && between(ax, 7, 15) && y == 8) {
                  return state(Blocks.DARK_OAK_LOG);
               }

               if ((ax == 7 || ax == 15) && az == 14 && y <= 8) {
                  return state(Blocks.STRIPPED_DARK_OAK_LOG);
               }
               break;
            case 3:
               if (between(az, 14, 15) && between(ax, 6, 16) && y == 9) {
                  return state(Blocks.DARK_OAK_PLANKS);
               }

               if (az == 14 && (ax == 6 || ax == 10 || ax == 14) && y == 10) {
                  return state(Blocks.DARK_OAK_FENCE);
               }

               if (az == 16 && between(ax, 7, 15) && between(y, 10, 13)) {
                  return state(ax % 4 != 0 && y != 13 ? Blocks.BOOKSHELF : Blocks.DARK_OAK_PLANKS);
               }

               if (ax == 15 && az == 15 && y <= 8) {
                  return state(Blocks.STRIPPED_DARK_OAK_LOG);
               }
               break;
            case 4:
               if (az == 14 && between(ax, 6, 15) && y == 16 - (ax - 6) / 3) {
                  return state(Blocks.MANGROVE_ROOTS);
               }

               if (ax == 6 && az == 14 && between(y, 12 - (int)(variation & 3L), 17)) {
                  return state(Blocks.MANGROVE_ROOTS);
               }
               break;
            default:
               if (az == 15 && between(ax, 6, 15) && y == 8) {
                  return state(Blocks.STRIPPED_DARK_OAK_LOG);
               }

               if (ax == 6 && az == 15 && y <= 8) {
                  return state(Blocks.STRIPPED_DARK_OAK_LOG);
               }

               if (ax == 7 && az == 13 && between(y, 10, 17)) {
                  return y == 10 ? (BlockState)state(Blocks.LANTERN).setValue(LanternBlock.HANGING, true) : state(Blocks.IRON_CHAIN);
               }
         }

         return null;
      } else {
         return null;
      }
   }

   private static BlockState shrine(int x, int y, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (between(ax, 8, 14) && between(az, 8, 14) && y == 1) {
         return state(Blocks.POLISHED_BLACKSTONE_BRICKS);
      } else if (between(ax, 10, 12) && between(az, 10, 12) && y == 2) {
         return slab(Blocks.POLISHED_BLACKSTONE_SLAB);
      } else if (ax == 11 && az == 11 && between(y, 3, 7)) {
         return state(y == 5 ? Blocks.SHROOMLIGHT : (y == 6 ? (Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE) : Blocks.CHISELED_POLISHED_BLACKSTONE));
      } else {
         return ax == 15 && az == 8 && y <= 4 ? state(y == 4 ? Blocks.SHROOMLIGHT : Blocks.BONE_BLOCK) : null;
      }
   }

   private static BlockState excavation(int x, int y, int z, long variation) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if ((ax != 15 || az != 7 && az != 14 || y > 7) && (ax != 15 || !between(az, 7, 14) || y != 7)) {
         if (ax != 16 || !between(az, 8, 13) || y > 6) {
            int pile = Math.floorMod(x * 37L + z * 17L + variation, 4);
            if (between(ax, 9, 12) && between(az, 9, 13) && y <= pile) {
               return state(y == pile ? Blocks.PACKED_MUD : Blocks.COBBLED_DEEPSLATE);
            } else {
               return ax == 7 && between(az, 7, 15) && y == 1 ? state(Blocks.RAIL) : null;
            }
         } else {
            return (az + y) % 5 == 0
               ? state((Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE))
               : state((az + y) % 3 == 0 ? (Block)Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE) : Blocks.TUFF);
         }
      } else {
         return state(Blocks.DARK_OAK_LOG);
      }
   }

   private static BlockState archive(int x, int y, int z, long variation) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (ax == 16 && between(az, 6, 15) && y <= 6) {
         return state(y != 3 && y != 6 ? Blocks.BOOKSHELF : Blocks.DARK_OAK_PLANKS);
      }

      if (between(ax, 8, 12) && between(az, 9, 11)) {
         if (y == 2) {
            return slab(Blocks.DARK_OAK_SLAB);
         }

         if (y == 1 && (ax == 8 || ax == 12) && az == 10) {
            return state(Blocks.STRIPPED_DARK_OAK_LOG);
         }

         if (y == 3 && ax == 10 && az == 10) {
            return state(Blocks.LANTERN);
         }
      }

      return between(ax, 13, 15) && az == 7 && y == 1 ? state((variation & 4L) == 0L ? Blocks.MOSSY_COBBLESTONE : Blocks.TUFF_BRICKS) : null;
   }

   private static BlockState nest(int x, int y, int z, long variation) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (ax == 16 && between(az, 6, 15) && y <= 4 + az % 3) {
         return state((az + y) % 4 == 0 ? Blocks.MUDDY_MANGROVE_ROOTS : Blocks.MANGROVE_ROOTS);
      }

      if (between(ax, 9, 12) && between(az, 9, 13)) {
         if (y == 1) {
            return state(Blocks.MOSSY_COBBLESTONE);
         }

         if (y == 2 && (ax + az) % 3 == 0) {
            return state(Blocks.CALCITE);
         }

         if (y == 3 && ax == 10 && az == 11) {
            return state((Block)Blocks.STAINED_GLASS.pick(DyeColor.ORANGE));
         }
      }

      return ax == 7 && az == 13 && y >= 15 - (int)(variation & 3L) && y <= 17 ? state(Blocks.MANGROVE_ROOTS) : null;
   }

   private static BlockState armory(int x, int y, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (ax == 16 && between(az, 7, 15) && y <= 5) {
         return y != 1 && y != 5 && az % 4 != 0
            ? (BlockState)((BlockState)state(Blocks.IRON_BARS).setValue(BlockStateProperties.NORTH, true)).setValue(BlockStateProperties.SOUTH, true)
            : state(Blocks.DARK_OAK_PLANKS);
      } else if (between(ax, 8, 12) && between(az, 9, 11) && y <= 2) {
         return y == 1 ? state(Blocks.STRIPPED_DARK_OAK_LOG) : slab(Blocks.DARK_OAK_SLAB);
      } else if (ax == 10 && az == 10 && y == 3) {
         return state(Blocks.GRINDSTONE);
      } else {
         return ax == 7 && az == 14 && y <= 4 ? state(y == 4 ? Blocks.TARGET : Blocks.STRIPPED_DARK_OAK_LOG) : null;
      }
   }

   private static BlockState boss(int x, int y, int z) {
      int ax = Math.abs(x);
      int az = Math.abs(z);
      if (ax == 15 && az == 10 && y <= 9) {
         return state(y == 8 ? Blocks.SHROOMLIGHT : (y == 9 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_BLACKSTONE_BRICKS));
      } else if (az == 15 && between(ax, 7, 13) && y == 1) {
         return slab(Blocks.POLISHED_BLACKSTONE_SLAB);
      } else if (az != 16 || (ax != 12 || y > 8) && (ax != 11 || !between(y, 8, 10)) && (ax != 10 || y != 10)) {
         return between(ax, 13, 15) && between(az, 13, 15) && y <= 2 ? state(y == 1 ? Blocks.MOSSY_COBBLESTONE : Blocks.MANGROVE_ROOTS) : null;
      } else {
         return state(Blocks.BONE_BLOCK);
      }
   }
}
