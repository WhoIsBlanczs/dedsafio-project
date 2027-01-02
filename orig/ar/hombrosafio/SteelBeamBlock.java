package ar.hombrosafio;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SteelBeamBlock extends RotatedPillarBlock {
   public static SteelBeamBlock BLOCK;
   public static Item ITEM;
   private static final VoxelShape[] SHAPES = new VoxelShape[]{
      Shapes.or(
            box(0.0, 1.0, 1.0, 16.0, 3.0, 3.0),
            new VoxelShape[]{box(0.0, 13.0, 1.0, 16.0, 15.0, 3.0), box(0.0, 1.0, 13.0, 16.0, 3.0, 15.0), box(0.0, 13.0, 13.0, 16.0, 15.0, 15.0)}
         )
         .optimize(),
      Shapes.or(
            box(1.0, 0.0, 1.0, 3.0, 16.0, 3.0),
            new VoxelShape[]{box(13.0, 0.0, 1.0, 15.0, 16.0, 3.0), box(1.0, 0.0, 13.0, 3.0, 16.0, 15.0), box(13.0, 0.0, 13.0, 15.0, 16.0, 15.0)}
         )
         .optimize(),
      Shapes.or(
            box(1.0, 1.0, 0.0, 3.0, 3.0, 16.0),
            new VoxelShape[]{box(13.0, 1.0, 0.0, 15.0, 3.0, 16.0), box(1.0, 13.0, 0.0, 3.0, 15.0, 16.0), box(13.0, 13.0, 0.0, 15.0, 15.0, 16.0)}
         )
         .optimize()
   };

   private SteelBeamBlock(Properties properties) {
      super(properties);
   }

   protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[((Axis)state.getValue(AXIS)).ordinal()];
   }

   public static void register() {
      Identifier id = Identifier.fromNamespaceAndPath("hombrosafio", "viga_de_acero");
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
      BLOCK = (SteelBeamBlock)Registry.register(
         BuiltInRegistries.BLOCK, key, new SteelBeamBlock(Properties.of().setId(key).strength(3.0F, 9.0F).sound(SoundType.METAL).noOcclusion())
      );
      ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
      ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(BLOCK, new net.minecraft.world.item.Item.Properties().setId(itemKey)));
      ((BlockItem)ITEM).registerBlocks(Item.BY_BLOCK, ITEM);
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register((ModifyOutput)out -> out.accept(ITEM));
   }
}
