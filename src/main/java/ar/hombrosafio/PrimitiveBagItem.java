package ar.hombrosafio;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class PrimitiveBagItem extends Item {
   public final int capacity;

   public PrimitiveBagItem(Properties properties) {
      this(properties, 27);
   }

   public PrimitiveBagItem(Properties properties, int capacity) {
      super(properties);
      if (capacity != 27 && capacity != 54) {
         throw new IllegalArgumentException("Bag capacity");
      }

      this.capacity = capacity;
   }public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
      return ar.hombrosafio.compat.P.usar(this.use26(level, player, hand), player, hand);
   }

   public InteractionResult use26(Level level, Player player, InteractionHand hand) {
      if (player.isSpectator()) {
         return InteractionResult.PASS;
      } else if (player instanceof ServerPlayer server) {
         return (InteractionResult)(PrimitiveBags.open(server, hand) ? InteractionResult.SUCCESS : InteractionResult.FAIL);
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   public InteractionResult useOn(UseOnContext context) {
      return (InteractionResult)(context.getPlayer() == null ? InteractionResult.PASS : this.use(context.getLevel(), context.getPlayer(), context.getHand()));
   }

   public boolean canFitInsideContainerItems() {
      return false;
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip$, TooltipFlag flag) {
      Consumer<Component> tooltip = tooltip$::add;
      super.appendHoverText(stack, context, tooltip$, flag);
      long occupied = ((ItemContainerContents)stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)).nonEmptyItemCopyStream().count();
      tooltip.accept(Component.translatable("tooltip.hombrosafio.bag.capacity", new Object[]{occupied, this.capacity}).withStyle(ChatFormatting.GRAY));
      tooltip.accept(Component.translatable("tooltip.hombrosafio.primitive_bag.open").withStyle(ChatFormatting.GRAY));
   }
}
