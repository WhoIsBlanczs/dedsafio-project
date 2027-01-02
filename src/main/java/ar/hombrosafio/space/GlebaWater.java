package ar.hombrosafio.space;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;

public abstract class GlebaWater extends WaterFluid {
   public Fluid getFlowing() {
      return GlebaContent.FLOWING_WATER;
   }

   public Fluid getSource() {
      return GlebaContent.WATER;
   }

   public Item getBucket() {
      return GlebaContent.WATER_BUCKET;
   }

   public boolean isSame(Fluid f) {
      return f == this.getSource() || f == this.getFlowing();
   }

   public BlockState createLegacyBlock(FluidState state) {
      return (BlockState)GlebaContent.WATER_BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
   }

   public static final class Flowing extends GlebaWater {
      protected void createFluidStateDefinition(Builder<Fluid, FluidState> b) {
         super.createFluidStateDefinition(b);
         b.add(new Property[]{LEVEL});
      }

      public int getAmount(FluidState state) {
         return (Integer)state.getValue(LEVEL);
      }

      public boolean isSource(FluidState state) {
         return false;
      }
   }

   public static final class Source extends GlebaWater {
      public int getAmount(FluidState state) {
         return 8;
      }

      public boolean isSource(FluidState state) {
         return true;
      }
   }

   public static final class WaterBlock extends LiquidBlock {
      public WaterBlock(FlowingFluid fluid, Properties p) {
         super(fluid, p);
      }
   }
}
