package ar.hombrosafio.mixin;

import java.util.ArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MerchantOffers.class)
public abstract class MerchantOffersMixin extends ArrayList<MerchantOffer> {
   @Inject(method = "getRecipeFor", at = @At("HEAD"), cancellable = true)
   private void hs$getRecipeFor(ItemStack a, ItemStack b, int selectionHint, CallbackInfoReturnable<MerchantOffer> cir) {
      if (selectionHint >= 0 && selectionHint < this.size()) {
         MerchantOffer hintOffer = (MerchantOffer)this.get(selectionHint);
         if (hintOffer.satisfiedBy(a, b)) {
            cir.setReturnValue(hintOffer);
            return;
         }
      }

      for (int i = 0; i < this.size(); i++) {
         MerchantOffer offer = (MerchantOffer)this.get(i);
         if (offer.satisfiedBy(a, b)) {
            cir.setReturnValue(offer);
            return;
         }
      }

      cir.setReturnValue(null);
   }
}
