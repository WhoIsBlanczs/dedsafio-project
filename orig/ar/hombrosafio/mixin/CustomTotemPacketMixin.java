package ar.hombrosafio.mixin;

import ar.hombrosafio.CustomTotemClientEffects;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPacketListener.class)
public abstract class CustomTotemPacketMixin {
   @Inject(method = "findTotem", at = @At("HEAD"), cancellable = true)
   private static void hs$inventoryAnimation(Player player, CallbackInfoReturnable<ItemStack> cir) {
      ItemStack item = CustomTotemClientEffects.takeActivation(player);
      if (!item.isEmpty()) {
         cir.setReturnValue(item);
      }
   }
}
