package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaResources.Heart;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class GlebanoidHeartAnvilMixin {
   @Shadow
   @Final
   private DataSlot cost;

   @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
   private void hs$noHeartRepair(CallbackInfo ci) {
      AnvilMenu menu = (AnvilMenu)(Object)this;
      if (menu.getSlot(0).getItem().getItem() instanceof Heart && !menu.getSlot(1).getItem().isEmpty()) {
         menu.getSlot(2).set(ItemStack.EMPTY);
         this.cost.set(0);
         ci.cancel();
      }
   }
}
