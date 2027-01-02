package ar.hombrosafio;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.MerchantMenu;

public final class ManagedMerchantMenu extends MerchantMenu {
   private final GreenMerchantEntity merchant;
   private final MerchantKind kind;
   private final boolean managementVisible;

   public ManagedMerchantMenu(int id, Inventory inventory, Integer openingData) {
      super(id, inventory);
      this.merchant = null;
      this.kind = MerchantKind.fromIndex(openingData & 0xFF);
      this.managementVisible = (openingData & 256) != 0;
   }

   public ManagedMerchantMenu(int id, Inventory inventory, GreenMerchantEntity merchant, Player viewer) {
      super(id, inventory, merchant);
      this.merchant = merchant;
      this.kind = merchant.kind();
      this.managementVisible = merchant.isOwner(viewer);
   }

   public MenuType<?> getType() {
      return GreenMerchants.MENU_TYPE;
   }

   public MerchantKind kind() {
      return this.kind;
   }

   public boolean managementVisible() {
      return this.managementVisible;
   }

   public GreenMerchantEntity merchant() {
      return this.merchant;
   }

   public boolean clickMenuButton(Player player, int button) {
      if (player.containerMenu == this
         && player instanceof ServerPlayer sp
         && this.merchant != null
         && this.merchant.isOwner(player)
         && this.stillValid(player)) {
         return switch (button) {
            case 0 -> this.merchant.shutdown(sp);
            case 1 -> this.merchant.restart(sp);
            default -> false;
         };
      } else {
         return false;
      }
   }
}
