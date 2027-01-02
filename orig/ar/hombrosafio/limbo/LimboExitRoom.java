package ar.hombrosafio.limbo;

import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class LimboExitRoom {
   public static final int RADIUS = 54;

   private LimboExitRoom() {
   }

   public static boolean contains(int x, int z) {
      return Math.hypot(x - -200.0, z - -143.0) <= 54.0;
   }

   public static boolean passage(int x, int z) {
      return x > -147 && x <= -117 && Math.abs(z - -143) <= 6;
   }

   public static int passageFloor(int x) {
      return 64 + Math.clamp(Math.floorDiv(-117 - x, 2), 0, 11);
   }

   public static int floor(int x, int z) {
      double r = Math.hypot(x - -200.0, z - -143.0);
      return x > -200 && Math.abs(z - -143) <= 4 && r >= 43.0 ? 64 + Math.clamp((int)r - 43, 0, 12) : Math.min(64, 46 + Math.max(0, (int)Math.ceil(r - 25.0)));
   }

   private static BlockState b(Block block) {
      return block.defaultBlockState();
   }

   private static BlockState stone(int x, int y, int z) {
      return b(y % 9 == 0 ? Blocks.POLISHED_DEEPSLATE : (Math.floorMod(x + z, 7) == 0 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_BRICKS));
   }

   public static BlockState state(int x, int y, int z) {
      if (passage(x, z)) {
         int f = passageFloor(x);
         int side = Math.abs(z - -143);
         if (y < f) {
            return b(y == 0 ? Blocks.BEDROCK : Blocks.DEEPSLATE);
         } else if (y == f) {
            return passageFloor(x - 1) > f
               ? (BlockState)Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
               : b(Blocks.POLISHED_BLACKSTONE_BRICKS);
         } else if (side >= 5 || y >= f + 17 - side) {
            return stone(x, y, z);
         } else {
            return side == 4 && Math.floorMod(x, 8) == 0 && y == f + 9 ? b(Blocks.SOUL_LANTERN) : b(Blocks.AIR);
         }
      } else {
         int dx = x - -200;
         int dz = z - -143;
         double r = Math.hypot(dx, dz);
         int f = floor(x, z);
         boolean entrance = dx > 0 && Math.abs(dz) <= 4 && r >= 43.0;
         if (LimboLayout.well(x, z)) {
            if (y == 46) {
               return Limbo.EXIT.defaultBlockState();
            }

            if (y >= 30 && y < 46) {
               return b(Blocks.AIR);
            }

            if (y == 29) {
               return b((Block)Blocks.CONCRETE.pick(DyeColor.BLACK));
            }
         }

         if (y < f) {
            return b(y == 0 ? Blocks.BEDROCK : Blocks.DEEPSLATE);
         }

         if (y == f) {
            if ((!(r >= 25.0) || !(r < 43.0)) && (!entrance || !(r < 54.0))) {
               return b(Math.floorMod(x, 4) != 0 && Math.floorMod(z, 4) != 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.CHISELED_POLISHED_BLACKSTONE);
            }

            Direction facing = entrance
               ? Direction.EAST
               : (Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH));
            return (BlockState)Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
         } else {
            if (entrance && r >= 50.0 && y < f + 18 - Math.abs(dz)) {
               return b(Blocks.AIR);
            }

            int ceiling = 130 - (int)(r * 0.11);
            if (!(r >= 50.0) && y < ceiling) {
               boolean aisle = dx > 0 && Math.abs(dz) <= 5;
               double angle = Math.atan2(dz, dx);
               boolean column = r >= 47.0 && Math.abs(Math.sin(angle * 12.0)) * r < 1.4;
               boolean lightBay = Math.abs(Math.sin(angle * 12.0)) * r < 1.8;
               if (aisle || !lightBay || !(r >= 46.0) || !(r < 48.0) || y != 75 && y != 97 && y != 119) {
                  if (!aisle && lightBay && (r >= 23.0 && r < 25.0 || r >= 41.0 && r < 43.0) && y == f + 1) {
                     return (BlockState)((BlockState)Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3))
                        .setValue(BlockStateProperties.LIT, true);
                  } else if (!aisle && column) {
                     return b(y % 8 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_DEEPSLATE);
                  } else if (aisle || !(r >= 44.0) || y != 83 && y != 105) {
                     return aisle || !(r >= 44.0) || !(r < 45.0) || y != 84 && y != 106 ? b(Blocks.AIR) : b(Blocks.POLISHED_BLACKSTONE_WALL);
                  } else {
                     return b(Blocks.POLISHED_BLACKSTONE_BRICKS);
                  }
               } else {
                  return b(Blocks.SOUL_LANTERN);
               }
            } else {
               return stone(x, y, z);
            }
         }
      }
   }
}
