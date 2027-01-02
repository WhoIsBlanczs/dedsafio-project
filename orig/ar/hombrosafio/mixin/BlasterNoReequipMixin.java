package ar.hombrosafio.mixin;

import ar.hombrosafio.space.PhoraBlaster;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState.HandRenderSelection;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FirstPersonHandsAndItems.class)
public abstract class BlasterNoReequipMixin {
   @Inject(method = "shouldInstantlyReplaceVisibleItem", at = @At("HEAD"), cancellable = true)
   private void blaster$stayRaised(ItemStack shown, ItemStack now, LocalPlayer player, CallbackInfoReturnable<Boolean> cir) {
      if (shown.getItem() == now.getItem() && PhoraBlaster.isWeapon(now)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "evaluateWhichHandsToRender", at = @At("HEAD"), cancellable = true)
   private static void blaster$twoHandedOnly(LocalPlayer player, CallbackInfoReturnable<HandRenderSelection> cir) {
      if (player != null && PhoraBlaster.isWeapon(player.getMainHandItem())) {
         cir.setReturnValue(HandRenderSelection.RENDER_MAIN_HAND_ONLY);
      }
   }
}
