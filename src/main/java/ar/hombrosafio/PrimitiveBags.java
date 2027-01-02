package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.component.ItemContainerContents;

public final class PrimitiveBags {
   public static PrimitiveBagItem ITEM;
   public static MenuType<PrimitiveBagMenu> MENU_TYPE;

   private PrimitiveBags() {
   }

   public static void register() {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "primitive_bag"));
      ITEM = (PrimitiveBagItem)Registry.register(
         BuiltInRegistries.ITEM,
         key,
         new PrimitiveBagItem(new Properties().stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY))
      );
      MENU_TYPE = (MenuType<PrimitiveBagMenu>)Registry.register(
         BuiltInRegistries.MENU,
         ResourceLocation.fromNamespaceAndPath("hombrosafio", "primitive_bag"),
         new ExtendedScreenHandlerType<PrimitiveBagMenu, Integer>(PrimitiveBagMenu::new, (net.minecraft.network.codec.StreamCodec)ByteBufCodecs.VAR_INT)
      );
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register((ModifyEntries)output -> output.accept(ITEM));
   }

   public static boolean open(ServerPlayer player, InteractionHand hand) {
      if (player.isAlive() && !player.isSpectator() && AuthManager.getInstance().isAuthenticated(player.getUUID())) {
         player.closeContainer();
         final int slot = hand == InteractionHand.MAIN_HAND ? P.getSelectedSlot(player.getInventory()) : 40;
         final ItemStack stack = player.getInventory().getItem(slot);
         return stack.getItem() instanceof PrimitiveBagItem && stack.getCount() == 1 ? player.openMenu(new ExtendedScreenHandlerFactory<Integer>() {
            public Integer getScreenOpeningData(ServerPlayer viewer) {
               return slot | (((PrimitiveBagItem)stack.getItem()).capacity == 54 ? 128 : 0);
            }

            public Component getDisplayName() {
               return stack.getHoverName();
            }

            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
               return new PrimitiveBagMenu(id, inventory, slot, stack);
            }
         }).isPresent() : false;
      } else {
         return false;
      }
   }

   static boolean canStore(ItemStack stack) {
      return stack.isEmpty() || stack.getItem().canFitInsideContainerItems();
   }
}
