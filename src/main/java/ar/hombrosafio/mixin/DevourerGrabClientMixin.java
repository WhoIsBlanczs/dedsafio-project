package ar.hombrosafio.mixin;

import ar.hombrosafio.gleba.GlebaDevourer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
public abstract class DevourerGrabClientMixin {
   @ModifyExpressionValue(
      method = "handleSetEntityPassengersPacket",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"
      )
   )
   private MutableComponent hs$grabHint(MutableComponent original) {
      LocalPlayer player = Minecraft.getInstance().player;
      return player != null && player.getVehicle() instanceof GlebaDevourer ? Component.empty() : original;
   }
}
