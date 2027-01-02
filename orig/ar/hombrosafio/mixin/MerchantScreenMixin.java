package ar.hombrosafio.mixin;

import ar.hombrosafio.GreenMerchantScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class MerchantScreenMixin {
   @Inject(method = "handleMerchantOffers", at = @At("TAIL"))
   private void hs$themeMerchant(ClientboundMerchantOffersPacket packet, CallbackInfo ci) {
      GreenMerchantScreen.applyTheme(Minecraft.getInstance(), packet.getContainerId());
   }
}
