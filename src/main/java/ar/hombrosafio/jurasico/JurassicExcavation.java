package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class JurassicExcavation {
   public static final int VERSION = 1;
   private final ServerLevel level;
   private final BlockPos origin;
   private final boolean jungle;
   private final LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap();

   private JurassicExcavation(ServerLevel level, BlockPos origin, boolean jungle) {
      this.level = level;
      this.origin = origin;
      this.jungle = jungle;
   }

   public static JurassicExcavation.Build surface(ServerLevel level, BlockPos bottom, int top) {
      JurassicExcavation b = new JurassicExcavation(level, bottom, false);
      int y = top - bottom.getY() - 1;
      b.rim(y);
      b.crane(-1, y);
      b.crane(1, y);
      b.shed(25, -5, y);
      b.supplies(-25, -5, y);
      b.track(20, 5, y);
      b.landing(y);
      int[] depths = new int[]{12, 27, 40, 52};
      Direction[] directions = new Direction[]{Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH};

      for (int i = 0; i < depths.length; i++) {
         if (top - depths[i] > bottom.getY() + 6) {
            b.gallery(directions[i], top - depths[i] - bottom.getY(), false);
         }
      }

      return b.build();
   }

   public static JurassicExcavation.Build exit(ServerLevel level, int x, int z) {
      JurassicExcavation b = new JurassicExcavation(level, new BlockPos(x, 0, z), true);
      b.rim(66);
      b.shed(-25, -5, 66);
      b.supplies(25, 7, 66);
      b.track(-21, 6, 66);
      b.gallery(Direction.EAST, 302, true);
      b.gallery(Direction.WEST, 302, true);
      b.gallery(Direction.NORTH, 290, true);

      for (int sign : new int[]{-1, 1}) {
         for (int zOff : new int[]{-4, 4}) {
            b.box(sign * 18, 300, zOff, sign * 18, 313, zOff, Blocks.SPRUCE_LOG.defaultBlockState());
         }

         for (int dx = 14; dx <= 23; dx++) {
            for (int zOff : new int[]{-4, 4}) {
               b.log(sign * dx, 313, zOff, Axis.X);
            }
         }

         for (int zOff = -4; zOff <= 4; zOff++) {
            b.log(sign * 18, 313, zOff, Axis.Z);
         }

         b.chainLamp(sign * 16, 311, 3, 2);
      }

      return b.build();
   }

   private void put(int x, int y, int z, Block block) {
      this.put(x, y, z, block.defaultBlockState());
   }

   private void put(int x, int y, int z, BlockState state) {
      this.blocks.put(this.origin.offset(x, y, z), state);
   }

   private void box(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
      for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
         for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
               this.put(x, y, z, s);
            }
         }
      }
   }

   private void log(int x, int y, int z, Axis axis) {
      this.put(x, y, z, (BlockState)Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
   }

   private void clear(int x1, int y1, int z1, int x2, int y2, int z2) {
      this.box(x1, y1, z1, x2, y2, z2, Blocks.AIR.defaultBlockState());
   }

   private void foundation(int x, int y, int z) {
      for (int d = 1; d <= 9; d++) {
         BlockState state = this.level.getBlockState(this.origin.offset(x, y - d, z));
         if (state.isSolid() && !state.is(BlockTags.LEAVES)) {
            break;
         }

         this.put(x, y - d, z, d < 3 ? Blocks.COBBLESTONE : Blocks.SPRUCE_LOG);
      }
   }

   private void deck(int x1, int x2, int z1, int z2, int y) {
      this.clear(x1, y + 1, z1, x2, y + 24, z2);

      for (int x = x1 - 1; x <= x2 + 1; x++) {
         for (int z = z1 - 1; z <= z2 + 1; z++) {
            for (int h = 6; h <= 24; h++) {
               BlockState state = this.level.getBlockState(this.origin.offset(x, y + h, z));
               if (state.is(BlockTags.LEAVES) || mushroom(state)) {
                  this.put(x, y + h, z, Blocks.AIR);
               }
            }
         }
      }

      this.box(x1, y, z1, x2, y, z2, Blocks.SPRUCE_PLANKS.defaultBlockState());

      for (int x : new int[]{x1, x2}) {
         for (int z : new int[]{z1, z2}) {
            this.foundation(x, y, z);
         }
      }
   }

   private void rim(int y) {
      for (int x = -25; x <= 25; x++) {
         for (int z = -25; z <= 25; z++) {
            double r = Math.hypot(x, z);
            long h = JurassicChunkGenerator.hash(this.level.getSeed(), this.origin.getX() + x, this.origin.getZ() + z);
            int ground = y;
            if (r >= 18.2 && r < 22.5) {
               if (!this.jungle) {
                  int actual;
                  for (actual = this.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, this.origin.getX() + x, this.origin.getZ() + z) - this.origin.getY() - 1;
                     actual > y - 12;
                     actual--
                  ) {
                     BlockState aboveGround = this.level.getBlockState(this.origin.offset(x, actual, z));
                     if (!aboveGround.is(BlockTags.LOGS) && !aboveGround.is(BlockTags.LEAVES) && !mushroom(aboveGround)) {
                        break;
                     }
                  }

                  ground = Math.clamp(actual, y - 9, y + 3);
               }

               this.put(x, ground, z, Math.floorMod(h, 9) == 0 ? Blocks.GRAVEL : (Math.floorMod(h, 5) == 0 ? Blocks.ROOTED_DIRT : Blocks.COARSE_DIRT));
               this.clear(x, ground + 1, z, x, ground + 2, z);
            }

            if (r >= 18.2 && r < 19.15 && Math.abs(x) > 4 && Math.abs(z) > 4 && Math.floorMod(h, 17) > 1) {
               this.put(x, ground, z, Blocks.SPRUCE_PLANKS);
               this.put(x, ground + 1, z, Blocks.SPRUCE_FENCE);
               this.foundation(x, ground, z);
               if (Math.floorMod(h, 31) == 0) {
                  this.put(x, ground + 2, z, Blocks.LANTERN);
               }
            }
         }
      }
   }

   private void crane(int sign, int y) {
      int x = sign * 21;
      this.deck(Math.min(sign * 13, sign * 24), Math.max(sign * 13, sign * 24), -3, 3, y);

      for (int z : new int[]{-3, 3}) {
         for (int height = 1; height <= 7; height++) {
            this.log(x, y + height, z, Axis.Y);
         }

         for (int dx = 14; dx <= 23; dx++) {
            this.log(sign * dx, y + 7, z, Axis.X);
         }
      }

      for (int z = -3; z <= 3; z++) {
         this.log(sign * 14, y + 7, z, Axis.Z);
      }

      for (int dy = 4; dy <= 6; dy++) {
         this.put(sign * 14, y + dy, 0, Blocks.CHAIN);
      }

      for (int z = -2; z <= 2; z++) {
         if (z != 0) {
            this.put(sign * 14, y + 3, z, Blocks.SPRUCE_FENCE);
         }
      }

      this.put(x, y + 1, -2, Blocks.GRINDSTONE);
      this.put(x, y + 1, 2, Blocks.BARREL);

      for (int dx = 17; dx <= 24; dx++) {
         for (int z : new int[]{-3, 3}) {
            this.put(sign * dx, y + 1, z, Blocks.SPRUCE_FENCE);
         }
      }

      this.chainLamp(sign * 19, y + 6, -3, 1);
      this.chainLamp(sign * 19, y + 6, 3, 1);
   }

   private void shed(int x, int z, int y) {
      this.deck(x - 4, x + 4, z - 4, z + 4, y);

      for (int dx : new int[]{-4, 4}) {
         for (int dz : new int[]{-4, 4}) {
            for (int h = 1; h <= 4; h++) {
               this.log(x + dx, y + h, z + dz, Axis.Y);
            }
         }
      }

      for (int dx = -4; dx <= 4; dx++) {
         this.log(x + dx, y + 4, z - 4, Axis.X);
         this.log(x + dx, y + 4, z + 4, Axis.X);
      }

      for (int dz = -4; dz <= 4; dz++) {
         this.log(x - 4, y + 4, z + dz, Axis.Z);
         this.log(x + 4, y + 4, z + dz, Axis.Z);
      }

      this.box(x - 3, y + 1, z - 4, x + 3, y + 2, z - 4, Blocks.SPRUCE_PLANKS.defaultBlockState());

      for (int dz = -5; dz <= 5; dz++) {
         for (int dx = -5; dx <= 5; dx++) {
            int h = 5 + (5 - Math.abs(dx)) / 3;
            this.put(x + dx, y + h, z + dz, (BlockState)Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
         }
      }

      this.put(x - 2, y + 1, z - 3, Blocks.BARREL);
      this.put(x - 1, y + 1, z - 3, Blocks.BARREL);
      this.put(x + 1, y + 1, z - 3, Blocks.CRAFTING_TABLE);
      this.put(x + 2, y + 1, z - 3, Blocks.FURNACE);
      this.put(x + 3, y + 1, z + 2, Blocks.CAULDRON);
      this.put(x - 3, y + 1, z + 2, Blocks.SMITHING_TABLE);
      this.chainLamp(x, y + 4, z, 1);

      for (int dx = -2; dx <= 2; dx++) {
         this.put(x + dx, y + 1, z - 4, Blocks.IRON_BARS);
      }
   }

   private void supplies(int x, int z, int y) {
      this.deck(x - 3, x + 3, z - 3, z + 3, y);

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 0; dz++) {
            this.log(x + dx, y + 1, z + dz, Axis.Z);
         }
      }

      for (int dx = -1; dx <= 1; dx++) {
         this.log(x + dx, y + 2, z - 1, Axis.Z);
      }

      for (int dz = 1; dz <= 2; dz++) {
         this.put(x - 2, y + 1, z + dz, Blocks.BARREL);
      }

      this.put(x + 2, y + 1, z + 2, Blocks.COMPOSTER);
      this.put(x + 1, y + 1, z + 2, Blocks.GRAVEL);
      this.put(x + 2, y + 2, z + 2, Blocks.LANTERN);
   }

   private void track(int x, int z, int y) {
      this.deck(x - 2, x + 2, z - 1, z + 10, y);

      for (int n = 0; n <= 9; n++) {
         this.put(x, y + 1, z + n, (BlockState)Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH));
      }

      for (int n = 2; n <= 6; n += 4) {
         this.put(x - 2, y + 1, z + n, Blocks.BARREL);
         this.put(x + 2, y + 1, z + n, Blocks.COAL_BLOCK);
      }

      this.put(x, y + 1, z + 6, Blocks.HOPPER);

      for (int sign : new int[]{-1, 1}) {
         this.put(
            x + sign,
            y + 1,
            z + 6,
            (BlockState)((BlockState)Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true))
               .setValue(TrapDoorBlock.FACING, sign < 0 ? Direction.WEST : Direction.EAST)
         );
      }

      this.put(x, y + 2, z + 6, Blocks.RAW_COPPER_BLOCK);

      for (int dx = -2; dx <= 2; dx++) {
         this.log(x + dx, y + 1, z + 10, Axis.X);
      }
   }

   private void landing(int y) {
      this.clear(19, y + 1, -1, 21, y + 3, 1);
      this.box(19, y, -1, 21, y, 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
   }

   private void local(Direction d, int u, int y, int r, BlockState state) {
      this.put(d.getStepX() * r - d.getStepZ() * u, y, d.getStepZ() * r + d.getStepX() * u, state);
   }

   private void local(Direction d, int u, int y, int r, Block block) {
      this.local(d, u, y, r, block.defaultBlockState());
   }

   private void gallery(Direction d, int y, boolean roof) {
      for (int r = 12; r <= 24; r++) {
         for (int u = -4; u <= 4; u++) {
            this.local(d, u, y, r, r < 19 ? Blocks.SPRUCE_PLANKS : Blocks.COBBLESTONE);

            for (int h = 1; h <= 4; h++) {
               this.local(d, u, y + h, r, Blocks.AIR);
            }

            if (r >= 16 && Math.abs(u) >= 3) {
               this.local(d, u, y + 4, r, JurassicContent.block(roof ? "mossy_ancestral_rock" : "ancestral_rock"));
            }
         }
      }

      for (int r : new int[]{16, 20, 24}) {
         for (int u : new int[]{-3, 3}) {
            for (int h = 1; h <= 3; h++) {
               this.local(d, u, y + h, r, Blocks.SPRUCE_LOG);
            }
         }

         for (int u = -3; u <= 3; u++) {
            this.local(
               d, u, y + 4, r, (BlockState)Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, d.getAxis() == Axis.X ? Axis.Z : Axis.X)
            );
         }
      }

      for (int u = -2; u <= 2; u++) {
         for (int h = 1; h <= 3; h++) {
            Block material = Math.floorMod(JurassicChunkGenerator.hash(this.level.getSeed() + h, this.origin.getX() + u, d.ordinal()), 4) == 0
               ? (this.jungle ? JurassicContent.block(h == 2 ? "amber_ore" : "pale_crystal_ore") : (h == 2 ? Blocks.COPPER_ORE : Blocks.IRON_ORE))
               : JurassicContent.block(this.jungle ? "fossil_rock" : "ancestral_rock");
            this.local(d, u, y + h, 25, material);
         }
      }

      for (int u = -4; u <= 4; u++) {
         if (Math.abs(u) > 1) {
            this.local(d, u, y + 1, 12, Blocks.SPRUCE_FENCE);
         }
      }

      for (int r = 13; r <= 18; r++) {
         for (int u : new int[]{-4, 4}) {
            this.local(d, u, y + 1, r, Blocks.SPRUCE_FENCE);
         }
      }

      for (int r = 17; r <= 23; r++) {
         this.local(
            d,
            0,
            y + 1,
            r,
            (BlockState)Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, d.getAxis() == Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH)
         );
      }

      this.local(d, -2, y + 1, 22, Blocks.BARREL);
      this.local(d, 2, y + 1, 22, Blocks.RAW_IRON_BLOCK);
      this.local(d, -2, y + 3, 20, (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
      this.local(d, 2, y + 3, 16, (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

      for (int u : new int[]{-4, 4}) {
         for (int n = 0; n < 5; n++) {
            this.local(d, u, y - 1 - n, 12 + n, Blocks.SPRUCE_LOG);
         }
      }

      for (int h = 1; h <= 3; h++) {
         this.local(d, 2, y + h, 24, (BlockState)Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, d.getOpposite()));
      }
   }

   private void chainLamp(int x, int y, int z, int length) {
      for (int n = 0; n < length; n++) {
         this.put(x, y - n, z, Blocks.CHAIN);
      }

      this.put(x, y - length, z, (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
   }

   private JurassicExcavation.Build build() {
      for (Entry<BlockPos, BlockState> e : this.blocks.entrySet()) {
         if (((BlockState)e.getValue()).getBlock() instanceof FenceBlock) {
            BlockState state = (BlockState)e.getValue();
            Direction[] ds = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
            List<BooleanProperty> properties = List.of(FenceBlock.NORTH, FenceBlock.EAST, FenceBlock.SOUTH, FenceBlock.WEST);

            for (int i = 0; i < ds.length; i++) {
               BlockState adjacent = (BlockState)this.blocks.get(((BlockPos)e.getKey()).relative(ds[i]));
               state = (BlockState)state.setValue(
                  (Property)properties.get(i), adjacent != null && !adjacent.isAir() && (adjacent.isSolid() || adjacent.getBlock() instanceof FenceBlock)
               );
            }

            e.setValue(state);
         }
      }

      return new JurassicExcavation.Build(this.level, new ArrayList(this.blocks.entrySet()));
   }

   private static boolean canReplace(ServerLevel level, BlockPos p, BlockState s) {
      if (s.hasBlockEntity()) {
         return false;
      }

      if (!s.isAir() && !s.canBeReplaced() && !s.is(BlockTags.LEAVES) && !mushroom(s) && !s.is(BlockTags.BASE_STONE_OVERWORLD) && !s.is(BlockTags.DIRT)) {
         if (!s.is(Blocks.GRASS_BLOCK)
            && !s.is(Blocks.PODZOL)
            && !s.is(Blocks.MYCELIUM)
            && !s.is(Blocks.DIRT_PATH)
            && !s.is(Blocks.MOSS_BLOCK)
            && !s.is(Blocks.GRAVEL)
            && !s.is(Blocks.SAND)
            && !s.is(Blocks.CLAY)
            && !s.is(Blocks.WATER)
            && !s.is(Blocks.COPPER_ORE)
            && !s.is(Blocks.IRON_ORE)
            && !s.is(Blocks.COAL_ORE)) {
            for (String id : new String[]{
               "ancestral_rock", "mossy_ancestral_rock", "fossil_rock", "amber_ore", "pale_crystal_ore", "jurassic_grass_block", "ancestral_soil"
            }) {
               if (s.is(JurassicContent.block(id))) {
                  return true;
               }
            }

            return false;
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   private static boolean mushroom(BlockState state) {
      return state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(Blocks.MUSHROOM_STEM);
   }

   public static final class Build {
      private final ServerLevel level;
      private final List<Entry<BlockPos, BlockState>> blocks;
      private int cursor;

      Build(ServerLevel level, List<Entry<BlockPos, BlockState>> blocks) {
         this.level = level;
         this.blocks = blocks;
      }

      public boolean step() {
         int end = Math.min(this.blocks.size(), this.cursor + 768);

         while (this.cursor < end) {
            Entry<BlockPos, BlockState> e = (Entry<BlockPos, BlockState>)this.blocks.get(this.cursor++);
            BlockPos p = (BlockPos)e.getKey();
            BlockState old = this.level.getBlockState(p);
            BlockState desired = (BlockState)e.getValue();
            if (p.getY() >= P.getMinY(this.level)
               && p.getY() <= P.getMaxY(this.level)
               && !old.equals(desired)
               && JurassicExcavation.canReplace(this.level, p, old)
               && !old.is(JurassicContent.block("rope"))
               && !old.is(JurassicContent.block("transition_mist"))) {
               this.level.setBlock(p, desired, 2);
            }
         }

         return this.cursor >= this.blocks.size();
      }

      public int size() {
         return this.blocks.size();
      }
   }
}
