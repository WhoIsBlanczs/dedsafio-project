package ar.hombrosafio.limbo;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;

public abstract class LimboWater extends WaterFluid {
   public static FlowingFluid STILL;
   public static FlowingFluid FLOWING;
   public static LiquidBlock BLOCK;
   public static Item BUCKET;

   public static void register() {
      STILL = (FlowingFluid)Registry.register(BuiltInRegistries.FLUID, Limbo.id("limbo_water"), new LimboWater.Source());
      FLOWING = (FlowingFluid)Registry.register(BuiltInRegistries.FLUID, Limbo.id("flowing_limbo_water"), new LimboWater.Flowing());
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Limbo.id("limbo_water"));
      BLOCK = (LiquidBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         key,
         new LimboWater.WaterBlock(STILL, Properties.of().setId(key).noCollision().strength(100.0F).noLootTable().replaceable().liquid())
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Limbo.id("limbo_water_bucket"));
      BUCKET = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         itemKey,
         new BucketItem(STILL, new net.minecraft.world.item.Item.Properties().setId(itemKey).stacksTo(1).craftRemainder(Items.BUCKET))
      );
   }

   public Fluid getSource() {
      return STILL;
   }

   public Fluid getFlowing() {
      return FLOWING;
   }

   public Item getBucket() {
      return BUCKET;
   }

   public boolean isSame(Fluid f) {
      return f == STILL || f == FLOWING;
   }

   public BlockState createLegacyBlock(FluidState s) {
      return (BlockState)BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(s));
   }

   public static final class Flowing extends LimboWater {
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

   public static final class Source extends LimboWater {
      public int getAmount(FluidState s) {
         return 8;
      }

      public boolean isSource(FluidState s) {
         return true;
      }
   }

   public static final class WaterBlock extends LiquidBlock {
      public WaterBlock(FlowingFluid f, Properties p) {
         super(f, p);
      }
   }
}
