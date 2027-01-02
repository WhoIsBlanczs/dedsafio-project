package ar.hombrosafio.oil;

import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.dungeon.DungeonEdits;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;

public final class Distillation {
   public static DistillationBlock BLOCK;
   public static Item ITEM;
   public static Item TAR;
   public static Item CANISTER;
   public static Item GASOLINE;
   public static BlockEntityType<DistillationEntity> TYPE;
   public static MenuType<DistillationMenu> MENU;

   public static void register() {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, OilMachine.id("distillation_tower"));
      BLOCK = (DistillationBlock)Registry.register(
         BuiltInRegistries.BLOCK,
         key,
         new DistillationBlock(
            Properties.of()
               .setId(key)
               .strength(4.0F, 1200.0F)
               .sound(SoundType.NETHERITE_BLOCK)
               .noOcclusion()
               .noLootTable()
               .pushReaction(PushReaction.IMMOVEABLE)
         )
      );
      TYPE = (BlockEntityType<DistillationEntity>)Registry.register(
         BuiltInRegistries.BLOCK_ENTITY_TYPE, OilMachine.id("distillation_tower"), new BlockEntityType(DistillationEntity::new, Set.of(BLOCK))
      );
      ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, OilMachine.id("distillation_tower"));
      ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(BLOCK, new net.minecraft.world.item.Item.Properties().setId(ik).stacksTo(1)));
      ((BlockItem)ITEM).registerBlocks(Item.BY_BLOCK, ITEM);
      TAR = item("tar", 64);
      CANISTER = item("empty_fuel_canister", 16);
      GASOLINE = item("gasoline_canister", 16);
      MENU = (MenuType<DistillationMenu>)Registry.register(
         BuiltInRegistries.MENU, OilMachine.id("distillation_tower"), new MenuType(DistillationMenu::new, FeatureFlagSet.of())
      );
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyOutput)out -> out.accept(ITEM));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register((ModifyOutput)out -> {
         out.accept(TAR);
         out.accept(CANISTER);
         out.accept(GASOLINE);
      });
   }

   private static Item item(String name, int max) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, OilMachine.id(name));
      return (Item)Registry.register(BuiltInRegistries.ITEM, key, new Item(new net.minecraft.world.item.Item.Properties().setId(key).stacksTo(max)));
   }

   public static DistillationEntity core(Level l, BlockPos p, BlockState s) {
      BlockPos base = p.below((Integer)s.getValue(DistillationBlock.PART));
      return l.hasChunkAt(base) && l.getBlockEntity(base) instanceof DistillationEntity e ? e : null;
   }

   public static boolean intact(Level l, BlockPos base, Direction f) {
      for (int i = 0; i < 3; i++) {
         BlockPos p = base.above(i);
         if (!l.hasChunkAt(p)) {
            return false;
         }

         BlockState s = l.getBlockState(p);
         if (!s.is(BLOCK) || (Integer)s.getValue(DistillationBlock.PART) != i || s.getValue(DistillationBlock.FACING) != f) {
            return false;
         }
      }

      return true;
   }

   public static boolean eligible(ServerPlayer p, DistillationEntity e) {
      return e != null
         && p.isAlive()
         && !p.isSpectator()
         && p.level() == e.getLevel()
         && AuthManager.getInstance().isAuthenticated(p)
         && p.distanceToSqr(e.getBlockPos().getX() + 0.5, e.getBlockPos().getY() + 1, e.getBlockPos().getZ() + 0.5) <= 64.0
         && p.level().getBlockEntity(e.getBlockPos()) == e
         && intact(p.level(), e.getBlockPos(), (Direction)e.getBlockState().getValue(DistillationBlock.FACING));
   }

   public static void open(ServerPlayer p, BlockPos pos, BlockState s) {
      DistillationEntity e = core(p.level(), pos, s);
      if (eligible(p, e)) {
         p.openMenu(new SimpleMenuProvider((id, inv, who) -> new DistillationMenu(id, inv, e), Component.literal("Torre de destilaciÃ³n")));
      }
   }

   public static boolean fillCanister(ServerPlayer p, DistillationEntity e, InteractionHand hand) {
      if (!eligible(p, e) || !p.getItemInHand(hand).is(CANISTER)) {
         return false;
      } else if (e.gasoline < 5000) {
         p.sendOverlayMessage(Component.literal("NecesitÃ¡s 5 medidas de gasolina para llenar el bidÃ³n."));
         return false;
      } else {
         e.gasoline -= 5000;
         e.setChanged();
         p.setItemInHand(hand, ItemUtils.createFilledResult(p.getItemInHand(hand), p, new ItemStack(GASOLINE)));
         p.level().playSound(null, e.getBlockPos(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.5F, 0.8F);
         return true;
      }
   }

   public static boolean replace(Level l, BlockPos p, BlockState old, BlockState replacement, int flags, int limit) {
      DistillationEntity e = core(l, p, old);
      BlockPos base = p.below((Integer)old.getValue(DistillationBlock.PART));
      if (!l.hasChunkAt(base)) {
         return false;
      }

      if (e == null) {
         boolean[] result = new boolean[]{false};
         OilMachine.edit(() -> result[0] = l.setBlock(p, replacement, flags, limit));
         return result[0];
      }

      for (ServerPlayer who : ((ServerLevel)l).getServer().getPlayerList().getPlayers()) {
         if (who.containerMenu instanceof DistillationMenu m && m.entity == e) {
            who.closeContainer();
         }
      }

      ItemStack portable = new ItemStack(ITEM);
      portable.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(TYPE, e.saveWithoutMetadata(l.registryAccess())));
      OilMachine.edit(() -> {
         for (int i = 0; i < 3; i++) {
            if (l.getBlockState(base.above(i)).is(BLOCK)) {
               l.setBlock(base.above(i), Blocks.AIR.defaultBlockState(), 3);
            }
         }
      });
      if (!DungeonEdits.active(l, p)) {
         Block.popResource(l, base, portable);
      }

      boolean[] result = new boolean[]{false};
      OilMachine.edit(() -> result[0] = l.setBlock(p, replacement, flags, limit));
      return replacement.isAir() || result[0];
   }

   private Distillation() {
   }
}
