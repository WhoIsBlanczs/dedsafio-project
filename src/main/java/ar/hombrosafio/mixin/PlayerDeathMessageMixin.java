package ar.hombrosafio.mixin;

import ar.hombrosafio.ChatPresentation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
public abstract class PlayerDeathMessageMixin {
   @ModifyExpressionValue(
      method = "die",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/CombatTracker;getDeathMessage()Lnet/minecraft/network/chat/Component;")
   )
   private Component hs$redDeathCause(Component original) {
      return ChatPresentation.recolor(original, ChatFormatting.RED);
   }
}
