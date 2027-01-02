package com.nahuel.hombroafio.item;

import com.nahuel.hombroafio.block.ModBlocks;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class PrimordialElixirItem extends Item {
   public PrimordialElixirItem(Properties properties) {
      super(properties);
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      BlockPos pos = context.getClickedPos();
      BlockState state = level.getBlockState(pos);
      if (!level.isClientSide() && state.is(ModBlocks.ANCIENT_OBSIDIAN)) {
         if (this.trySpawnPortal(level, pos.relative(context.getClickedFace()))) {
            return InteractionResult.SUCCESS;
         }

         if (this.trySpawnPortal(level, pos)) {
            return InteractionResult.SUCCESS;
         }
      }

      return super.useOn(context);
   }

   private boolean trySpawnPortal(Level level, BlockPos pos) {
      for (Axis axis : new Axis[]{Axis.X, Axis.Z}) {
         Optional<PrimordialElixirItem.Portal> portal = PrimordialElixirItem.Portal.findEmptyPortalShape(level, pos, axis);
         if (portal.isPresent()) {
            ((PrimordialElixirItem.Portal)portal.get()).createPortalBlocks();
            return true;
         }
      }

      return false;
   }

   public static class Portal {
      private final Level level;
      private final Axis axis;
      private final Direction rightDir;
      private final Direction leftDir;
      private final BlockPos bottomLeft;
      private final int height;
      private final int width;

      public Portal(Level level, BlockPos bottomLeft, int width, int height, Axis axis) {
         this.level = level;
         this.bottomLeft = bottomLeft;
         this.width = width;
         this.height = height;
         this.axis = axis;
         this.rightDir = axis == Axis.X ? Direction.WEST : Direction.SOUTH;
         this.leftDir = axis == Axis.X ? Direction.EAST : Direction.NORTH;
      }

      public static Optional<PrimordialElixirItem.Portal> findEmptyPortalShape(Level level, BlockPos pos, Axis axis) {
         Direction rightDir = axis == Axis.X ? Direction.WEST : Direction.SOUTH;
         Direction leftDir = axis == Axis.X ? Direction.EAST : Direction.NORTH;

         int yDown;
         for (yDown = 0; yDown < 21; yDown++) {
            BlockPos p = pos.below(yDown);
            if (!level.getBlockState(p).isAir()) {
               if (!level.getBlockState(p).is(ModBlocks.ANCIENT_OBSIDIAN)) {
                  return Optional.empty();
               }
               break;
            }
         }

         if (yDown == 21) {
            return Optional.empty();
         }

         BlockPos bottomPos = pos.below(yDown - 1);

         int xLeft;
         for (xLeft = 0; xLeft < 21; xLeft++) {
            BlockPos p = bottomPos.relative(leftDir, xLeft);
            if (!level.getBlockState(p).isAir()) {
               if (!level.getBlockState(p).is(ModBlocks.ANCIENT_OBSIDIAN)) {
                  return Optional.empty();
               }
               break;
            }

            if (!level.getBlockState(p.below()).is(ModBlocks.ANCIENT_OBSIDIAN)) {
               return Optional.empty();
            }
         }

         if (xLeft == 21) {
            return Optional.empty();
         }

         BlockPos bottomLeft = bottomPos.relative(leftDir, xLeft - 1);

         int width;
         for (width = 0; width < 21; width++) {
            BlockPos p = bottomLeft.relative(rightDir, width);
            if (!level.getBlockState(p).isAir()) {
               if (!level.getBlockState(p).is(ModBlocks.ANCIENT_OBSIDIAN)) {
                  return Optional.empty();
               }
               break;
            }

            if (!level.getBlockState(p.below()).is(ModBlocks.ANCIENT_OBSIDIAN)) {
               return Optional.empty();
            }
         }

         if (width >= 2 && width <= 21) {
            int height = 0;
            boolean foundTop = false;

            while (height < 21) {
               boolean rowValid = true;

               for (int w = 0; w < width; w++) {
                  BlockPos p = bottomLeft.relative(rightDir, w).above(height);
                  if (!level.getBlockState(p).isAir()) {
                     rowValid = false;
                     break;
                  }
               }

               if (!rowValid) {
                  boolean allObsidian = true;

                  for (int w = 0; w < width; w++) {
                     BlockPos p = bottomLeft.relative(rightDir, w).above(height);
                     if (!level.getBlockState(p).is(ModBlocks.ANCIENT_OBSIDIAN)) {
                        allObsidian = false;
                        break;
                     }
                  }

                  if (!allObsidian) {
                     return Optional.empty();
                  }

                  foundTop = true;
                  break;
               }

               if (!level.getBlockState(bottomLeft.relative(leftDir, 1).above(height)).is(ModBlocks.ANCIENT_OBSIDIAN)) {
                  return Optional.empty();
               }

               if (!level.getBlockState(bottomLeft.relative(rightDir, width).above(height)).is(ModBlocks.ANCIENT_OBSIDIAN)) {
                  return Optional.empty();
               }

               height++;
            }

            return foundTop && height >= 3 && height <= 21
               ? Optional.of(new PrimordialElixirItem.Portal(level, bottomLeft, width, height, axis))
               : Optional.empty();
         } else {
            return Optional.empty();
         }
      }

      public void createPortalBlocks() {
         for (int w = 0; w < this.width; w++) {
            for (int h = 0; h < this.height; h++) {
               BlockPos p = this.bottomLeft.relative(this.rightDir, w).above(h);
               BlockState state = ModBlocks.JURASSIC_PORTAL.defaultBlockState();
               if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
                  state = (BlockState)state.setValue(BlockStateProperties.HORIZONTAL_AXIS, this.axis);
               } else if (state.hasProperty(BlockStateProperties.AXIS)) {
                  state = (BlockState)state.setValue(BlockStateProperties.AXIS, this.axis);
               }

               this.level.setBlock(p, state, 18);
            }
         }
      }
   }
}
