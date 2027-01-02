package ar.hombrosafio.oil;

import ar.hombrosafio.compat.InsideBlockEffectApplier;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

public abstract class CrudeOil extends FlowingFluid {
   public Fluid getFlowing() {
      return OilMachine.FLOWING_OIL;
   }

   public Fluid getSource() {
      return OilMachine.SOURCE_OIL;
   }

   public Item getBucket() {
      return OilMachine.CRUDE;
   }

   protected boolean canConvertToSource(net.minecraft.world.level.Level l) {
      return false;
   }

   protected void beforeDestroyingBlock(LevelAccessor l, BlockPos p, BlockState s) {
      Block.dropResources(s, l, p, l.getBlockEntity(p));
   }

   protected int getSlopeFindDistance(LevelReader l) {
      return 2;
   }

   protected int getDropOff(LevelReader l) {
      return 2;
   }

   public int getTickDelay(LevelReader l) {
      return 40;
   }

   protected float getExplosionResistance() {
      return 100.0F;
   }

   public boolean isSame(Fluid f) {
      return f == this.getSource() || f == this.getFlowing();
   }

   protected boolean canBeReplacedWith(FluidState s, BlockGetter l, BlockPos p, Fluid f, Direction d) {
      return false;
   }

   protected BlockState createLegacyBlock(FluidState s) {
      return (BlockState)OilMachine.OIL_BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(s));
   }

   protected void entityInside(Level l, BlockPos p, Entity e, InsideBlockEffectApplier effects) {
      e.makeStuckInBlock(l.getBlockState(p), new Vec3(0.45, 0.8, 0.45));
   }

   public Optional<SoundEvent> getPickupSound() {
      return Optional.of(SoundEvents.BUCKET_FILL);
   }

   public static final class Flowing extends CrudeOil {
      protected void createFluidStateDefinition(Builder<Fluid, FluidState> b) {
         super.createFluidStateDefinition(b);
         b.add(new Property[]{LEVEL});
      }

      public int getAmount(FluidState s) {
         return (Integer)s.getValue(LEVEL);
      }

      public boolean isSource(FluidState s) {
         return false;
      }
   }

   public static final class OilBlock extends LiquidBlock {
      public OilBlock(FlowingFluid fluid, Properties p) {
         super(fluid, p);
      }
   }

   public static final class Source extends CrudeOil {
      public int getAmount(FluidState s) {
         return 8;
      }

      public boolean isSource(FluidState s) {
         return true;
      }
   }
}
