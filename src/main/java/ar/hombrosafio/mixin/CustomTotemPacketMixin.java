package ar.hombrosafio.mixin;

import ar.hombrosafio.CustomTotemClientEffects;
import ar.hombrosafio.CustomTotems;
import ar.hombrosafio.GreenMerchantScreen;
import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.gleba.GlebaDevourer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//CLIENTE
@Mixin(net.minecraft.client.multiplayer.ClientPacketListener.class)
public abstract class CustomTotemPacketMixin {
   @Inject(method = "findTotem", at = @At("HEAD"), cancellable = true)
   private static void hs$inventoryAnimation(Player player, CallbackInfoReturnable<ItemStack> cir) {
      ItemStack item = CustomTotemClientEffects.takeActivation(player);
      for (InteractionHand hand : InteractionHand.values()) {
         if (item.isEmpty() && CustomTotems.items().contains(player.getItemInHand(hand).getItem())) {
            item = player.getItemInHand(hand);
         }
      }

      if (!item.isEmpty()) {
         cir.setReturnValue(item);
      }
   }

   @ModifyExpressionValue(
      method = "handleSetEntityPassengersPacket",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;")
   )
   private MutableComponent hs$grabHint(MutableComponent original) {
      LocalPlayer player = Minecraft.getInstance().player;
      return player != null && player.getVehicle() instanceof GlebaDevourer ? Component.empty() : original;
   }

   @Inject(method = "handleMerchantOffers", at = @At("TAIL"))
   private void hs$themeMerchant(ClientboundMerchantOffersPacket packet, CallbackInfo ci) {
      GreenMerchantScreen.applyTheme(Minecraft.getInstance(), packet.getContainerId());
   }
}
