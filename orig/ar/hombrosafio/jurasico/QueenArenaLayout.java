package ar.hombrosafio.jurasico;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class QueenArenaLayout {
   public static final int RADIUS = 90;
   public static final int SIDE = 181;
   public static final int BASE = 82;
   public static final int MIN_Y = 48;
   public static final int MAX_Y = 185;
   public static final int HEIGHT = 138;
   public static final int REVISION = 1;
   private final BlockState[][] columns = new BlockState[32761][];
   private final int[] floors = new int[32761];
   private final int[] ceilings = new int[32761];
   private final long seed;
   private final BlockState rock = JurassicContent.block("ancestral_rock").defaultBlockState();
   private final BlockState soil = JurassicContent.block("ancestral_soil").defaultBlockState();
   private final BlockState grass = JurassicContent.block("jurassic_grass_block").defaultBlockState();
   private final BlockState wood = JurassicContent.block("giant_root").defaultBlockState();
   private final BlockState leaves = JurassicContent.block("resin_leaves").defaultBlockState();
   private final BlockState moss = Blocks.MOSS_BLOCK.defaultBlockState();
   private final BlockState air = Blocks.AIR.defaultBlockState();
   private final BlockPos anchor;

   public QueenArenaLayout(long seed) {
      this(seed, JurassicChunkGenerator.arena(seed));
   }

   public QueenArenaLayout(long seed, BlockPos location) {
      this.seed = seed;
      this.anchor = location.immutable();
      BlockPos center = this.anchor;
      int exit = JurassicTerrain.floor(seed, center.getX(), center.getZ() + 90 + 1) - (center.getY() - 83);

      for (int x = -90; x <= 90; x++) {
         for (int z = -90; z <= 90; z++) {
            double r = Math.hypot(x, z);
            if (!(r > 90.0)) {
               int index = index(x, z);
               int floor = this.ground(x, z);
               int roof = this.roof(x, z);
               boolean passage = Math.abs(x) <= 8 && z >= 60;
               if (passage) {
                  floor = 82 + (int)Math.round(Math.clamp((z - 55) / 35.0, 0.0, 1.0) * (exit - 82));
                  roof = floor + 15 - Math.max(0, Math.abs(x) - 3);
               }

               this.floors[index] = floor;
               this.ceilings[index] = roof;
               BlockState[] states = this.columns[index] = new BlockState[138];
               Arrays.fill(states, this.rock);
               boolean hollow = r < this.boundary(Math.atan2(z, x)) || passage;
               if (!hollow) {
                  if (r < this.boundary(Math.atan2(z, x)) + 3.0) {
                     for (int y = floor + 1; y <= 185; y++) {
                        states[y - 48] = this.lining(x, y, z);
                     }
                  }
               } else {
                  for (int y = floor - 3; y < floor; y++) {
                     states[y - 48] = this.soil;
                  }

                  states[floor - 48] = this.surface(x, z);

                  for (int y = floor + 1; y < roof; y++) {
                     states[y - 48] = this.air;
                  }

                  for (int y = roof; y <= Math.min(185, roof + 3); y++) {
                     states[y - 48] = this.lining(x, y, z);
                  }
               }
            }
         }
      }

      this.roots();
      this.flowers();
      this.groundCover();
      this.hangingGardens();
      this.entry();
   }

   private static int index(int x, int z) {
      return (x + 90) * 181 + z + 90;
   }

   private double noise(int x, int z, int cell, long offset) {
      return JurassicTerrain.noise(this.seed + offset, x, z, cell);
   }

   private double roll(int x, int z, long offset) {
      return JurassicTerrain.unit(JurassicTerrain.hash(this.seed + offset, x, z));
   }

   private double boundary(double angle) {
      return 76.0 + Math.sin(angle * 9.0 + 0.8) * 1.4 + Math.sin(angle * 17.0) * 0.7;
   }

   private int roof(int x, int z) {
      double a = Math.atan2(z, x);
      double r = Math.hypot(x, z) / this.boundary(a);
      return 91
         + (int)Math.round(83.0 * Math.sqrt(Math.max(0.0, 1.0 - r * r)))
         + (int)Math.round(Math.sin(a * 14.0 + Math.hypot(x, z) * 0.13) * 1.6 + (this.noise(x, z, 9, 500L) - 0.5) * 3.0);
   }

   private double basin(int x, int z, int n) {
      double a = (n + 0.48) * Math.PI * 2.0 / 7.0;
      double dx = x - Math.cos(a) * 37.0;
      double dz = z - Math.sin(a) * 37.0;
      double u = dx * Math.cos(a) + dz * Math.sin(a);
      double v = -dx * Math.sin(a) + dz * Math.cos(a);
      return u * u / 110.25 + v * v / 56.25;
   }

   private int ground(int x, int z) {
      if (x * x + z * z < 324) {
         return 82;
      }

      int depth = 0;

      for (int n = 0; n < 7; n++) {
         double q = this.basin(x, z, n);
         if (q < 1.0) {
            depth = Math.max(depth, 1 + (int)((1.0 - q) * 2.4));
         }
      }

      return 82 - depth;
   }

   private double pathDistance(int x, int z) {
      double r = Math.hypot(x, z);
      double a = Math.atan2(z, x);
      double spoke = Math.abs(Math.sin(a * 7.0 + Math.sin(r * 0.075) * 0.22)) * r / 7.0;
      return Math.min(spoke, Math.abs(r - 55.0 - Math.sin(a * 7.0) * 1.4));
   }

   private BlockState surface(int x, int z) {
      if (x * x + z * z < 256) {
         return this.grass;
      }

      double rim = 100.0;

      for (int n = 0; n < 7; n++) {
         rim = Math.min(rim, Math.abs(this.basin(x, z, n) - 1.0));
      }

      if (!(this.pathDistance(x, z) < 1.8 + (this.noise(x, z, 8, 503L) - 0.5) * 1.1) && !(rim < 0.24)) {
         double n = this.noise(x, z, 15, 505L) * 0.65 + this.noise(x, z, 6, 506L) * 0.35;
         return n > 0.5 ? this.grass : (n < 0.29 ? Blocks.COARSE_DIRT.defaultBlockState() : this.soil);
      } else {
         return this.roll(x, z, 504L) < 0.18 ? Blocks.BAMBOO_MOSAIC.defaultBlockState() : Blocks.BAMBOO_PLANKS.defaultBlockState();
      }
   }

   private BlockState lining(int x, int y, int z) {
      long h = JurassicTerrain.hash(this.seed + y / 3, x / 2, z / 2);
      return Math.floorMod(h, 13) == 0
         ? this.leaves
         : (Math.floorMod(h, 17) == 0 ? JurassicContent.block("mossy_ancestral_rock").defaultBlockState() : this.moss);
   }

   public int floor(int x, int z) {
      return this.floors[index(x, z)];
   }

   public int ceiling(int x, int z) {
      return this.ceilings[index(x, z)];
   }

   public BlockState[] column(int x, int z) {
      return this.columns[index(x, z)];
   }

   public BlockState state(int x, int y, int z) {
      BlockState[] c = this.column(x, z);
      return c == null ? null : c[y - 48];
   }

   private void put(int x, int y, int z, BlockState state) {
      if (Math.abs(x) <= 90 && Math.abs(z) <= 90 && y >= 48 && y <= 185) {
         BlockState[] c = this.column(x, z);
         if (c != null) {
            c[y - 48] = state;
         }
      }
   }

   private void ball(double x, double y, double z, double radius, BlockState state) {
      for (int dx = (int)Math.floor(x - radius); dx <= x + radius; dx++) {
         for (int dz = (int)Math.floor(z - radius); dz <= z + radius; dz++) {
            for (int dy = (int)Math.floor(y - radius); dy <= y + radius; dy++) {
               if ((dx - x) * (dx - x) + (dy - y) * (dy - y) + (dz - z) * (dz - z) <= radius * radius) {
                  this.put(dx, dy, dz, state);
               }
            }
         }
      }
   }

   private void roots() {
      for (int n = 0; n < 14; n++) {
         double angle = n * Math.PI * 2.0 / 14.0 + 0.08 * Math.sin(n * 3);
         double phase = this.roll(n, 8, 510L) * 6.28;

         for (int h = 0; h <= 76; h++) {
            double a = angle + Math.sin(h * 0.045 + phase) * 0.035;
            double radius = 76.0 * Math.sqrt(Math.max(0.0, 1.0 - Math.pow(Math.max(0, h - 9) / 83.0, 2.0)));
            double width = 3.1 - h * 0.021 + Math.max(0, 8 - h) * 0.15;
            BlockState state = (BlockState)this.wood.setValue(RotatedPillarBlock.AXIS, Axis.Y);
            this.ball(Math.cos(a) * (radius + 0.4), 82 + h, Math.sin(a) * (radius + 0.4), width, state);
            if (h > 26 && h < 61 && h % 2 == 0) {
               double branch = a + 0.1 * Math.sin((h - 26) / 35.0 * Math.PI);
               this.ball(Math.cos(branch) * (radius - 1.0), 82 + h, Math.sin(branch) * (radius - 1.0), 1.4, this.wood);
            }
         }

         for (int branch = -1; branch <= 1; branch++) {
            for (int i = 0; i < 11; i++) {
               double a = angle + branch * 0.04 * i / 10.0;
               double r = 75.0 - i * 0.85;
               int x = (int)Math.round(Math.cos(a) * r);
               int z = (int)Math.round(Math.sin(a) * r);
               this.ball(x, 82.0 + Math.max(0.0, 3.0 - i * 0.28), z, Math.max(0.7, 2.0 - i * 0.12), this.wood);
            }
         }
      }

      for (int n = 0; n < 22; n++) {
         for (int r = 18; r <= 74; r++) {
            double a = n * Math.PI * 2.0 / 22.0 + 0.05 * Math.sin(r * 0.13 + n);
            double radius = r;
            int x = (int)Math.round(Math.cos(a) * radius);
            int z = (int)Math.round(Math.sin(a) * radius);
            int y = this.ceiling(x, z) - 1;
            this.ball(x, y, z, 1.05, this.moss);
         }
      }
   }

   private void flowers() {
      DyeColor[] colors = new DyeColor[]{DyeColor.MAGENTA, DyeColor.LIGHT_BLUE, DyeColor.RED, DyeColor.PINK, DyeColor.CYAN};

      for (int n = 0; n < 11; n++) {
         double a = n * Math.PI * 2.0 / 11.0 + 0.19;
         if (!(Math.abs(Math.atan2(Math.sin(a - (Math.PI / 2)), Math.cos(a - (Math.PI / 2)))) < 0.24)) {
            int h = 25 + n % 3 * 13;
            double radius = 76.0 * Math.sqrt(1.0 - Math.pow((h - 9) / 83.0, 2.0)) - 1.0;
            double cx = Math.cos(a) * radius;
            double cz = Math.sin(a) * radius;
            int cy = 82 + h;
            BlockState base = ((Block)Blocks.CONCRETE.pick(colors[n % colors.length])).defaultBlockState();
            BlockState tip = ((Block)Blocks.CONCRETE
                  .pick(n % colors.length == 2 ? DyeColor.ORANGE : (n % colors.length == 1 ? DyeColor.CYAN : DyeColor.PURPLE)))
               .defaultBlockState();

            for (int u = -11; u <= 11; u++) {
               for (int v = -11; v <= 11; v++) {
                  double r = Math.hypot(u, v);
                  double theta = Math.atan2(v, u);
                  double edge = (n % 3 == 0 ? 7.8 : 5.4) + (n % 3 == 0 ? 2.3 : 1.8) * Math.cos(theta * 5.0 + n * 0.6);
                  if (!(r > edge) && !(r < 1.4)) {
                     int x = (int)Math.round(cx - Math.sin(a) * u);
                     int z = (int)Math.round(cz + Math.cos(a) * u);
                     int depth = r < 4.0 ? 2 : 1;

                     for (int d = 0; d < depth; d++) {
                        this.put(x - (int)Math.round(Math.cos(a) * d), cy + v, z - (int)Math.round(Math.sin(a) * d), r > edge - 1.0 ? tip : base);
                     }
                  }
               }
            }

            for (int u = -2; u <= 2; u++) {
               for (int v = -2; v <= 2; v++) {
                  if (u * u + v * v <= 5) {
                     int x = (int)Math.round(cx - Math.sin(a) * u - Math.cos(a) * 2.0);
                     int z = (int)Math.round(cz + Math.cos(a) * u - Math.sin(a) * 2.0);
                     this.put(
                        x,
                        cy + v,
                        z,
                        u == 0 && v == 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : ((Block)Blocks.CONCRETE.pick(DyeColor.YELLOW)).defaultBlockState()
                     );
                  }
               }
            }

            for (int h2 = 0; h2 < 9; h2++) {
               int x = (int)Math.round(cx + Math.cos(a) * (h2 * 0.18) + Math.sin(a) * Math.sin(h2 * 0.4));
               int z = (int)Math.round(cz + Math.sin(a) * (h2 * 0.18) - Math.cos(a) * Math.sin(h2 * 0.4));
               this.put(x, cy - 3 - h2, z, ((Block)Blocks.CONCRETE.pick(DyeColor.GREEN)).defaultBlockState());
            }
         }
      }
   }

   private void groundCover() {
      for (int x : new int[]{-13, 0, 13}) {
         for (int z : new int[]{-13, 0, 13}) {
            if (x != 0 || z != 0) {
               this.put(x, 82, z, Blocks.SHROOMLIGHT.defaultBlockState());
               this.put(x, 83, z, Blocks.MOSS_CARPET.defaultBlockState());
            }
         }
      }

      for (int x = -70; x <= 70; x++) {
         for (int z = -70; z <= 70; z++) {
            double r = Math.hypot(x, z);
            if (!(r < 20.0) && !(r > 71.0) && !(this.pathDistance(x, z) < 3.0)) {
               int y = this.floor(x, z);
               if (this.state(x, y + 1, z).isAir()) {
                  if (r > 58.0 && this.roll(x / 4, z / 4, 520L) > 0.81 && Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0) {
                     this.ball(x, y + 1, z, 1.7, this.leaves);
                     this.put(x, y + 2, z, this.leaves);
                  } else if (this.state(x, y, z).is(this.grass.getBlock()) && this.roll(x, z, 521L) < 0.12) {
                     if (this.roll(x, z, 522L) < 0.22 && this.state(x, y + 2, z).isAir()) {
                        this.put(x, y + 1, z, (BlockState)Blocks.LARGE_FERN.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                        this.put(x, y + 2, z, (BlockState)Blocks.LARGE_FERN.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                     } else {
                        this.put(x, y + 1, z, Blocks.FERN.defaultBlockState());
                     }
                  }

                  if (r < 65.0 && this.state(x, y, z).is(this.grass.getBlock()) && Math.floorMod(x, 13) == 0 && Math.floorMod(z, 13) == 0) {
                     this.put(x, y, z, Blocks.SHROOMLIGHT.defaultBlockState());
                     this.put(x, y + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
                  }
               }
            }
         }
      }
   }

   private void hangingGardens() {
      for (int n = 0; n < 54; n++) {
         double angle = n * 2.3999631F;
         double radius = 32.0 + this.roll(n, 1, 530L) * 36.0;
         int x = (int)Math.round(Math.cos(angle) * radius);
         int z = (int)Math.round(Math.sin(angle) * radius);
         int top = this.ceiling(x, z) - 1;
         int length = 4 + (int)(this.roll(n, 2, 530L) * 11.0);

         for (int y = top; y > top - length; y--) {
            this.put(x, y, z, (BlockState)Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(CaveVines.BERRIES, true));
         }

         this.put(x, top - length, z, (BlockState)Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true));
      }

      for (int n = 0; n < 16; n++) {
         double a = n * Math.PI / 8.0;
         int x = (int)Math.round(Math.cos(a) * 68.0);
         int z = (int)Math.round(Math.sin(a) * 68.0);
         int y = this.ceiling(x, z) - 2;
         this.put(x, y, z, Blocks.SHROOMLIGHT.defaultBlockState());

         for (int k = -1; k <= 1; k++) {
            this.put(x + k, y - 1, z, this.leaves);
         }
      }
   }

   private void entry() {
      for (int x = -8; x <= 8; x++) {
         for (int z = 61; z <= 90; z++) {
            if (this.column(x, z) != null) {
               int y = this.floor(x, z);
               this.put(x, y, z, this.pathDistance(x, z) < 3.0 ? Blocks.BAMBOO_PLANKS.defaultBlockState() : this.soil);

               for (int h = 1; h <= 13 - Math.max(0, Math.abs(x) - 3); h++) {
                  this.put(x, y + h, z, this.air);
               }
            }
         }
      }

      for (int z : new int[]{73, 84}) {
         for (int x = -9; x <= 9; x++) {
            if (this.column(x, z) != null) {
               int top = 12 - (int)Math.round(Math.pow(x / 9.0, 2.0) * 7.0);
               int base = this.floor(x, z);
               this.ball(x, base + top, z, 1.35, this.wood);
               if (Math.abs(x) >= 8) {
                  for (int y = base + 1; y < base + top; y++) {
                     this.put(x, y, z, this.wood);
                  }
               }
            }
         }
      }
   }

   public BlockPos center() {
      return this.anchor;
   }
}
