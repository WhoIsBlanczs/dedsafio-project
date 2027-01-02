package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.TooltipDisplay;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;

public final class OxygenTanks {
   public static final int THALASSA_AIR_LOSS = 4;
   public static Item SMALL;
   public static Item MEDIUM;
   public static Item LARGE;
   public static Item ABYSSAL;
   public static Item STATION_ITEM;
   public static Block STATION;

   public static void register() {
      SMALL = tank("oxygen_tank_small", 1200);
      MEDIUM = tank("oxygen_tank_medium", 2400);
      LARGE = tank("oxygen_tank_large", 4800);
      ABYSSAL = tank("oxygen_tank_abyssal", 9600);
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Spaceflight.id("oxygen_station"));
      STATION = (Block)Registry.register(
         BuiltInRegistries.BLOCK,
         key,
         new OxygenTanks.Station(Properties.of().strength(3.5F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops())
      );
      ResourceKey<Item> item = ResourceKey.create(Registries.ITEM, Spaceflight.id("oxygen_station"));
      STATION_ITEM = (Item)Registry.register(BuiltInRegistries.ITEM, item, new BlockItem(STATION, new net.minecraft.world.item.Item.Properties()));
      ((BlockItem)STATION_ITEM).registerBlocks(Item.BY_BLOCK, STATION_ITEM);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register((ModifyEntries)out -> {
         out.accept(SMALL);
         out.accept(MEDIUM);
         out.accept(LARGE);
         out.accept(ABYSSAL);
         out.accept(STATION_ITEM);
      });
   }

   private static Item tank(String name, int ticks) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Spaceflight.id(name));
      return (Item)Registry.register(
         BuiltInRegistries.ITEM,
         key,
         new OxygenTanks.Tank(new net.minecraft.world.item.Item.Properties().durability(ticks))
      );
   }

   public static int seconds(int ticks) {
      return Math.round(ticks / 20.0F);
   }

   public static int oxygen(ItemStack tank) {
      return tank.getMaxDamage() - tank.getDamageValue();
   }

   public static ItemStack worn(LivingEntity who) {
      ItemStack chest = who.getItemBySlot(EquipmentSlot.CHEST);
      return chest.getItem() instanceof OxygenTanks.Tank ? chest : ItemStack.EMPTY;
   }

   public static boolean breathe(LivingEntity who) {
      ItemStack tank = worn(who);
      if (!tank.isEmpty() && oxygen(tank) > 0) {
         tank.setDamageValue(tank.getDamageValue() + 1);
         if (oxygen(tank) == 0 && who instanceof Player p) {
            P.sendOverlayMessage(p, Component.literal("¡Tanque de oxígeno vacío!").withStyle(ChatFormatting.RED));
            p.level().playSound(null, p.blockPosition(), (SoundEvent)SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.6F, 1.6F);
         }

         return true;
      } else {
         return false;
      }
   }

   public static void refill(LivingEntity who, int ticks) {
      ItemStack tank = worn(who);
      if (!tank.isEmpty() && tank.getDamageValue() > 0) {
         tank.setDamageValue(Math.max(0, tank.getDamageValue() - ticks));
      }
   }

   public static boolean harsh(LivingEntity who) {
      return who instanceof Player p && !p.getAbilities().invulnerable && ThalassaWorld.is(p.level()) || SpaceWorld.vacuum(who);
   }

   private OxygenTanks() {
   }

   public static final class Station extends Block {
      public Station(Properties p) {
         super(p);
      }protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return ar.hombrosafio.compat.P.bloque(this.useItemOn26(stack, state, level, pos, player, hand, hit));
   }

   private InteractionResult useItemOn26(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
         if (!(stack.getItem() instanceof OxygenTanks.Tank)) {
            return ar.hombrosafio.compat.P.MANO_VACIA;
         }

         if (!level.isClientSide()) {
            fill(level, pos, stack);
         }

         return InteractionResult.SUCCESS;
      }

      protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
         ItemStack worn = OxygenTanks.worn(player);
         if (worn.isEmpty()) {
            return InteractionResult.PASS;
         }

         if (!level.isClientSide()) {
            fill(level, pos, worn);
         }

         return InteractionResult.SUCCESS;
      }

      private static void fill(Level level, BlockPos pos, ItemStack tank) {
         tank.setDamageValue(0);
         level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, 1.0F, 1.3F);
         level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.8F);
         if (level instanceof ServerLevel l) {
            l.sendParticles(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 14, 0.25, 0.15, 0.25, 0.02);
         }
      }
   }

   public static class Tank extends net.minecraft.world.item.ArmorItem {
      private static final ar.hombrosafio.compat.ArmorMaterial LISO = new ar.hombrosafio.compat.ArmorMaterial(1, java.util.Map.of(), 0, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F, net.minecraft.world.item.Items.IRON_INGOT, Spaceflight.id("vacio_tanque"));

      public Tank(net.minecraft.world.item.Item.Properties p) {
         this(LISO.holder, p);
      }

      public Tank(net.minecraft.core.Holder<net.minecraft.world.item.ArmorMaterial> material, net.minecraft.world.item.Item.Properties p) {
         super(material, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, p.customDamage((stack, amount, entity, slot, breaks) -> 0));
      }

      public net.minecraft.world.item.component.ItemAttributeModifiers getDefaultAttributeModifiers() {
         return net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY;
      }

      public int getBarColor(ItemStack stack) {
         return 5232895;
      }

      public boolean isBarVisible(ItemStack stack) {
         return true;
      }

      public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
         super.appendHoverText(stack, context, tooltip$, flag);
         tooltip.accept(
            Component.literal("Oxígeno: " + OxygenTanks.seconds(OxygenTanks.oxygen(stack)) + " s de " + OxygenTanks.seconds(stack.getMaxDamage()) + " s")
               .withStyle(ChatFormatting.AQUA)
         );
         tooltip.accept(Component.literal("Se lleva en el lugar de la pechera").withStyle(ChatFormatting.GRAY));
      }
   }
}
