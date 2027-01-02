package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.LimboAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public class LimboInventoryAccessMixin {
   @Shadow
   @Final
   public Player player;

   @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
   private void limbo$pickup(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
      if (LimboAccess.blocked(this.player, stack)) {
         cir.setReturnValue(false);
      }
   }
}
