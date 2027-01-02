package ar.hombrosafio.space;

import ar.hombrosafio.SpawnProtection;
import ar.hombrosafio.dungeon.DungeonEdits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class LaunchPad extends Block {
   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 8);
   private static final ThreadLocal<Boolean> EDIT = ThreadLocal.withInitial(() -> false);

   public LaunchPad(Properties p) {
      super(p);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(PART, 4));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      b.add(new Property[]{PART});
   }

   public static BlockPos part(BlockPos base, int i) {
      return base.offset(i % 3 - 1, 0, i / 3 - 1);
   }

   public static BlockPos center(BlockPos pos, BlockState s) {
      int i = (Integer)s.getValue(PART);
      return pos.offset(1 - i % 3, 0, 1 - i / 3);
   }

   public static void edit(Runnable r) {
      boolean before = (Boolean)EDIT.get();
      EDIT.set(true);

      try {
         r.run();
      } finally {
         EDIT.set(before);
      }
   }

   public static boolean internal() {
      return (Boolean)EDIT.get();
   }

   public static boolean intact(Level l, BlockPos base) {
      for (int i = 0; i < 9; i++) {
         BlockPos p = part(base, i);
         if (!l.hasChunkAt(p)) {
            return false;
         }

         BlockState s = l.getBlockState(p);
         if (!s.is(Spaceflight.PAD) || (Integer)s.getValue(PART) != i) {
            return false;
         }
      }

      return true;
   }

   public static boolean occupied(Level l, BlockPos base) {
      return !l.getEntitiesOfClass(Spaceship.class, new AABB(base).inflate(1.5, 4.0, 1.5), e -> !e.isRemoved()).isEmpty();
   }

   protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
      return Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
   }

   public BlockState getStateForPlacement(BlockPlaceContext c) {
      Level l = c.getLevel();
      BlockPos base = c.getClickedPos();

      for (int i = 0; i < 9; i++) {
         BlockPos p = part(base, i);
         if (!l.hasChunkAt(p)
            || l.isOutsideBuildHeight(p)
            || !l.getWorldBorder().isWithinBounds(p)
            || !l.getBlockState(p).canBeReplaced(c)
            || !l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP)
            || !l.isUnobstructed(Blocks.STONE.defaultBlockState(), p, CollisionContext.empty())
            || c.getPlayer() != null && SpawnProtection.isSpawnArea(l, p) && !SpawnProtection.canBuildAtSpawn(c.getPlayer())) {
            return null;
         }
      }

      return this.defaultBlockState();
   }

   public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack item) {
      super.setPlacedBy(l, p, s, who, item);
      edit(() -> {
         for (int i = 0; i < 9; i++) {
            if (i != 4) {
               l.setBlock(part(p, i), (BlockState)s.setValue(PART, i), 3);
            }
         }
      });
   }

   public static boolean replace(Level l, BlockPos p, BlockState old, BlockState replacement, int flags, int limit) {
      BlockPos base = center(p, old);
      if (l.hasChunkAt(base) && !occupied(l, base)) {
         boolean whole = intact(l, base);
         edit(() -> {
            for (int i = 0; i < 9; i++) {
               BlockPos q = part(base, i);
               if (l.getBlockState(q).is(Spaceflight.PAD)) {
                  l.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
               }
            }
         });
         if (whole && l instanceof ServerLevel && !DungeonEdits.active(l, p)) {
            Block.popResource(l, base, new ItemStack(Spaceflight.PAD_ITEM));
         }

         boolean[] result = new boolean[]{false};
         edit(() -> result[0] = l.setBlock(p, replacement, flags, limit));
         return replacement.isAir() || result[0];
      } else {
         return false;
      }
   }
}
