package ar.hombrosafio.auction;

import ar.hombrosafio.compat.P;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class AuctionPriceMenu extends AbstractContainerMenu {
   private final Player owner;
   private final Level level;
   private final int slot;
   private final AuctionPriceMenu.Opening opening;
   private boolean active = true;

   public AuctionPriceMenu(int id, Inventory inventory, AuctionPriceMenu.Opening opening) {
      super(AuctionHouse.PRICE_MENU, id);
      this.owner = inventory.player;
      this.level = this.owner.level();
      this.slot = P.getSelectedSlot(inventory);
      this.opening = opening;
   }

   public AuctionPriceMenu.Opening opening() {
      return this.opening;
   }

   public boolean stillValid(Player player) {
      return this.active
         && this.owner == player
         && this.owner.level() == this.level
         && this.owner.containerMenu == this
         && P.getSelectedSlot(this.owner.getInventory()) == this.slot
         && ItemStack.matches(this.owner.getMainHandItem(), this.opening.item())
         && !(this.owner instanceof ServerPlayer p && !AuctionHouse.eligible(p));
   }

   public boolean publish(ServerPlayer p, int container, int red, int green, int blue) {
      if (container == this.containerId && this.stillValid(p)) {
         try {
            if (red >= 0 && green >= 0 && blue >= 0) {
               long price = red * 10000L + green * 100L + blue;
               if (price >= 1L && price <= 1000000000L) {
                  AuctionHouse.sell(p, price);
                  this.active = false;
                  p.closeContainer();
                  return true;
               } else {
                  throw new IllegalArgumentException("Elegí un precio entre 1 azul y " + AuctionMoney.format(1000000000L) + ".");
               }
            } else {
               throw new IllegalArgumentException("Las cantidades no pueden ser negativas.");
            }
         } catch (RuntimeException e) {
            AuctionHouse.message(p, "§c" + e.getMessage());
            return false;
         }
      } else {
         return false;
      }
   }

   public ItemStack quickMoveStack(Player p, int index) {
      return ItemStack.EMPTY;
   }

   public void clicked(int slot, int button, ClickType input, Player p) {
   }

   public boolean clickMenuButton(Player p, int button) {
      return false;
   }

   public void removed(Player p) {
      if (p == this.owner) {
         this.active = false;
         super.removed(p);
      }
   }

   public record Opening(ItemStack item, long price) {
      public static final StreamCodec<RegistryFriendlyByteBuf, AuctionPriceMenu.Opening> CODEC = StreamCodec.of((b, v) -> {
         ItemStack.STREAM_CODEC.encode(b, v.item());
         b.writeLong(v.price());
      }, b -> new AuctionPriceMenu.Opening((ItemStack)ItemStack.STREAM_CODEC.decode(b), b.readLong()));

      public Opening {
         item = item.copy();
      }
   }
}
