package ar.hombrosafio.mixin;

import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.limbo.LimboAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public class ContainerMenuMixin {
   @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
   private void hs$onClicked(int slotIndex, int button, ContainerInput input, Player player, CallbackInfo ci) {
      AbstractContainerMenu menu = (AbstractContainerMenu)this;
      if (LimboAccess.allowed(player)
         || !LimboAccess.content(menu.getCarried())
            && (slotIndex < 0 || slotIndex >= menu.slots.size() || !LimboAccess.content(((Slot)menu.slots.get(slotIndex)).getItem()))) {
         if (!player.level().isClientSide() && !AuthManager.getInstance().isAuthenticated(player.getUUID())) {
            ci.cancel();
         }
      } else {
         ci.cancel();
      }
   }
}
