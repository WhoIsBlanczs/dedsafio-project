package ar.hombrosafio.space;

import ar.hombrosafio.gleba.GlebaMobs;
import ar.hombrosafio.gleba.GlebaResources;
import ar.hombrosafio.space.GlebaWater.Flowing;
import ar.hombrosafio.space.GlebaWater.Source;
import ar.hombrosafio.space.GlebaWater.WaterBlock;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;

public final class GlebaContent {
   public static Block CHALK;
   public static Block SKIN_PATCH;
   public static Block STONE;
   public static Block STEM;
   public static Block BUD;
   public static Block CANOPY;
   public static Block GRASS;
   public static Block LANDING_DECK;
   public static Block LANDING_FRAME;
   public static Block WATER_BLOCK;
   public static FlowingFluid WATER;
   public static FlowingFluid FLOWING_WATER;
   public static Item WATER_BUCKET;

   public static void register() {
      CHALK = block("gleba_chalk", 0.9F, SoundType.CALCITE, 0);
      SKIN_PATCH = block("gleba_skin_patch", 0.9F, SoundType.CALCITE, 0);
      STONE = block("gleba_stone", 1.8F, SoundType.TUFF, 0);
      STEM = block("gleba_stem", 2.0F, SoundType.NETHER_WOOD, 4);
      BUD = block("gleba_bud", 0.3F, SoundType.SLIME_BLOCK, 3);
      CANOPY = block("gleba_canopy", 0.2F, SoundType.AZALEA_LEAVES, 1);
      GRASS = block("gleba_grass", 0.0F, SoundType.ROOTS, 2);
      LANDING_DECK = block("gleba_landing_deck", -1.0F, SoundType.METAL, 0);
      LANDING_FRAME = block("gleba_landing_frame", -1.0F, SoundType.METAL, 0);
      PlayerBlockBreakEvents.BEFORE.register((Before)(world, player, pos, state, entity) -> !state.is(LANDING_DECK) && !state.is(LANDING_FRAME));
      WATER = (FlowingFluid)Registry.register(BuiltInRegistries.FLUID, Spaceflight.id("gleba_water"), new Source());
      FLOWING_WATER = (FlowingFluid)Registry.register(BuiltInRegistries.FLUID, Spaceflight.id("flowing_gleba_water"), new Flowing());
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Spaceflight.id("gleba_water"));
      WATER_BLOCK = (Block)Registry.register(
         BuiltInRegistries.BLOCK, key, new WaterBlock(WATER, Properties.of().setId(key).noCollision().strength(100.0F).noLootTable().replaceable().liquid())
      );
      ResourceKey<Item> item = ResourceKey.create(Registries.ITEM, Spaceflight.id("gleba_water_bucket"));
      WATER_BUCKET = (Item)Registry.register(
         BuiltInRegistries.ITEM,
         item,
         new BucketItem(WATER, new net.minecraft.world.item.Item.Properties().setId(item).stacksTo(1).craftRemainder(Items.BUCKET))
      );
      Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Spaceflight.id("gleba"), GlebaChunkGenerator.CODEC);
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register((ModifyOutput)out -> {
         for (Block b : new Block[]{CHALK, SKIN_PATCH, STONE, STEM, BUD, CANOPY, GRASS}) {
            out.accept(b);
         }

         out.accept(WATER_BUCKET);
      });
   }

   private static Block block(String name, float strength, SoundType sound, int kind) {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Spaceflight.id(name));
      Properties props = Properties.of().setId(key).strength(strength).sound(sound);
      if (name.equals("gleba_stone")) {
         props.requiresCorrectToolForDrops();
      }

      if (name.startsWith("gleba_landing_")) {
         props.strength(-1.0F, 3600000.0F).noLootTable().pushReaction(PushReaction.IMMOVEABLE).isValidSpawn(Blocks::never);
      }

      if (name.equals("gleba_landing_deck")) {
         props.noOcclusion().isRedstoneConductor(Blocks::never).isSuffocating(Blocks::never);
      }

      Block block;
      if (kind == 2) {
         block = new TallGrassBlock(props.noCollision().noOcclusion().replaceable().instabreak().offsetType(OffsetType.XZ));
      } else if (kind == 3) {
         block = new GlebaContent.FatNode(props.noOcclusion().isValidSpawn(Blocks::never).isRedstoneConductor(Blocks::never).isSuffocating(Blocks::never));
      } else if (kind == 4) {
         block = new GlebaContent.OrganicWart(props);
      } else {
         block = new Block(kind == 1 ? props.noOcclusion() : props);
      }

      Registry.register(BuiltInRegistries.BLOCK, key, block);
      ResourceKey<Item> item = ResourceKey.create(Registries.ITEM, Spaceflight.id(name));
      BlockItem bi = (BlockItem)Registry.register(
         BuiltInRegistries.ITEM, item, new BlockItem(block, new net.minecraft.world.item.Item.Properties().setId(item).useBlockDescriptionPrefix())
      );
      bi.registerBlocks(Item.BY_BLOCK, bi);
      return block;
   }

   private GlebaContent() {
   }

   private static final class FatNode extends TransparentBlock {
      FatNode(Properties p) {
         super(p);
      }

      protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
         return super.getDestroyProgress(state, player, level, pos) * (player.getMainHandItem().is(ItemTags.SWORDS) ? 4 : 1);
      }
   }

   private static final class OrganicWart extends Block {
      OrganicWart(Properties p) {
         super(p);
      }

      protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
         float rate = super.getDestroyProgress(state, player, level, pos);
         boolean wet = false;

         for (Direction direction : Direction.values()) {
            if (level.getFluidState(pos.relative(direction)).is(Fluids.WATER) || level.getFluidState(pos.relative(direction)).is(Fluids.FLOWING_WATER)) {
               wet = true;
            }
         }

         return rate * (wet ? 8 : 1) * (player.getMainHandItem().is(ItemTags.SWORDS) ? 3 : 1);
      }

      public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity who, ItemStack stack) {
         super.setPlacedBy(world, pos, state, who, stack);
         if (world instanceof ServerLevel level && RedPlanetWorld.is(level) && level.getRandom().nextFloat() < 0.1F) {
            GlebaResources.spawn(level, GlebaMobs.FLYING_PARASITE, pos.above());
         }
      }
   }
}
