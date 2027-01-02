package ar.hombrosafio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public final class MerchantWorkshopPiece extends StructurePiece {
   public static final int WIDTH = 37;
   public static final int HEIGHT = 26;
   public static final int DEPTH = 35;
   private static final int[][] BAYS = new int[][]{
      {7, 3, 11, Direction.EAST.get2DDataValue()},
      {29, 3, 11, Direction.WEST.get2DDataValue()},
      {7, 3, 23, Direction.EAST.get2DDataValue()},
      {29, 3, 23, Direction.WEST.get2DDataValue()},
      {18, 4, 28, Direction.SOUTH.get2DDataValue()}
   };
   private static final int[][] DILITIO_SCATTER_SITES = new int[][]{
      {9, 2, 7},
      {27, 2, 7},
      {12, 2, 8},
      {24, 2, 8},
      {9, 2, 14},
      {27, 2, 14},
      {13, 2, 13},
      {23, 2, 13},
      {13, 2, 18},
      {23, 2, 18},
      {9, 2, 20},
      {27, 2, 20},
      {7, 2, 26},
      {29, 2, 26},
      {10, 2, 28},
      {26, 2, 28},
      {5, 10, 9},
      {31, 10, 9},
      {5, 10, 15},
      {31, 10, 15},
      {5, 10, 22},
      {31, 10, 22},
      {11, 10, 29},
      {25, 10, 29}
   };
   private final int merchantCount;
   private final long seed;

   public MerchantWorkshopPiece(int x, int y, int z, Direction direction) {
      this(x, y, z, direction, 2 + Math.floorMod(mixSeed(x, y, z), 4), mixSeed(x, y, z));
   }

   public MerchantWorkshopPiece(int x, int y, int z, Direction direction, int merchantCount, long seed) {
      super(MerchantWorkshop.PIECE_TYPE, 0, makeBoundingBox(x, y, z, direction, 37, 26, 35));
      this.setOrientation(direction);
      this.merchantCount = Math.clamp(merchantCount, 2, 5);
      this.seed = seed;
   }

   public MerchantWorkshopPiece(CompoundTag tag) {
      super(MerchantWorkshop.PIECE_TYPE, tag);
      long fallback = mixSeed(this.boundingBox.minX(), this.boundingBox.minY(), this.boundingBox.minZ());
      this.seed = tag.getLongOr("Seed", fallback);
      this.merchantCount = Math.clamp(tag.getIntOr("Merchants", 2 + Math.floorMod(this.seed, 4)), 2, 5);
   }

   private static long mixSeed(int x, int y, int z) {
      long h = x * 341873128712L ^ z * 132897987541L ^ y * 42317861L ^ 25214903917L;
      h = (h ^ h >>> 33) * -49064778989728563L;
      return h ^ h >>> 33;
   }

   public int merchantCount() {
      return this.merchantCount;
   }

   protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      tag.putInt("Merchants", this.merchantCount);
      tag.putLong("Seed", this.seed);
   }

   public void postProcess(
      WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunk, BlockPos reference
   ) {
      BlockState air = Blocks.AIR.defaultBlockState();
      BlockState black = ((Block)Blocks.CONCRETE.pick(DyeColor.BLACK)).defaultBlockState();
      BlockState trim = ((Block)Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY)).defaultBlockState();
      BlockState green = ((Block)Blocks.CONCRETE.pick(DyeColor.LIME)).defaultBlockState();
      BlockState darkGreen = ((Block)Blocks.CONCRETE.pick(DyeColor.GREEN)).defaultBlockState();
      BlockState cyan = ((Block)Blocks.CONCRETE.pick(DyeColor.CYAN)).defaultBlockState();
      BlockState metal = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
      BlockState brick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
      BlockState tile = Blocks.DEEPSLATE_TILES.defaultBlockState();
      BlockState frame = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
      BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
      BlockState prismarine = Blocks.DARK_PRISMARINE.defaultBlockState();
      BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
      BlockState limeGlass = ((Block)Blocks.STAINED_GLASS.pick(DyeColor.LIME)).defaultBlockState();
      BlockState cyanGlass = ((Block)Blocks.STAINED_GLASS.pick(DyeColor.CYAN)).defaultBlockState();
      BlockState limePane = ((Block)Blocks.STAINED_GLASS_PANE.pick(DyeColor.LIME)).defaultBlockState();
      BlockState bars = Blocks.IRON_BARS.defaultBlockState();
      BlockState chain = Blocks.IRON_CHAIN.defaultBlockState();
      BlockState lodestone = Blocks.LODESTONE.defaultBlockState();
      BlockState dilitio = MerchantWorkshop.DILITIO_BLOCK.defaultBlockState();
      BlockState rodUp = (BlockState)Blocks.END_ROD.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP);
      BlockState rodDown = (BlockState)Blocks.END_ROD.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.DOWN);
      this.box(level, chunkBB, 0, 1, 0, 36, 25, 34, air);

      for (int x = 0; x < 37; x++) {
         for (int z = 0; z < 35; z++) {
            if (x + z >= 4 && 36 - x + z >= 4 && x + (34 - z) >= 4 && 36 - x + (34 - z) >= 4) {
               boolean border = x == 0 || x == 36 || z == 0 || z == 34 || x + z == 4 || 36 - x + z == 4 || x + (34 - z) == 4 || 36 - x + (34 - z) == 4;
               this.placeBlock(level, border ? black : tile, x, 0, z, chunkBB);
               this.fillColumnDown(level, metal, x, -1, z, chunkBB);
            }
         }
      }

      this.box(level, chunkBB, 5, 0, 1, 31, 0, 1, green);
      this.box(level, chunkBB, 5, 0, 33, 31, 0, 33, green);
      this.box(level, chunkBB, 1, 0, 5, 1, 0, 29, green);
      this.box(level, chunkBB, 35, 0, 5, 35, 0, 29, green);

      for (int x : new int[]{6, 12, 24, 30}) {
         this.placeBlock(level, lantern, x, 0, 1, chunkBB);
         this.placeBlock(level, lantern, x, 0, 33, chunkBB);
      }

      this.box(level, chunkBB, 2, 1, 4, 34, 1, 32, tile);
      this.box(level, chunkBB, 3, 1, 5, 33, 1, 31, metal);
      BlockState stepNorth = (BlockState)Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);

      for (int z = 0; z <= 3; z++) {
         this.box(level, chunkBB, 14, 0, z, 22, 0, z, brick);
         if (z >= 1) {
            this.box(level, chunkBB, 14, 1, z, 22, 1, z, z == 1 ? stepNorth : metal);
         }

         this.placeBlock(level, black, 13, 1, z, chunkBB);
         this.placeBlock(level, black, 23, 1, z, chunkBB);
         this.placeBlock(level, z % 2 == 0 ? green : lantern, 13, 2, z, chunkBB);
         this.placeBlock(level, z % 2 == 0 ? green : lantern, 23, 2, z, chunkBB);
      }

      for (int px : new int[]{8, 26}) {
         this.box(level, chunkBB, px, 1, 1, px + 2, 11, 3, black);
         this.box(level, chunkBB, px, 1, 1, px + 2, 1, 3, trim);
         this.box(level, chunkBB, px, 6, 1, px + 2, 6, 3, trim);
         this.box(level, chunkBB, px, 11, 1, px + 2, 11, 3, quartz);
         this.box(level, chunkBB, px + 1, 2, 1, px + 1, 10, 1, lantern);
         this.box(level, chunkBB, px + 1, 2, 1, px + 1, 10, 1, limeGlass);
         this.placeBlock(level, lantern, px + 1, 2, 2, chunkBB);
         this.placeBlock(level, lantern, px + 1, 9, 2, chunkBB);
         this.placeBlock(level, lodestone, px + 1, 12, 2, chunkBB);
         this.placeBlock(level, rodUp, px + 1, 13, 2, chunkBB);
         this.placeBlock(level, rodUp, px + 1, 14, 2, chunkBB);
      }

      this.box(level, chunkBB, 3, 2, 4, 33, 16, 32, black);
      this.box(level, chunkBB, 4, 2, 5, 32, 15, 31, air);
      this.box(level, chunkBB, 3, 2, 4, 33, 2, 32, brick);
      this.box(level, chunkBB, 4, 2, 5, 32, 2, 31, air);
      this.box(level, chunkBB, 3, 9, 4, 33, 9, 32, trim);
      this.box(level, chunkBB, 4, 9, 5, 32, 9, 31, air);
      this.box(level, chunkBB, 3, 16, 4, 33, 16, 32, trim);
      this.box(level, chunkBB, 4, 16, 5, 32, 16, 31, air);

      for (int z : new int[]{6, 12, 18, 24, 30}) {
         for (int wx : new int[]{2, 34}) {
            this.box(level, chunkBB, wx, 1, z, wx, 16, z + 1, brick);
            this.placeBlock(level, quartz, wx, 5, z, chunkBB);
            this.placeBlock(level, quartz, wx, 12, z, chunkBB);
            this.placeBlock(level, green, wx, 2, z, chunkBB);
            this.placeBlock(level, green, wx, 15, z, chunkBB);
         }
      }

      for (int z : new int[]{8, 14, 20, 26}) {
         for (int wx : new int[]{3, 33}) {
            this.box(level, chunkBB, wx, 4, z, wx, 14, z + 2, limeGlass);
            this.box(level, chunkBB, wx, 4, z + 1, wx, 14, z + 1, cyanGlass);
            this.placeBlock(level, lantern, wx, 3, z + 1, chunkBB);
            this.placeBlock(level, lantern, wx, 15, z + 1, chunkBB);
         }
      }

      for (int x : new int[]{8, 16, 24}) {
         this.box(level, chunkBB, x, 4, 32, x + 4, 14, 32, limeGlass);
         this.box(level, chunkBB, x + 1, 5, 32, x + 3, 13, 32, prismarine);
         this.box(level, chunkBB, x + 2, 5, 32, x + 2, 13, 32, lantern);
      }

      this.box(level, chunkBB, 13, 2, 4, 23, 8, 4, trim);
      this.box(level, chunkBB, 14, 2, 4, 22, 8, 4, frame);
      this.box(level, chunkBB, 14, 3, 3, 14, 7, 3, lantern);
      this.box(level, chunkBB, 22, 3, 3, 22, 7, 3, lantern);
      this.box(level, chunkBB, 14, 8, 3, 22, 8, 3, green);
      this.box(level, chunkBB, 15, 2, 3, 21, 7, 5, air);
      this.box(level, chunkBB, 10, 10, 3, 26, 20, 6, black);
      this.box(level, chunkBB, 11, 11, 2, 25, 19, 2, trim);
      this.box(level, chunkBB, 12, 12, 2, 24, 18, 2, prismarine);
      this.box(level, chunkBB, 13, 13, 2, 23, 13, 2, darkGreen);
      this.placeBlock(level, green, 16, 13, 2, chunkBB);
      this.placeBlock(level, lantern, 18, 13, 2, chunkBB);
      this.placeBlock(level, green, 20, 13, 2, chunkBB);

      for (int ex : new int[]{14, 20}) {
         this.box(level, chunkBB, ex, 15, 2, ex + 2, 17, 2, green);
         this.placeBlock(level, lantern, ex + 1, 16, 2, chunkBB);
      }

      for (int sx : new int[]{8, 27}) {
         this.box(level, chunkBB, sx, 13, 4, sx + 1, 18, 5, trim);
         this.box(level, chunkBB, sx, 14, 4, sx + 1, 17, 5, green);
         this.placeBlock(level, lantern, sx, 15, 4, chunkBB);
         this.placeBlock(level, rodUp, sx, 19, 4, chunkBB);
         this.placeBlock(level, rodUp, sx, 20, 4, chunkBB);
      }

      this.box(level, chunkBB, 4, 17, 5, 32, 17, 31, brick);
      this.box(level, chunkBB, 6, 18, 6, 30, 18, 30, black);

      for (int sx : new int[]{7, 16, 25}) {
         this.box(level, chunkBB, sx, 17, 8, sx + 4, 18, 28, limeGlass);
         this.box(level, chunkBB, sx + 1, 17, 8, sx + 3, 18, 28, cyanGlass);

         for (int sz = 8; sz <= 28; sz += 4) {
            this.box(level, chunkBB, sx, 18, sz, sx + 4, 18, sz, frame);
            this.placeBlock(level, lantern, sx + 2, 17, sz, chunkBB);
         }
      }

      for (int tx : new int[]{6, 30}) {
         for (int tz : new int[]{12, 24}) {
            this.box(level, chunkBB, tx, 18, tz, tx, 21, tz, frame);
            this.placeBlock(level, lodestone, tx, 22, tz, chunkBB);
            this.placeBlock(level, lantern, tx, 23, tz, chunkBB);
            this.placeBlock(level, rodUp, tx, 24, tz, chunkBB);
            this.placeBlock(level, rodUp, tx, 25, tz, chunkBB);
         }
      }

      for (int z = 5; z <= 27; z++) {
         this.placeBlock(level, z % 2 == 0 ? lantern : green, 16, 1, z, chunkBB);
         this.placeBlock(level, limeGlass, 17, 1, z, chunkBB);
         this.placeBlock(level, quartz, 18, 1, z, chunkBB);
         this.placeBlock(level, limeGlass, 19, 1, z, chunkBB);
         this.placeBlock(level, z % 2 == 0 ? lantern : green, 20, 1, z, chunkBB);
      }

      for (int z : new int[]{11, 18, 23}) {
         for (int x = 6; x <= 30; x++) {
            this.placeBlock(level, x % 3 == 0 ? lantern : cyan, x, 1, z, chunkBB);
            this.placeBlock(level, limeGlass, x, 1, z, chunkBB);
         }
      }

      this.box(level, chunkBB, 15, 2, 15, 21, 2, 21, brick);
      this.box(level, chunkBB, 16, 2, 16, 20, 2, 20, frame);

      for (int rx : new int[]{15, 21}) {
         for (int rz : new int[]{15, 21}) {
            this.box(level, chunkBB, rx, 2, rz, rx, 6, rz, trim);
            this.placeBlock(level, lantern, rx, 4, rz, chunkBB);
            this.placeBlock(level, lodestone, rx, 7, rz, chunkBB);
            this.placeBlock(level, rodUp, rx, 8, rz, chunkBB);
         }
      }

      this.box(level, chunkBB, 17, 3, 17, 19, 8, 19, limeGlass);
      this.box(level, chunkBB, 18, 2, 18, 18, 8, 18, lantern);

      for (int ry = 2; ry <= 7; ry++) {
         this.placeBlock(level, dilitio, 18, ry, 17, chunkBB);
         this.placeBlock(level, dilitio, 18, ry, 19, chunkBB);
         this.placeBlock(level, dilitio, 17, ry, 18, chunkBB);
         this.placeBlock(level, dilitio, 19, ry, 18, chunkBB);
         if (ry % 2 == 1) {
            this.placeBlock(level, dilitio, 17, ry, 17, chunkBB);
            this.placeBlock(level, dilitio, 19, ry, 17, chunkBB);
            this.placeBlock(level, dilitio, 17, ry, 19, chunkBB);
            this.placeBlock(level, dilitio, 19, ry, 19, chunkBB);
         }
      }

      this.box(level, chunkBB, 16, 9, 16, 20, 9, 20, frame);
      this.box(level, chunkBB, 17, 10, 17, 19, 12, 19, black);
      this.box(level, chunkBB, 18, 9, 18, 18, 16, 18, lantern);

      for (int rx : new int[]{17, 19}) {
         for (int rz : new int[]{17, 19}) {
            this.box(level, chunkBB, rx, 13, rz, rx, 16, rz, chain);
         }
      }

      for (int gx : new int[]{11, 25}) {
         this.box(level, chunkBB, gx, 15, 6, gx, 15, 29, frame);
         this.box(level, chunkBB, gx, 14, 6, gx, 14, 29, bars);

         for (int gz : new int[]{9, 15, 21}) {
            this.placeBlock(level, lodestone, gx, 14, gz, chunkBB);
            this.placeBlock(level, chain, gx, 13, gz, chunkBB);
            this.placeBlock(level, Blocks.HOPPER.defaultBlockState(), gx, 12, gz, chunkBB);
            this.placeBlock(level, rodDown, gx, 11, gz, chunkBB);
         }
      }

      this.box(level, chunkBB, 4, 9, 7, 6, 9, 30, brick);
      this.box(level, chunkBB, 30, 9, 7, 32, 9, 30, brick);
      this.box(level, chunkBB, 4, 9, 27, 32, 9, 31, brick);
      this.box(level, chunkBB, 5, 9, 28, 31, 9, 30, metal);
      this.box(level, chunkBB, 6, 10, 7, 6, 10, 26, limePane);
      this.box(level, chunkBB, 30, 10, 7, 30, 10, 26, limePane);
      this.box(level, chunkBB, 7, 10, 27, 29, 10, 27, limePane);
      this.box(level, chunkBB, 12, 10, 27, 13, 11, 27, air);
      this.box(level, chunkBB, 23, 10, 27, 24, 11, 27, air);

      for (int step = 0; step < 7; step++) {
         int sy = 2 + step;
         int sz = 20 + step;

         for (int sx : new int[]{12, 23}) {
            this.box(level, chunkBB, sx, sy, sz, sx + 1, sy, sz, stepNorth);
            if (sy > 2) {
               this.box(level, chunkBB, sx, 2, sz, sx + 1, sy - 1, sz, brick);
            }
         }
      }

      this.box(level, chunkBB, 15, 10, 30, 21, 13, 31, prismarine);
      this.box(level, chunkBB, 16, 11, 30, 20, 12, 30, green);
      this.placeBlock(level, lantern, 18, 11, 30, chunkBB);

      for (int cx : new int[]{8, 14, 22, 28}) {
         this.box(level, chunkBB, cx, 10, 30, cx + 1, 12, 30, dilitio);
         this.box(level, chunkBB, cx, 10, 29, cx + 1, 12, 29, limeGlass);
         this.placeBlock(level, lantern, cx, 13, 30, chunkBB);
      }

      for (int vx : new int[]{5, 29}) {
         this.box(level, chunkBB, vx, 2, 6, vx + 2, 5, 8, black);
         this.box(level, chunkBB, vx, 2, 6, vx + 2, 2, 8, frame);
         this.box(level, chunkBB, vx, 6, 6, vx + 2, 6, 8, trim);
         this.box(level, chunkBB, vx + 1, 2, 7, vx + 1, 5, 7, dilitio);
         this.box(level, chunkBB, vx, 3, 6, vx + 2, 5, 6, limeGlass);
         this.box(level, chunkBB, vx, 3, 8, vx + 2, 5, 8, limeGlass);
         this.placeBlock(level, lantern, vx + 1, 6, 7, chunkBB);
      }

      this.placeWorkstation(level, chunkBB, 5, 2, 16, Direction.EAST, prismarine, green, lantern, frame, dilitio);
      this.placeWorkstation(level, chunkBB, 31, 2, 16, Direction.WEST, prismarine, green, lantern, frame, dilitio);
      this.box(level, chunkBB, 15, 2, 25, 21, 3, 30, brick);
      this.box(level, chunkBB, 16, 3, 26, 20, 3, 29, frame);

      for (int x = 16; x <= 20; x++) {
         this.placeBlock(level, stepNorth, x, 2, 24, chunkBB);
         this.placeBlock(level, stepNorth, x, 3, 25, chunkBB);
      }

      boolean[] activeBays = this.selectMerchantBays();

      for (int i = 0; i < BAYS.length; i++) {
         int bx = BAYS[i][0];
         int by = BAYS[i][1];
         int bz = BAYS[i][2];
         Direction facing = Direction.from2DDataValue(BAYS[i][3]);
         this.buildStasisPod(level, chunkBB, bx, by, bz, facing, activeBays[i], frame, trim, black, green, lantern, limeGlass, dilitio, rodDown);
      }

      this.scatterDilitio(level, chunkBB, dilitio, lantern, limeGlass, frame);
   }

   private void placeWorkstation(
      WorldGenLevel level,
      BoundingBox chunkBB,
      int x,
      int y,
      int z,
      Direction facing,
      BlockState prismarine,
      BlockState green,
      BlockState lantern,
      BlockState frame,
      BlockState dilitio
   ) {
      int wallX = facing == Direction.EAST ? x - 1 : x + 1;
      this.box(level, chunkBB, wallX, y + 1, z - 1, wallX, y + 4, z + 3, prismarine);
      this.box(level, chunkBB, wallX, y + 2, z, wallX, y + 3, z + 2, green);
      this.placeBlock(level, lantern, wallX, y + 2, z + 1, chunkBB);
      this.placeBlock(level, Blocks.SMITHING_TABLE.defaultBlockState(), x, y, z - 1, chunkBB);
      this.placeBlock(level, (BlockState)Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlastFurnaceBlock.FACING, facing), x, y, z, chunkBB);
      this.placeBlock(level, frame, x, y, z + 1, chunkBB);
      this.placeBlock(level, dilitio, x, y + 1, z + 1, chunkBB);
      this.placeBlock(level, (BlockState)Blocks.STONECUTTER.defaultBlockState().setValue(StonecutterBlock.FACING, facing), x, y, z + 2, chunkBB);
      this.placeBlock(level, (BlockState)Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, facing.getClockWise()), x, y, z + 3, chunkBB);
   }

   private void buildStasisPod(
      WorldGenLevel level,
      BoundingBox chunkBB,
      int x,
      int y,
      int z,
      Direction facing,
      boolean hasMerchant,
      BlockState frame,
      BlockState trim,
      BlockState black,
      BlockState green,
      BlockState lantern,
      BlockState limeGlass,
      BlockState dilitio,
      BlockState rodDown
   ) {
      this.box(level, chunkBB, x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, frame);
      this.placeBlock(level, lantern, x, y - 1, z, chunkBB);
      BlockState podStep = (BlockState)Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing.getOpposite());
      int frontX = x + facing.getStepX();
      int frontZ = z + facing.getStepZ();
      int backDx = -facing.getStepX();
      int backDz = -facing.getStepZ();
      int sideDx = facing.getClockWise().getStepX();
      int sideDz = facing.getClockWise().getStepZ();
      this.placeBlock(level, podStep, frontX, y - 1, frontZ, chunkBB);
      this.placeBlock(level, podStep, frontX + sideDx, y - 1, frontZ + sideDz, chunkBB);
      this.placeBlock(level, podStep, frontX - sideDx, y - 1, frontZ - sideDz, chunkBB);

      for (int dy = 0; dy <= 3; dy++) {
         int bx = x + backDx;
         int bz = z + backDz;
         this.placeBlock(level, dy != 1 && dy != 2 ? black : dilitio, bx, y + dy, bz, chunkBB);
         this.placeBlock(level, dy != 0 && dy != 3 ? limeGlass : trim, bx + sideDx, y + dy, bz + sideDz, chunkBB);
         this.placeBlock(level, dy != 0 && dy != 3 ? limeGlass : trim, bx - sideDx, y + dy, bz - sideDz, chunkBB);
         if (dy <= 2) {
            this.placeBlock(level, limeGlass, x + sideDx, y + dy, z + sideDz, chunkBB);
            this.placeBlock(level, limeGlass, x - sideDx, y + dy, z - sideDz, chunkBB);
         }
      }

      this.box(level, chunkBB, x - 1, y + 4, z - 1, x + 1, y + 4, z + 1, trim);
      this.placeBlock(level, green, frontX, y + 4, frontZ, chunkBB);
      this.placeBlock(level, lantern, x, y + 4, z, chunkBB);
      this.placeBlock(level, rodDown, x, y + 3, z, chunkBB);
      if (hasMerchant) {
         this.figure(level, chunkBB, x, y, z, facing);
      } else {
         this.placeBlock(level, dilitio, x, y, z, chunkBB);
         this.placeBlock(level, dilitio, x, y + 1, z, chunkBB);
      }
   }

   private boolean[] selectMerchantBays() {
      int[] order = new int[]{0, 1, 2, 3, 4};
      long s = this.seed ^ -7046029254386353131L;

      for (int i = order.length - 1; i > 0; i--) {
         s = s * 6364136223846793005L + 1442695040888963407L;
         int j = Math.floorMod(s >>> 32, i + 1);
         int tmp = order[i];
         order[i] = order[j];
         order[j] = tmp;
      }

      boolean[] active = new boolean[BAYS.length];

      for (int i = 0; i < this.merchantCount; i++) {
         active[order[i]] = true;
      }

      return active;
   }

   private void scatterDilitio(WorldGenLevel level, BoundingBox chunkBB, BlockState dilitio, BlockState lantern, BlockState limeGlass, BlockState frame) {
      long s = this.seed ^ -4658895280553007687L;

      for (int i = 0; i < DILITIO_SCATTER_SITES.length; i++) {
         s = s * 6364136223846793005L + 1442695040888963407L;
         if (i < 12 || Math.floorMod(s >>> 32, 10) < 7) {
            int x = DILITIO_SCATTER_SITES[i][0];
            int y = DILITIO_SCATTER_SITES[i][1];
            int z = DILITIO_SCATTER_SITES[i][2];
            int height = 1 + Math.floorMod(s >>> 40, 2);
            this.placeBlock(level, frame, x, y - 1, z, chunkBB);

            for (int dy = 0; dy < height; dy++) {
               this.placeBlock(level, dilitio, x, y + dy, z, chunkBB);
            }

            if (Math.floorMod(s >>> 48, 3) == 0) {
               this.placeBlock(level, limeGlass, x, y + height, z, chunkBB);
            } else if (Math.floorMod(s >>> 48, 3) == 1) {
               this.placeBlock(level, lantern, x, y - 1, z, chunkBB);
            }

            if (Math.floorMod(s >>> 52, 2) == 0) {
               this.placeBlock(level, dilitio, x, y, z + 1, chunkBB);
            }
         }
      }
   }

   private void box(WorldGenLevel level, BoundingBox chunkBB, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
      this.generateBox(level, chunkBB, x0, y0, z0, x1, y1, z1, state, state, false);
   }

   private void figure(WorldGenLevel level, BoundingBox chunkBB, int x, int y, int z, Direction localFacing) {
      BlockPos lower = this.getWorldPos(x, y, z).immutable();
      BlockPos upper = lower.above();
      if (chunkBB.isInside(lower) && chunkBB.isInside(upper)) {
         BlockState state = ((BlockState)GreenMerchants.DORMANT_BLOCK.defaultBlockState().setValue(DormantMerchantBlock.FACING, localFacing))
            .mirror(this.getMirror())
            .rotate(this.getRotation());
         int flags = 514;
         level.setBlock(lower, (BlockState)state.setValue(DormantMerchantBlock.HALF, DoubleBlockHalf.LOWER), flags);
         level.setBlock(upper, (BlockState)state.setValue(DormantMerchantBlock.HALF, DoubleBlockHalf.UPPER), flags);
      }
   }
}
