package ar.hombrosafio.coliseo;

import ar.hombrosafio.RouletteColor;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class ColiseoLayout {
   public static final double FLOOR = 40.0;
   public static final double WALL = 43.0;
   public static final double SHELL = 46.0;
   public static final int RADIUS = 47;
   public static final int HEIGHT = 30;
   public static final int MIN_Y = -3;
   public static final int MAX_Y = 33;
   private static final DyeColor[] WEDGES = new DyeColor[]{
      DyeColor.RED, DyeColor.PINK, DyeColor.PURPLE, DyeColor.BLUE, DyeColor.CYAN, DyeColor.LIME, DyeColor.YELLOW, DyeColor.ORANGE
   };
   private static final int PILLARS = 36;
   private static final double GATE_ANGLE = -Math.PI / 2;
   private static final BlockState AIR;
   private static final BlockState SHELL_STONE;
   private static final BlockState TILES;
   private static final BlockState SPOKE;
   private static final BlockState TRIM;
   private static final BlockState HUB;
   private static final BlockState BRICK;
   private static final BlockState PILLAR;
   private static final BlockState BANNER;
   private static final BlockState WINDOW;
   private static final BlockState LEDGE;
   private static final BlockState GLOW;
   private static final BlockState EMBER;
   private static final BlockState BARS;
   private static final BlockState LIGHT;

   private ColiseoLayout() {
   }

   public static RouletteColor wedge(double x, double z) {
      double turn = (Math.atan2(z, x) + (Math.PI * 2)) % (Math.PI * 2);
      return RouletteColor.values()[(int)(turn / (Math.PI / 4)) % 8];
   }

   public static boolean onFloor(double x, double z) {
      return Math.hypot(x, z) <= 40.0;
   }

   public static boolean isGateBars(int x, int y, int z) {
      return state(x, y, z) == BARS;
   }

   public static BlockState state(int x, int y, int z) {
      double cx = x + 0.5;
      double cz = z + 0.5;
      double r = Math.hypot(cx, cz);
      if (!(r > 46.0) && y >= -3 && y <= 33) {
         double angle = Math.atan2(cz, cx);
         if (y < 0) {
            return SHELL_STONE;
         }

         if (y == 0) {
            return r <= 40.0 ? floor(cx, cz, r, angle) : SHELL_STONE;
         }

         if (y > 30) {
            if (y == 31 && r <= 40.0) {
               return r >= 33.0 && r <= 39.0 ? (Math.floorMod((int)Math.floor(angle * 24.0 / Math.PI), 3) == 0 ? EMBER : GLOW) : TILES;
            } else {
               return SHELL_STONE;
            }
         } else if (r > 43.0) {
            return SHELL_STONE;
         } else if (r > 40.0) {
            return wall(r, angle, y);
         } else if ((y == 9 || y == 20) && r > 39.0) {
            return LEDGE;
         } else if (y == 30 && r > 39.0) {
            return GLOW;
         } else {
            return (y == 3 || y == 28) && Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0 ? LIGHT : AIR;
         }
      } else {
         return null;
      }
   }

   private static BlockState floor(double x, double z, double r, double angle) {
      if (r <= 1.6) {
         return HUB;
      } else if (!(r <= 3.6) && !(r > 38.8)) {
         double step = Math.PI / 4;
         long spoke = Math.round(angle / step);
         double offset = angle - spoke * step;
         double across = r * Math.sin(offset);
         return (spoke % 2L == 0L ? !(Math.abs(across) < 0.55) : !(across > -0.8) || !(across < 0.1))
            ? ((Block)Blocks.CONCRETE.pick(WEDGES[wedge(x, z).ordinal()])).defaultBlockState()
            : SPOKE;
      } else {
         return TRIM;
      }
   }

   private static BlockState wall(double r, double angle, int y) {
      double gate = angle - (-Math.PI / 2);
      double side = r * Math.sin(gate);
      if (Math.cos(gate) > 0.0 && Math.abs(side) < 4.5) {
         int lateral = (int)Math.floor(Math.abs(side) + 0.5);
         int top = 10 - (lateral >= 3 ? 1 : 0) - (lateral >= 4 ? 2 : 0);
         if (lateral <= 3 && y <= top) {
            return r < 41.5 ? AIR : (r < 42.5 ? BARS : WINDOW);
         }

         if (lateral <= 4 && y <= top + 1) {
            return TRIM;
         }
      }

      if (y <= 2) {
         return TRIM;
      } else if (y == 30) {
         return GLOW;
      } else {
         double step = Math.PI / 18;
         double offset = angle - Math.round(angle / step) * step;
         double arc = Math.abs(r * offset);
         if (arc < 1.0) {
            return PILLAR;
         } else {
            double mid = Math.abs(Math.abs(offset) - step / 2.0) * r;
            if (mid < 0.9 && y >= 11 && y <= 23) {
               return BANNER;
            } else if (mid > 1.6 && mid < 2.9 && y >= 13 && y <= 17) {
               return r < 41.2 ? AIR : WINDOW;
            } else {
               return BRICK;
            }
         }
      }
   }

   static {
      if (WEDGES.length != RouletteColor.values().length) {
         throw new IllegalStateException("One wedge per roulette color");
      }

      AIR = Blocks.AIR.defaultBlockState();
      SHELL_STONE = Blocks.DEEPSLATE.defaultBlockState();
      TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
      SPOKE = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
      TRIM = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
      HUB = Blocks.GOLD_BLOCK.defaultBlockState();
      BRICK = Blocks.NETHER_BRICKS.defaultBlockState();
      PILLAR = Blocks.MUD_BRICKS.defaultBlockState();
      BANNER = ((Block)Blocks.CONCRETE.pick(DyeColor.RED)).defaultBlockState();
      WINDOW = ((Block)Blocks.CONCRETE.pick(DyeColor.BLACK)).defaultBlockState();
      LEDGE = Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState();
      GLOW = Blocks.SHROOMLIGHT.defaultBlockState();
      EMBER = Blocks.MAGMA_BLOCK.defaultBlockState();
      BARS = Blocks.IRON_BARS.defaultBlockState();
      LIGHT = (BlockState)Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);
   }
}
