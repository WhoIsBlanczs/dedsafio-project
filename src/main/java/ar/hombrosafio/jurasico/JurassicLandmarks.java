package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.jurasico.JurassicTerrain.CaveKind;
import ar.hombrosafio.jurasico.JurassicTerrain.Caves;
import ar.hombrosafio.jurasico.JurassicTerrain.Column;
import ar.hombrosafio.jurasico.JurassicTerrain.Landmark;
import ar.hombrosafio.jurasico.JurassicTerrain.Opening;
import ar.hombrosafio.jurasico.JurassicTerrain.Region;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class JurassicLandmarks {
   private JurassicLandmarks() {
   }

   private static boolean inside(ChunkAccess c, int x, int y, int z) {
      return x >= c.getPos().getMinBlockX()
         && x <= c.getPos().getMaxBlockX()
         && z >= c.getPos().getMinBlockZ()
         && z <= c.getPos().getMaxBlockZ()
         && y > 3
         && y < 280;
   }

   private static void put(ChunkAccess c, int x, int y, int z, BlockState state) {
      if (inside(c, x, y, z)) {
         BlockPos pos = new BlockPos(x, y, z);
         BlockState old = c.getBlockState(pos);
         if (old.getBlock() instanceof DoublePlantBlock) {
            BlockPos other = old.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            if (inside(c, other.getX(), other.getY(), other.getZ()) && c.getBlockState(other).is(old.getBlock())) {
               P.setBlockState(c, other, Blocks.AIR.defaultBlockState());
            }
         }

         P.setBlockState(c, pos, state);
      }
   }

   private static BlockState block(String name) {
      return JurassicContent.block(name).defaultBlockState();
   }

   public static void caveDetails(ChunkAccess c, long seed, Caves plan) {
      MutableBlockPos pos = new MutableBlockPos();

      for (int x = c.getPos().getMinBlockX(); x <= c.getPos().getMaxBlockX(); x++) {
         label145:
         for (int z = c.getPos().getMinBlockZ(); z <= c.getPos().getMaxBlockZ(); z++) {
            Column column = JurassicTerrain.column(seed, x, z);
            List<Opening> openings = plan.openings(x, z);
            if (!column.protectedArea()) {
               for (int y = 5; y < column.floor(); y++) {
                  pos.set(x, y, z);
                  if (c.getBlockState(pos).isAir()) {
                     long h = JurassicTerrain.hash(seed + y * 61L, x, z);
                     CaveKind kind = JurassicTerrain.kind(openings, y);
                     if (JurassicTerrain.open(openings, y)) {
                        BlockState below = c.getBlockState(pos.below());
                        BlockState above = c.getBlockState(pos.above());
                        boolean floor = below.is(JurassicContent.block("ancestral_rock"))
                           || below.is(JurassicContent.block("mossy_ancestral_rock"))
                           || below.is(JurassicContent.block("fossil_rock"))
                           || below.is(JurassicContent.block("pale_crystal_ore"));
                        if (floor && kind == CaveKind.CRYSTAL && Math.floorMod(h, 23) == 0) {
                           put(c, x, y, z, (BlockState)block("pale_crystal_cluster").setValue(AmethystClusterBlock.FACING, Direction.UP));
                        } else if (floor && kind == CaveKind.ROOTS && Math.floorMod(h, 45) == 0) {
                           put(c, x, y, z, Blocks.BROWN_MUSHROOM.defaultBlockState());
                        } else if (kind == CaveKind.ROOTS && !above.isAir() && above.getFluidState().isEmpty() && Math.floorMod(h, 37) == 0) {
                           for (int n = 0; n < 2 + Math.floorMod(h, 3) && y - n > 4 && c.getBlockState(new BlockPos(x, y - n, z)).isAir(); n++) {
                              put(c, x, y - n, z, block("giant_root"));
                           }
                        } else if (kind == CaveKind.CRYSTAL && !above.isAir() && above.getFluidState().isEmpty() && Math.floorMod(h, 41) == 0) {
                           put(c, x, y, z, (BlockState)block("pale_crystal_cluster").setValue(AmethystClusterBlock.FACING, Direction.DOWN));
                        } else if (kind == CaveKind.FOSSIL && !above.isAir() && above.getFluidState().isEmpty() && Math.floorMod(h, 71) == 0) {
                           put(
                              c,
                              x,
                              y,
                              z,
                              (BlockState)((BlockState)Blocks.POINTED_DRIPSTONE
                                    .defaultBlockState()
                                    .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN))
                                 .setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP)
                           );
                        }
                     }
                  }
               }

               if (column.region() == Region.WETLAND
                  && column.floor() < column.water()
                  && column.floor() > column.water() - 6
                  && Math.floorMod(JurassicTerrain.hash(seed + 4001L, x, z), 24) == 0) {
                  pos.set(x, column.water(), z);
                  if (c.getBlockState(pos).is(Blocks.WATER) && c.getBlockState(pos.above()).isAir()) {
                     put(c, x, column.water() + 1, z, Blocks.LILY_PAD.defaultBlockState());
                  }
               }

               if (column.river() > 0.6 && column.floor() < column.water()) {
                  Iterator var17 = Plane.HORIZONTAL.iterator();

                  Column next;
                  do {
                     if (!var17.hasNext()) {
                        continue label145;
                     }

                     Direction d = (Direction)var17.next();
                     next = JurassicTerrain.column(seed, x + d.getStepX(), z + d.getStepZ());
                  } while (!(next.river() > 0.5) || next.water() >= column.water() || next.floor() >= column.water() - 2);

                  c.markPosForPostprocessing(new BlockPos(x, column.water(), z));
               }
            }
         }
      }
   }

   public static void decorate(ChunkAccess c, long seed) {
      for (Landmark feature : JurassicTerrain.landmarks(
         seed, c.getPos().getMinBlockX(), c.getPos().getMinBlockZ(), c.getPos().getMaxBlockX(), c.getPos().getMaxBlockZ()
      )) {
         JurassicLandmarks.Builder b = new JurassicLandmarks.Builder(c, seed, feature);
         switch (feature.kind()) {
            case FALLEN_LOG:
               b.log();
               break;
            case FOSSIL:
               b.fossil();
               break;
            case NEST:
               b.nest();
               break;
            case MINING_CAMP:
               b.camp();
               break;
            case ARCH:
               b.arch();
         }
      }
   }

   private static final class Builder {
      final ChunkAccess chunk;
      final long seed;
      final Landmark f;

      Builder(ChunkAccess c, long seed, Landmark f) {
         this.chunk = c;
         this.seed = seed;
         this.f = f;
      }

      int wx(int x, int z) {
         return this.f.x() + switch (this.f.rotation()) {
            case 1 -> -z;
            case 2 -> -x;
            case 3 -> z;
            default -> x;
         };
      }

      int wz(int x, int z) {
         return this.f.z() + switch (this.f.rotation()) {
            case 1 -> x;
            case 2 -> -z;
            case 3 -> -x;
            default -> z;
         };
      }

      void at(int x, int y, int z, BlockState state) {
         JurassicLandmarks.put(this.chunk, this.wx(x, z), this.f.y() + y, this.wz(x, z), state);
      }

      void at(int x, int y, int z, Block state) {
         this.at(x, y, z, state.defaultBlockState());
      }

      BlockState wood(String name, Axis axis) {
         if (axis != Axis.Y && this.f.rotation() % 2 == 1) {
            axis = axis == Axis.X ? Axis.Z : Axis.X;
         }

         return (BlockState)JurassicLandmarks.block(name).setValue(RotatedPillarBlock.AXIS, axis);
      }

      void support(int x, int z, int top, BlockState material) {
         int start = JurassicTerrain.floor(this.seed, this.wx(x, z), this.wz(x, z)) - this.f.y() + 1;

         for (int y = start; y <= top; y++) {
            this.at(x, y, z, material);
         }
      }

      void clear(int x, int z, int low, int high) {
         for (int y = low; y <= high; y++) {
            this.at(x, y, z, Blocks.AIR);
         }
      }

      void log() {
         String species = JurassicTerrain.column(this.seed, this.f.x(), this.f.z()).region() == Region.AMBER_GROVE ? "resin" : "pod";
         int length = 8 + Math.floorMod(this.f.key(), 5);

         for (int x = -length / 2; x <= length / 2; x++) {
            int y = JurassicTerrain.floor(this.seed, this.wx(x, 0), this.wz(x, 0)) - this.f.y() + 1;
            this.at(x, y, 0, this.wood(species + "_log", Axis.X));
            this.at(x, y + 1, 0, this.wood(species + "_log", Axis.X));
            if (Math.floorMod(JurassicTerrain.hash(this.f.key(), x, 1), 3) == 0) {
               this.at(x, y + 2, 0, Blocks.MOSS_CARPET);
            }
         }

         int branchY = JurassicTerrain.floor(this.seed, this.wx(1, 0), this.wz(1, 0)) - this.f.y() + 2;

         for (int z = 1; z <= 3; z++) {
            this.at(1, branchY, z, this.wood(species + "_log", Axis.Z));
         }
      }

      void fossil() {
         for (int x = -5; x <= 5; x++) {
            this.support(x, 0, 0, JurassicLandmarks.block("fossil_rock"));
            this.at(x, 1, 0, (BlockState)Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, this.f.rotation() % 2 == 0 ? Axis.X : Axis.Z));
         }

         for (int x = -4; x <= 4; x += 2) {
            for (int sign : new int[]{-1, 1}) {
               this.at(x, 1, sign, Blocks.BONE_BLOCK);
               this.at(x, 2, sign, Blocks.BONE_BLOCK);
               this.at(x, 2, sign * 2, Blocks.BONE_BLOCK);
               this.at(x, 3, sign * 2, Blocks.BONE_BLOCK);
               this.at(x, 3, sign * 3, Blocks.BONE_BLOCK);
               this.at(x, 0, sign * 3, JurassicLandmarks.block("fossil_rock"));
            }
         }

         for (int x = 6; x <= 7; x++) {
            for (int z = -1; z <= 1; z++) {
               this.at(x, 1, z, z == 0 && x == 7 ? JurassicLandmarks.block("fossil_rock") : Blocks.BONE_BLOCK.defaultBlockState());
            }
         }

         this.at(-6, 0, 0, JurassicLandmarks.block("fossil_rock"));
         this.at(-7, 0, 0, JurassicLandmarks.block("fossil_rock"));
      }

      void nest() {
         for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
               double r = Math.hypot(x, z);
               if (!(r > 4.4)) {
                  this.support(x, z, 0, Blocks.PACKED_MUD.defaultBlockState());
                  this.at(x, 0, z, Blocks.PACKED_MUD);
                  this.clear(x, z, 1, 4);
                  if (r > 3.0) {
                     this.at(x, 1, z, this.wood("giant_root", Math.abs(x) > Math.abs(z) ? Axis.X : Axis.Z));
                  }
               }
            }
         }

         this.at(0, 1, 0, JurassicLandmarks.block("amber_block"));
         this.at(-2, 1, 1, JurassicLandmarks.block("ancestral_dung"));
         this.at(2, 1, -1, JurassicLandmarks.block("ancestral_dung"));
      }

      void camp() {
         for (int x = -5; x <= 5; x++) {
            for (int z = -4; z <= 4; z++) {
               this.support(x, z, 0, this.wood("resin_log", Axis.Y));
               this.at(x, 0, z, Blocks.SPRUCE_PLANKS);
               this.clear(x, z, 1, 6);
            }
         }

         for (int x : new int[]{-4, 4}) {
            for (int z : new int[]{-3, 3}) {
               for (int y = 1; y <= 4; y++) {
                  this.at(x, y, z, Blocks.SPRUCE_LOG);
               }
            }
         }

         for (int x = -5; x <= 5; x++) {
            for (int z = -4; z <= 1; z++) {
               if (Math.floorMod(JurassicTerrain.hash(this.f.key(), x, z), 11) != 0) {
                  this.at(x, 5, z, Blocks.SPRUCE_SLAB);
               }
            }
         }

         for (int x = -4; x <= 4; x++) {
            this.at(x, 4, -3, this.wood("resin_log", Axis.X));
         }

         this.at(-3, 1, -2, Blocks.CRAFTING_TABLE);
         this.at(-1, 1, -2, Blocks.RAW_IRON_BLOCK);
         this.at(2, 1, -2, JurassicLandmarks.block("amber_ore"));
         this.at(0, 3, -3, (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

         for (int x = -3; x <= 3; x++) {
            this.at(
               x,
               1,
               3,
               (BlockState)Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, this.f.rotation() % 2 == 0 ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH)
            );
         }

         this.at(4, 1, -2, Blocks.COBWEB);
         this.at(-4, 2, -3, Blocks.COBWEB);
      }

      void arch() {
         for (int x = -9; x <= 9; x++) {
            int top = 6 + (int)(5.0 * (1.0 - x * x / 81.0));

            for (int z = -2; z <= 2; z++) {
               if (Math.abs(x) >= 7) {
                  this.support(x, z, top, JurassicLandmarks.block("ancestral_rock"));
               }

               for (int y = top; y <= top + 2; y++) {
                  this.at(
                     x,
                     y,
                     z,
                     Math.floorMod(JurassicTerrain.hash(this.f.key() + y, x, z), 5) == 0
                        ? JurassicLandmarks.block("mossy_ancestral_rock")
                        : JurassicLandmarks.block("ancestral_rock")
                  );
               }
            }
         }
      }
   }
}
