package ar.hombrosafio.jurasico;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public final class FruitCropBlock extends Block {
   public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 3);
   public static final EnumProperty<Direction> FACING = EnumProperty.create(
      "facing", Direction.class, new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP}
   );
   public final String log;
   public final String fruit;

   public FruitCropBlock(Properties p, String log, String fruit) {
      super(p);
      this.log = log;
      this.fruit = fruit;
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(AGE, 0)).setValue(FACING, Direction.NORTH));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> b) {
      b.add(new Property[]{AGE, FACING});
   }

   protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
      BlockState support = l.getBlockState(p.relative((Direction)s.getValue(FACING)));
      if (support.is(JurassicContent.block(this.log))) {
         return true;
      }

      String leaves = this.log.replace("_log", "_leaves");
      return s.getValue(FACING) == Direction.UP && support.is(JurassicContent.block(leaves));
   }

   protected BlockState updateShape(BlockState s, Direction d, BlockState n, net.minecraft.world.level.LevelAccessor l, BlockPos p, BlockPos q) {
      net.minecraft.world.level.LevelAccessor t = l;
      return this.canSurvive(s, l, p) ? super.updateShape(s, d, n, l, p, q) : Blocks.AIR.defaultBlockState();
   }

   protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
      if ((Integer)s.getValue(AGE) < 3 && r.nextInt(4) == 0) {
         this.grow(l, p, s);
      }
   }

   public void grow(ServerLevel l, BlockPos p, BlockState s) {
      l.setBlock(p, (BlockState)s.setValue(AGE, Math.min(3, (Integer)s.getValue(AGE) + 1)), 3);
   }

   protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player player, BlockHitResult hit) {
      return this.harvest(s, l, p);
   }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(stack, s, l, p, player, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack stack, BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
      if (stack.is(JurassicContent.item("primitive_fertilizer"))) {
         return InteractionResult.PASS;
      } else {
         return (InteractionResult)(s.getValue(AGE) == 3 ? this.harvest(s, l, p) : InteractionResult.PASS);
      }
   }

   private InteractionResult harvest(BlockState s, Level l, BlockPos p) {
      if ((Integer)s.getValue(AGE) != 3) {
         return InteractionResult.PASS;
      }

      if (l instanceof ServerLevel) {
         popResource(l, p, new ItemStack(JurassicContent.item(this.fruit), 2));
         l.setBlock(p, (BlockState)s.setValue(AGE, 1), 3);
      }

      return InteractionResult.SUCCESS;
   }
}
