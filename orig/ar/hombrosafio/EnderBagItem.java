package ar.hombrosafio;

import ar.hombrosafio.auth.AuthManager;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class EnderBagItem extends Item {
   public static EnderBagItem ITEM;

   private EnderBagItem(Properties properties) {
      super(properties);
   }

   public static void register() {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("hombrosafio", "ender_bag"));
      ITEM = (EnderBagItem)Registry.register(BuiltInRegistries.ITEM, key, new EnderBagItem(new Properties().setId(key).stacksTo(1)));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register((ModifyOutput)output -> output.accept(ITEM));
   }

   public static boolean open(ServerPlayer player, InteractionHand hand) {
      if (player.isAlive()
         && !player.isSpectator()
         && AuthManager.getInstance().isAuthenticated(player.getUUID())
         && player.getItemInHand(hand).is(ITEM)
         && player.getItemInHand(hand).getCount() == 1) {
         player.closeContainer();
         PlayerEnderChestContainer enderChest = player.getEnderChestInventory();
         enderChest.setActiveChest(null);
         return player.openMenu(
               new SimpleMenuProvider((id, inventory, viewer) -> ChestMenu.threeRows(id, inventory, enderChest), Component.translatable("container.enderchest"))
            )
            .isPresent();
      } else {
         return false;
      }
   }

   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      if (player.isSpectator()) {
         return InteractionResult.PASS;
      } else if (player instanceof ServerPlayer server) {
         return (InteractionResult)(open(server, hand) ? InteractionResult.SUCCESS : InteractionResult.FAIL);
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   public InteractionResult useOn(UseOnContext context) {
      return (InteractionResult)(context.getPlayer() == null ? InteractionResult.PASS : this.use(context.getLevel(), context.getPlayer(), context.getHand()));
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, context, display, tooltip, flag);
      tooltip.accept(Component.translatable("tooltip.hombrosafio.ender_bag.shared").withStyle(ChatFormatting.GRAY));
      tooltip.accept(Component.translatable("tooltip.hombrosafio.primitive_bag.open").withStyle(ChatFormatting.GRAY));
   }
}
